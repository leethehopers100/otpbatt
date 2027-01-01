package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class JobType(val label: String, val shortLabel: String, val deductsNewStockByDefault: Boolean) {
    BATTERY("Battery Sale", "Battery", true),
    TROUBLESHOOT("Troubleshoot", "Troubleshoot", false),
    WARRANTY("Warranty", "Warranty", false),
    JUMPSTART("Jumpstart", "Jumpstart", false),
    FREE_WARRANTY("Free Warranty", "Free W.", false),
    CHARGING("Battery Charging", "Charge", false),
    SECOND_HAND("2nd-Hand Battery", "2nd-Hand", false);

    val isService: Boolean get() = this != BATTERY

    companion object {
        val coreServiceTypes: List<JobType> = listOf(
            WARRANTY,
            TROUBLESHOOT,
            JUMPSTART
        )

        val otherTypes: List<JobType> = listOf(
            WARRANTY,
            FREE_WARRANTY,
            TROUBLESHOOT,
            JUMPSTART,
            CHARGING
        )

        fun fromRaw(raw: String?): JobType =
            entries.firstOrNull { it.name == raw } ?: BATTERY
    }
}

enum class MovementType(val label: String) {
    STOCK_IN("Stock In"),
    STOCK_OUT("Stock Out"),
    ADJUST("Hold In Progress"),
    WARRANTY_IN("Warranty Return");

    companion object {
        fun fromRaw(raw: String?): MovementType {
            val cleaned = raw?.trim().orEmpty()
            return when {
                cleaned.equals("HOLD_IN_PROGRESS", ignoreCase = true) ||
                    cleaned.equals("HOLD IN PROGRESS", ignoreCase = true) -> ADJUST
                else -> entries.firstOrNull {
                    it.name.equals(cleaned, ignoreCase = true) ||
                        it.label.equals(cleaned, ignoreCase = true)
                } ?: STOCK_IN
            }
        }
    }
}

enum class StockSubTab(val label: String) {
    NEW_STOCK("New Stock"),
    MOVEMENTS("Log"),
    SECOND_HAND("2nd-Hand"),
    SCRAP("Scrap")
}

enum class PaymentMethod(val label: String, val countsForRiderSales: Boolean) {
    CASH("Cash", true),
    QR("QR Pay", true),
    BANK("Bank Transfer", true),
    PAYLATER("PayLater", false),
    TERMINAL_CC("Terminal CC", false),
    ATOME("Atome", false);

    companion object {
        fun fromRaw(raw: String?): PaymentMethod? =
            if (raw.isNullOrBlank()) null
            else entries.firstOrNull {
                it.name.equals(raw.trim(), ignoreCase = true) ||
                    it.label.equals(raw.trim(), ignoreCase = true)
            }

        /**
         * Only Cash, QR Pay, and Bank Transfer count toward a rider's daily sales RM total.
         * Unspecified/empty payment methods default to true for backward compatibility.
         */
        fun countsForRiderSales(raw: String?): Boolean =
            fromRaw(raw)?.countsForRiderSales ?: true
    }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("Follow Phone Setting"),
    LIGHT("Light Mode"),
    DARK("Dark Mode");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

enum class WarrantyClaimType(val label: String, val deductsStock: Boolean) {
    NEW_BATTERY("New Battery", true),
    REPAIR("Repair", false),
    SUPPLIER_CLAIM("Supplier Claim", false);

    companion object {
        fun fromRaw(raw: String?): WarrantyClaimType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SUPPLIER_CLAIM
    }
}

enum class WarrantyClaimStatus(val label: String) {
    PENDING("Delay"),
    APPROVED("In Progress"),
    PROGRESS_SUPPLIER("Progress Supplier"),
    REJECTED("Waiting Customer Pickup"),
    REPLACED("Completed");

    val isCompleted: Boolean get() = this == REPLACED

