package com.example.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ScrapClearRecord(
    val id: String = UUID.randomUUID().toString(),
    val branchId: String,
    val date: String,
    val totalUnits: Long,
    val breakdown: String = "",
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

object ScrapClearStore {
    private const val PREFS_NAME = "pb_scrap_clear_logs"
    private const val KEY_RECORDS = "records_json"
    private const val MAX_RECORDS = 200

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun getAll(context: Context): List<ScrapClearRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, "[]")
            .orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ScrapClearRecord(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            branchId = o.optString("branchId"),
                            date = o.optString("date"),
                            totalUnits = o.optLong("totalUnits", 0L).coerceAtLeast(0L),
                            breakdown = o.optString("breakdown"),
                            note = o.optString("note"),
                            createdAtMs = o.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }.sortedWith(
                compareByDescending<ScrapClearRecord> { it.date }
                    .thenByDescending { it.createdAtMs }
            )
        }.getOrDefault(emptyList())
    }

    fun getForBranch(context: Context, branchId: String): List<ScrapClearRecord> =
        getAll(context).filter { it.branchId == branchId || (branchId.isBlank() && it.branchId.isBlank()) }

    fun getLatestForBranch(context: Context, branchId: String): ScrapClearRecord? =
        getForBranch(context, branchId).firstOrNull()

    fun add(context: Context, record: ScrapClearRecord) {
        val current = getAll(context).toMutableList()
        current.add(0, record)
        save(context, current.take(MAX_RECORDS))
    }

    fun delete(context: Context, id: String) {
        val filtered = getAll(context).filterNot { it.id == id }
        save(context, filtered)
    }

    fun deleteForBranch(context: Context, branchId: String) {
        val filtered = getAll(context).filterNot { it.branchId == branchId }
        save(context, filtered)
    }

    private fun save(context: Context, list: List<ScrapClearRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("branchId", r.branchId)
                    put("date", r.date)
                    put("totalUnits", r.totalUnits)
                    put("breakdown", r.breakdown)
                    put("note", r.note)
                    put("createdAtMs", r.createdAtMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS, arr.toString())
            .apply()
        _version.value = _version.value + 1L
    }
}
