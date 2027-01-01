package com.example.util

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ScannedBatteryInfo(
    val plate: String = "",
    val batterySize: String = "",
    val brandModel: String = "",
    val amountRm: Double? = null,
    val phone: String = ""
)

object SmartScanHelper {

    private const val TIMEOUT_MS = 25_000L

    suspend fun scanBatteryImage(bitmap: Bitmap): Result<ScannedBatteryInfo> {
        val scaled = scaleDown(bitmap, 1280)
        val promptText = """
            Extract any visible car/motorcycle license plate, battery size code (e.g. NS40ZL, NS60L, D23L, DIN55, N70Z, EFB Q85),
            battery brand/model (e.g. AMARON GO, CAMEL PLUS, CENTURY, VARTA), receipt total amount in RM, and phone number.
            Return ONLY raw JSON with these exact keys (use empty string "" or null if not visible, no markdown):
            {"plate":"","batterySize":"","brandModel":"","amountRm":null,"phone":""}
        """.trimIndent()

        val models = listOf(
            "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL,
            "gemini-4-hydrogen" to ThinkingLevel.LOW
        )

        var lastError: Throwable? = null
        for ((modelName, level) in models) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                )
                val response = withTimeout(TIMEOUT_MS) {
                    model.generateContent(
                        content {
                            image(scaled)
                            text(promptText)
                        }
                    )
                }
                val raw = response.text.orEmpty().trim()
                val parsed = parseJsonResult(raw)
                if (parsed != null) {
                    return Result.success(parsed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Could not read details from the photo."))
    }

    private fun parseJsonResult(raw: String): ScannedBatteryInfo? {
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val jsonStr = cleaned.substring(start, end + 1)
        return runCatching {
            val obj = JSONObject(jsonStr)
            val amt = if (obj.isNull("amountRm")) null else {
                val v = obj.optDouble("amountRm", Double.NaN)
                if (v.isNaN() || v < 0.0) null else v
            }
            ScannedBatteryInfo(
                plate = obj.optString("plate").trim().uppercase().take(30),
                batterySize = obj.optString("batterySize").trim().uppercase().take(40),
                brandModel = obj.optString("brandModel").trim().uppercase().take(60),
                amountRm = amt,
                phone = obj.optString("phone").trim().take(30)
            )
        }.getOrNull()
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }
}
