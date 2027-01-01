package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VerifiedVehicleBatteryCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "VehicleBatteryFinderVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val HISTORY_PREFS = "battops_vehicle_finder_prefs"
private const val KEY_RECENT_QUERIES = "recent_queries_json"
private const val MAX_RECENT_QUERIES = 8

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class VehicleBatterySpec(
    val vehicleName: String,
    val batteryCode: String,
    val alternateCodes: List<String>,
    val batteryType: String,
    val dimensionsMm: String,
    val voltage: String,
    val capacityAh: String,
    val recommendedCca: String,
    val terminalPolarity: String,
    val startStopRequired: Boolean,
    val recommendedBrands: List<String>,
    val fitmentNotes: String,
    val variantWarning: String,
    val isVerifiedDatabase: Boolean = false
)

sealed interface VehicleLookupUiState {
    data object Idle : VehicleLookupUiState
    data class Loading(val query: String) : VehicleLookupUiState
    data class Success(val spec: VehicleBatterySpec) : VehicleLookupUiState
    data class Error(val query: String, val message: String) : VehicleLookupUiState
}

class VehicleBatteryFinderViewModel(
    private val appContext: Context
) : ViewModel() {

    private val prefs by lazy {
        appContext.getSharedPreferences(HISTORY_PREFS, Context.MODE_PRIVATE)
    }

    private val _uiState = MutableStateFlow<VehicleLookupUiState>(VehicleLookupUiState.Idle)
    val uiState: StateFlow<VehicleLookupUiState> = _uiState.asStateFlow()

    private val _recentQueries = MutableStateFlow(loadRecentQueries())
    val recentQueries: StateFlow<List<String>> = _recentQueries.asStateFlow()

    private val batterySpecSchema = Schema.obj(
        properties = mapOf(
            "vehicleName" to Schema.string(description = "Normalized vehicle make, model, engine/trim, chassis code, and exact year range"),
            "batteryCode" to Schema.string(description = "Exact primary battery size code used in Malaysia/ASEAN workshops (e.g., NS40ZL, M42, NS60L, Q85, S95, LN2, LN3, LN4, LN5, N70ZL)"),
            "alternateCodes" to Schema.array(
                items = Schema.string(),
                description = "Equivalent JIS/DIN/EN/BCI group codes that physically match the exact same tray dimensions"
            ),
            "batteryType" to Schema.string(description = "Exact technology: MF (Maintenance Free), EFB (Start-Stop), AGM (Start-Stop), or Flooded"),
            "dimensionsMm" to Schema.string(description = "Standard case dimensions L x W x H in mm matching batteryCode"),
            "voltage" to Schema.string(description = "System voltage, e.g. 12V"),
            "capacityAh" to Schema.string(description = "Factory recommended capacity range in Ah"),
            "recommendedCca" to Schema.string(description = "Factory recommended Cold Cranking Amps (CCA)"),
            "terminalPolarity" to Schema.string(description = "Exact polarity and post type: L (Left Negative / - +) or R (Right Negative), JIS Small Post or SAE/DIN Standard Post"),
            "startStopRequired" to Schema.boolean(description = "True ONLY if the vehicle has Auto Start-Stop / Eco-Idle / i-Stop / European AGM system"),
            "recommendedBrands" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 realistic battery models commonly sold in Malaysia matching the EXACT code and technology"
            ),
            "fitmentNotes" to Schema.string(description = "Concise practical technician notes (tray/hold-down, BMS registration for Euro cars, dual battery for Serena S-Hybrid, etc.)"),
            "variantWarning" to Schema.string(description = "REQUIRED if battery code differs across generations, engines (Petrol vs Diesel), or Eco-Idle/Hybrid trims. Empty string only if identical across all trims.")
        )
    )

    private val systemPrompt = content {
        text(
            "You are a senior automotive battery fitment specialist for the Malaysian & ASEAN market. " +
                "ACCURACY RULES — NEVER violate these:\n" +
                "1. Double-check exact chassis/generation dimensions before answering:\n" +
                "   - JIS B20 (197x129x227mm): NS40ZL / 38B20L / 40B20L (non-idle) or M42 EFB (Eco-Idle: Myvi Gen 3 D20N, Axia D74A, Alza D27A, Ativa, Aruz, Bezza 1.3 AV).\n" +
                "   - JIS B24 (238x129x227mm): NS60L / 46B24L / 55B24L (Saga BLM/FLX/VVT, Civic FD/FB/FC, HR-V RU, Vios NCP93/150).\n" +
                "   - JIS D23 (232x173x225mm): 55D23L/75D23L or Q85 EFB (Mazda SkyActiv i-Stop CX-5/CX-30/3/6 petrol).\n" +
                "   - JIS D26 (260x173x225mm): NS70L / 80D26L / 95D26L or S95 EFB (Alphard AGH30, Serena S-Hybrid main, Mazda 2.2D).\n" +
                "   - JIS D31 (306x173x225mm): N70ZL / 105D31L (Hilux Vigo, Triton, D-Max older, Navara).\n" +
                "   - DIN LN2 (242x175x190mm): DIN55 / DIN60 (Proton X50, S70, Persona BH, Iriz, Civic FE, Corolla Cross).\n" +
                "   - DIN LN3 (278x175x190mm): DIN66 / DIN70 / DIN74 / DIN75 (Proton X70, Hilux Revo diesel, VW Golf/Passat, Merc C/E).\n" +
                "   - DIN LN4 (315x175x190mm) & LN5 (353x175x190mm): BMW F30/F10/G20/G30 AGM, Mercedes AGM, Ford Ranger Next-Gen.\n" +
                "2. Always match dimensionsMm strictly to batteryCode.\n" +
                "3. Never confuse JIS L/R polarity or small post vs big DIN post.\n" +
                "4. If the query omits year/variant and sizes differ across years, give the most common Malaysian spec AND clearly state the alternate generation size in variantWarning.\n" +
                "5. Keep all text concise, factual, and workshop-ready in English."
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        temperature = 0.0f
        responseMimeType = "application/json"
        responseSchema = batterySpecSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.MEDIUM),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun lookupVehicle(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.length < 2) {
            _uiState.value = VehicleLookupUiState.Error(
                query = query,
                message = "Please enter a vehicle brand and model (e.g. Perodua Myvi 2020 or Civic FC)."
            )
            return
        }

        // Check verified Malaysia/ASEAN fitment catalog first (instant & 100% accurate)
        val verified = VerifiedVehicleBatteryCatalog.findVerifiedMatch(query)
        if (verified != null) {
            saveRecentQuery(query)
            _uiState.value = VehicleLookupUiState.Success(verified)
            return
        }

        viewModelScope.launch {
            _uiState.value = VehicleLookupUiState.Loading(query)
            try {
                val prompt = "Find the exact recommended automotive/motorcycle battery specification for: \"$query\". " +
                    "If the year or engine variant is omitted, provide the most common Malaysian specification and note any key variant differences in variantWarning."

                val jsonString = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _uiState.value = VehicleLookupUiState.Error(
                        query = query,
                        message = "No battery data returned. Please try again with a clearer vehicle model."
                    )
                    return@launch
                }

                val spec = parseSpec(jsonString)
                saveRecentQuery(query)
                _uiState.value = VehicleLookupUiState.Success(spec)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vehicle lookup timed out after fallback", e)
                _uiState.value = VehicleLookupUiState.Error(
                    query = query,
                    message = "Lookup timed out. Please check your internet connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vehicle battery lookup failed", e)
                _uiState.value = VehicleLookupUiState.Error(
                    query = query,
                    message = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to look up battery specification right now."
                )
            }
        }
    }

    fun clearResult() {
        _uiState.value = VehicleLookupUiState.Idle
    }

    private fun parseSpec(jsonString: String): VehicleBatterySpec {
        val obj = JSONObject(jsonString)
        return VehicleBatterySpec(
            vehicleName = obj.optString("vehicleName").ifBlank { "Unknown Vehicle" },
            batteryCode = obj.optString("batteryCode").ifBlank { "Check Manual" },
            alternateCodes = obj.optJSONArray("alternateCodes").toStringList(),
            batteryType = obj.optString("batteryType").ifBlank { "MF (Maintenance Free)" },
            dimensionsMm = obj.optString("dimensionsMm").ifBlank { "Verify tray size" },
            voltage = obj.optString("voltage").ifBlank { "12V" },
            capacityAh = obj.optString("capacityAh").ifBlank { "N/A" },
            recommendedCca = obj.optString("recommendedCca").ifBlank { "N/A" },
            terminalPolarity = obj.optString("terminalPolarity").ifBlank { "Verify polarity" },
            startStopRequired = obj.optBoolean("startStopRequired", false),
            recommendedBrands = obj.optJSONArray("recommendedBrands").toStringList(),
            fitmentNotes = obj.optString("fitmentNotes").ifBlank { "Verify tray clearance and terminal polarity before installation." },
            variantWarning = obj.optString("variantWarning").trim()
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length())
            .mapNotNull { optString(it).trim().takeIf { s -> s.isNotEmpty() } }
    }

    private fun loadRecentQueries(): List<String> {
        return try {
            val raw = prefs.getString(KEY_RECENT_QUERIES, null) ?: return emptyList()
            JSONArray(raw).toStringList().take(MAX_RECENT_QUERIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveRecentQuery(query: String) {
        val updated = (listOf(query) + _recentQueries.value.filterNot { it.equals(query, ignoreCase = true) })
            .take(MAX_RECENT_QUERIES)
        _recentQueries.value = updated
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_QUERIES, arr.toString()).apply()
    }
}
