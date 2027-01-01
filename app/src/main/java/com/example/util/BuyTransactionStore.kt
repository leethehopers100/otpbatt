package com.example.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class BuyTransactionType(val label: String) {
    BUY_SCRAP("Buy Scrap"),
    REFUND("Refund"),
    EXPENSE("Expense");

    companion object {
        fun fromRaw(raw: String?): BuyTransactionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BUY_SCRAP
    }
}

data class BuyTransactionRecord(
    val id: String = UUID.randomUUID().toString(),
    val branchId: String,
    val date: String,
    val type: BuyTransactionType,
    val itemLabel: String,
    val quantity: Long,
    val amountRm: Double,
    val paymentMethod: String = "",
    val destinationLabel: String = "",
    val customerName: String = "",
    val customerPlate: String = "",
    val customerPhone: String = "",
    val note: String = "",
    val deductedRiderName: String = "",
    val deductedAmountRm: Double = 0.0,
    val deductedJobs: Long = 0L,
    val warrantyMonths: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

object BuyTransactionStore {
    private const val PREFS_NAME = "pb_buy_transactions"
    private const val KEY_RECORDS = "records_json"
    private const val MAX_RECORDS = 1000

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun getAll(context: Context): List<BuyTransactionRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, "[]")
            .orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val amountRm = o.optDouble("amountRm", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
                    val deductedName = o.optString("deductedRiderName")
                    val deductedAmount = if (o.has("deductedAmountRm")) {
                        o.optDouble("deductedAmountRm", 0.0).takeIf { !it.isNaN() }?.coerceAtLeast(0.0) ?: 0.0
                    } else if (deductedName.isNotBlank()) {
                        amountRm
                    } else {
                        0.0
                    }
                    add(
                        BuyTransactionRecord(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            branchId = o.optString("branchId"),
                            date = o.optString("date"),
                            type = BuyTransactionType.fromRaw(o.optString("type")),
                            itemLabel = o.optString("itemLabel"),
                            quantity = o.optLong("quantity", 1L).coerceAtLeast(1L),
                            amountRm = amountRm,
                            paymentMethod = o.optString("paymentMethod"),
                            destinationLabel = o.optString("destinationLabel"),
                            customerName = o.optString("customerName"),
                            customerPlate = o.optString("customerPlate"),
                            customerPhone = o.optString("customerPhone"),
                            note = o.optString("note"),
                            deductedRiderName = deductedName,
                            deductedAmountRm = deductedAmount,
                            deductedJobs = o.optLong("deductedJobs", 0L).coerceAtLeast(0L),
                            warrantyMonths = o.optInt("warrantyMonths", 0).coerceAtLeast(0),
                            createdAtMs = o.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }.sortedWith(compareByDescending<BuyTransactionRecord> { it.date }.thenByDescending { it.createdAtMs })
        }.getOrDefault(emptyList())
    }

    fun getForBranch(context: Context, branchId: String): List<BuyTransactionRecord> =
        getAll(context).filter { it.branchId == branchId || (branchId.isBlank() && it.branchId.isBlank()) }

    fun add(context: Context, record: BuyTransactionRecord) {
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

    private fun save(context: Context, list: List<BuyTransactionRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("branchId", r.branchId)
                    put("date", r.date)
                    put("type", r.type.name)
                    put("itemLabel", r.itemLabel)
                    put("quantity", r.quantity)
                    put("amountRm", r.amountRm)
                    put("paymentMethod", r.paymentMethod)
                    put("destinationLabel", r.destinationLabel)
                    put("customerName", r.customerName)
                    put("customerPlate", r.customerPlate)
                    put("customerPhone", r.customerPhone)
                    put("note", r.note)
                    put("deductedRiderName", r.deductedRiderName)
                    put("deductedAmountRm", r.deductedAmountRm)
                    put("deductedJobs", r.deductedJobs)
                    put("warrantyMonths", r.warrantyMonths)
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