    companion object {
        fun fromRaw(raw: String?): WarrantyClaimStatus {
            val cleaned = raw?.trim().orEmpty()
            return when {
                cleaned.equals("DELAY", ignoreCase = true) ||
                    cleaned.equals("PENDING", ignoreCase = true) -> PENDING
                cleaned.equals("IN_PROGRESS", ignoreCase = true) ||
                    cleaned.equals("IN PROGRESS", ignoreCase = true) ||
                    cleaned.equals("APPROVED", ignoreCase = true) -> APPROVED
                cleaned.equals("PROGRESS_SUPPLIER", ignoreCase = true) ||
                    cleaned.equals("PROGRESS SUPPLIER", ignoreCase = true) -> PROGRESS_SUPPLIER
                cleaned.equals("WAITING_CUSTOMER_PICKUP", ignoreCase = true) ||
                    cleaned.equals("WAITING CUSTOMER PICKUP", ignoreCase = true) ||
                    cleaned.equals("REJECTED", ignoreCase = true) -> REJECTED
                cleaned.equals("COMPLETED", ignoreCase = true) ||
                    cleaned.equals("REPLACED", ignoreCase = true) -> REPLACED
                else -> entries.firstOrNull {
                    it.name.equals(cleaned, ignoreCase = true) ||
                        it.label.equals(cleaned, ignoreCase = true)
                } ?: PENDING
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WarrantyClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val date: String = "2026-12-20",
    val batterySize: String = "",
    val brandModel: String = "",
    val claimType: String = WarrantyClaimType.SUPPLIER_CLAIM.name,
    val deductedStockId: String = "",
    val status: String = WarrantyClaimStatus.PENDING.name,
    val customerPlate: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val supplier: String = "",
    val serialNo: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedClaimType: WarrantyClaimType get() = WarrantyClaimType.fromRaw(claimType)
    val parsedStatus: WarrantyClaimStatus get() = WarrantyClaimStatus.fromRaw(status)
    val hasCustomerInfo: Boolean
        get() = customerPlate.isNotBlank() || customerPhone.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class BranchSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchName: String = "MAIN BRANCH",
    val branchAddress: String = "",
    val branchPhone: String = "",
    val reportDate: String = "2026-12-18",
    val reportMonthLabel: String = "DECEMBER 2026",
    val batteriesSold: Long = 0L,
    val warrantyCount: Long = 0L,
    val freeWarrantyCount: Long = 0L,
    val jumpstartCount: Long = 0L,
    val troubleshootCount: Long = 0L,
    val chargingCount: Long = 0L,
    val secondHandCount: Long = 0L,
    val totalBatterySalesNote: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalMonthlyServices: Long
        get() = batteriesSold + warrantyCount + freeWarrantyCount +
            jumpstartCount + troubleshootCount + chargingCount + secondHandCount
}

@Keep
@IgnoreExtraProperties
data class DailyJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val date: String = "2026-12-18",
    val batterySize: String = "",
    val brandModel: String = "",
    val jobType: String = JobType.BATTERY.name,
    val quantity: Long = 1L,
    val riderName: String = "",
    val riderProfileId: String = "",
    val stockItemId: String = "",
    val amountRm: Double = 0.0,
    val discountRm: Double = 0.0,
    val extraRm: Double = 0.0,
    val otherExtraRm: Double = 0.0,
    val customerPlate: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val note: String = "",
    val paymentMethod: String = "",
    val scrapCategory: String = "",
    val scrapQty: Long = 0L,
    val warrantyMonths: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedJobType: JobType get() = JobType.fromRaw(jobType)
    val parsedPaymentMethod: PaymentMethod? get() = PaymentMethod.fromRaw(paymentMethod)
    val netAmountRm: Double get() = (amountRm - discountRm).coerceAtLeast(0.0)
    val hasCustomerInfo: Boolean
        get() = customerPlate.isNotBlank() || customerPhone.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class StockItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val groupName: String = "",
    val groupOrder: Long = 0L,
    val variantName: String = "",
    val quantity: Long = 0L,
    val warrantyQty: Long = 0L,
    val unitPriceRm: Double? = null,
    val displayDetail: String = "",
    val lowStockThreshold: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lowStock: Boolean get() = quantity in 1..lowStockThreshold
    val outOfStock: Boolean get() = quantity <= 0L
}

object StockNameHelper {
    private val nonSplitAbbreviations = setOf("N/A", "W/O", "C/O", "S/N", "I/O", "A/C")

    /**
     * Splits names containing '/' into distinct battery size/product names.
     * Examples:
     * - "NS60 R/RS" -> ["NS60 R", "NS60 RS"]
     * - "NS60 R / RS" -> ["NS60 R", "NS60 RS"]
     * - "DIN55 L/R" -> ["DIN55 L", "DIN55 R"]
     * - "NS60R/RS" -> ["NS60R", "NS60RS"]
     * - "NS40Z/ZL" -> ["NS40Z", "NS40ZL"]
     * - "NS60/NS60L" -> ["NS60", "NS60L"]
     * - "DIN66 / DIN74" -> ["DIN66", "DIN74"]
     * - "N70 Z/ZL/ZR" -> ["N70 Z", "N70 ZL", "N70 ZR"]
     */
    fun splitSlashNames(raw: String, maxLength: Int = 50): List<String> {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return emptyList()
        if (!cleaned.contains('/')) return listOf(cleaned.take(maxLength))
        if (cleaned.uppercase() in nonSplitAbbreviations) return listOf(cleaned.take(maxLength))

        val normalized = cleaned.replace(Regex("\\s*/\\s*"), "/")

        // Case 1: Space-separated prefix + short slash suffix token (e.g. "NS60 R/RS", "DIN55 L/R")
        val lastSpace = normalized.lastIndexOf(' ')
        if (lastSpace > 0) {
            val prefix = normalized.substring(0, lastSpace).trim()
            val tail = normalized.substring(lastSpace + 1).trim()
            if (!prefix.contains('/') && tail.contains('/')) {
                val tailParts = tail.split('/').map { it.trim() }.filter { it.isNotEmpty() }
                val allShortSuffixes = tailParts.size >= 2 &&
                    tailParts.all { part -> part.length in 1..4 && part.none(Char::isDigit) }
                if (allShortSuffixes) {
                    return tailParts
                        .map { "$prefix $it".trim().take(maxLength) }
                        .distinctBy { it.lowercase() }
                }
            }
        }

        // Case 2: Split directly on '/'
        val rawParts = normalized.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (rawParts.size < 2) {
            return listOf((rawParts.firstOrNull() ?: cleaned).take(maxLength))
        }

        // Check compact attached suffix pattern like "NS60R/RS", "NS40Z/ZL", "DIN55L/R"
        val first = rawParts[0]
        val compactMatch = Regex("^([A-Za-z0-9\\s-]*\\d)([A-Za-z]{1,3})$").find(first)
        if (compactMatch != null) {
            val restAreLettersOnly = rawParts.drop(1).all { part ->
                part.length in 1..3 && part.all(Char::isLetter)
            }
            if (restAreLettersOnly) {
                val base = compactMatch.groupValues[1]
                val firstSuffix = compactMatch.groupValues[2]
                return (listOf(firstSuffix) + rawParts.drop(1))
                    .map { "$base$it".trim().take(maxLength) }
                    .distinctBy { it.lowercase() }
            }
        }

        // Case 3: General full names separated by '/' (e.g. "NS60/NS60L", "DIN66 / DIN74")
        return rawParts
            .map { it.take(maxLength) }
            .distinctBy { it.lowercase() }
    }

    fun needsSplit(groupName: String, variantName: String): Boolean {
        val g = splitSlashNames(groupName, maxLength = 50)
        val v = splitSlashNames(variantName, maxLength = 80)
        return g.size > 1 || v.size > 1
    }

    fun expandPairs(groupName: String, variantName: String, maxCombinations: Int = 6): List<Pair<String, String>> {
        val groups = splitSlashNames(groupName, maxLength = 50).ifEmpty { listOf(groupName.trim().take(50)) }
        val variants = splitSlashNames(variantName, maxLength = 80).ifEmpty { listOf(variantName.trim().take(80)) }
        val out = mutableListOf<Pair<String, String>>()
        for (g in groups) {
            for (v in variants) {
                if (g.isNotBlank() && v.isNotBlank()) {
                    out.add(g to v)
                    if (out.size >= maxCombinations) return out
                }
            }
        }
        return out
    }
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val stockItemId: String = "",
    val groupName: String = "",
    val variantName: String = "",
    val movementType: String = MovementType.STOCK_IN.name,
    val quantityDelta: Long = 0L,
    val supplier: String = "",
    val referenceNo: String = "",
    val note: String = "",
    val date: String = "2026-12-18",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: MovementType get() = MovementType.fromRaw(movementType)
}

@Keep
@IgnoreExtraProperties
data class SecondHandItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val sizeCode: String = "",
    val quantity: Long = 0L,
    val floatingQty: Long = 0L,
    val detailText: String = "",
    val floatingNote: String = "",
    val groupOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScrapItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val categoryName: String = "",
    val quantity: Long = 0L,
    val monthLabel: String = "DECEMBER 2026",
    val groupOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RiderProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val name: String = "",
    @get:PropertyName("isWorking")
    @set:PropertyName("isWorking")
    var isWorking: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RiderDailySales(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val riderProfileId: String = "",
    val riderName: String = "",
    val reportDate: String = "2026-12-18",
    val dailySalesRm: Double = 0.0,
    val extraRm: Double = 0.0,
    val otherExtraRm: Double = 0.0,
    val advanceRm: Double = 0.0,
    val medicalRm: Double = 0.0,
    val leaveDays: Long = 0L,
    val dailyBatteryJobs: Long = 0L,
    val monthlyJobs: Long = 0L,
    val monthlyPeriodLabel: String = "1 - 31 Dec 2026",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RiderCumulativeSummary(
    val riderProfileId: String,
    val riderName: String,
    val branchId: String,
    val activeDate: String,
    val dayRecord: RiderDailySales?,
    val dailySalesRm: Double,
    val dailyBatteryJobs: Long,
    val extraTotalRm: Double,
    val otherExtraTotalRm: Double,
    val advanceTotalRm: Double,
    val medicalTotalRm: Double,
    val leaveTotalDays: Long,
    val monthlyJobsTotal: Long,
    val monthlyPeriodLabel: String,
    val isWorking: Boolean = false
) {
    val hasDayEntry: Boolean get() = dayRecord != null && dayRecord.id.isNotBlank()
}
