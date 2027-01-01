package com.example.data

import com.example.util.BuyTransactionRecord
import com.example.util.BuyTransactionType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ReportFormatter {

    private val rmFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    private fun isoFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun todayIsoDate(): String {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun formatRm(value: Double): String = "RM ${rmFormat.format(value)}"

    fun formatDisplayDate(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val monthNames = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val m = parts[1].toIntOrNull()?.minus(1) ?: return isoDate
        val month = monthNames.getOrNull(m) ?: return isoDate
        return "${parts[2]} $month ${parts[0]}"
    }

    fun isoDateToMonthLabel(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val monthNames = listOf(
            "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
            "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"
        )
        val m = parts[1].toIntOrNull()?.minus(1) ?: return isoDate
        val month = monthNames.getOrNull(m) ?: return isoDate
        return "$month ${parts[0]}"
    }

    /**
     * Parses a month label like "DECEMBER 2026" or "DEC 2026" into "2026-12" for chronological comparison.
     */
    fun monthLabelToYearMonth(label: String): String {
        val tokens = label.trim().uppercase(Locale.US).split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size < 2) return ""
        val monthMap = mapOf(
            "JAN" to "01", "JANUARY" to "01",
            "FEB" to "02", "FEBRUARY" to "02",
            "MAR" to "03", "MARCH" to "03",
            "APR" to "04", "APRIL" to "04",
            "MAY" to "05",
            "JUN" to "06", "JUNE" to "06",
            "JUL" to "07", "JULY" to "07",
            "AUG" to "08", "AUGUST" to "08",
            "SEP" to "09", "SEPT" to "09", "SEPTEMBER" to "09",
            "OCT" to "10", "OCTOBER" to "10",
            "NOV" to "11", "NOVEMBER" to "11",
            "DEC" to "12", "DECEMBER" to "12"
        )
        val mm = monthMap[tokens[0]] ?: return ""
        val year = tokens[1].takeIf { it.length == 4 && it.all(Char::isDigit) } ?: return ""
        return "$year-$mm"
    }

    /**
     * Returns a BranchSettings whose monthly counters and heading match [activeDate]'s month.
     * If the stored reportMonthLabel matches [activeDate]'s month, returns [branch] as-is (preserving manual baselines).
     * If [activeDate] is in a different month (e.g. rolled into a new month), computes totals live from [allBranchJobs]
     * for that month without losing the previously stored month's data.
     */
    fun resolveBranchForMonth(
        branch: BranchSettings,
        activeDate: String,
        allBranchJobs: List<DailyJob>
    ): BranchSettings {
        val activeMonthPrefix = activeDate.take(7)
        val activeMonthLabel = isoDateToMonthLabel(activeDate)
        if (activeMonthPrefix.length != 7 || activeMonthLabel.isBlank()) return branch

        val storedYearMonth = monthLabelToYearMonth(branch.reportMonthLabel)
        val matchesStoredMonth = if (storedYearMonth.isNotBlank()) {
            storedYearMonth == activeMonthPrefix
        } else {
            branch.reportMonthLabel.trim().equals(activeMonthLabel.trim(), ignoreCase = true)
        }
        if (matchesStoredMonth) return branch

        val monthJobs = allBranchJobs.filter { it.date.startsWith(activeMonthPrefix) }
        val bat = monthJobs.filter { it.parsedJobType == JobType.BATTERY }.sumOf { it.quantity }
        val sec = monthJobs.filter { it.parsedJobType == JobType.SECOND_HAND }.sumOf { it.quantity }
        val war = monthJobs.filter { it.parsedJobType == JobType.WARRANTY }.sumOf { it.quantity }
        val fwar = monthJobs.filter { it.parsedJobType == JobType.FREE_WARRANTY }.sumOf { it.quantity }
        val jmp = monthJobs.filter { it.parsedJobType == JobType.JUMPSTART }.sumOf { it.quantity }
        val trb = monthJobs.filter { it.parsedJobType == JobType.TROUBLESHOOT }.sumOf { it.quantity }
        val chg = monthJobs.filter { it.parsedJobType == JobType.CHARGING }.sumOf { it.quantity }

        return branch.copy(
            reportDate = activeDate,
            reportMonthLabel = activeMonthLabel,
            batteriesSold = bat,
            secondHandCount = sec,
            warrantyCount = war,
            freeWarrantyCount = fwar,
            jumpstartCount = jmp,
            troubleshootCount = trb,
            chargingCount = chg,
            totalBatterySalesNote = bat + sec
        )
    }

    fun shiftIsoDate(isoDate: String, deltaDays: Int): String {
        return try {
            val fmt = isoFormat()
            val parsed = fmt.parse(isoDate) ?: return isoDate
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                time = parsed
                add(Calendar.DAY_OF_MONTH, deltaDays)
            }
            fmt.format(cal.time)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun isoDateToEpochMillis(isoDate: String): Long? {
        return try {
            isoFormat().parse(isoDate)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun epochMillisToIsoDate(millis: Long): String {
        return isoFormat().format(Date(millis))
    }

    fun monthPeriodLabel(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return BangiSeedData.PERIOD_LABEL
        val year = parts[0].toIntOrNull() ?: return BangiSeedData.PERIOD_LABEL
        val monthIdx = (parts[1].toIntOrNull() ?: return BangiSeedData.PERIOD_LABEL) - 1
        val monthNames = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val month = monthNames.getOrNull(monthIdx) ?: return BangiSeedData.PERIOD_LABEL
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthIdx)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return "1 - $maxDay $month $year"
    }

    /**
     * Computes running monthly totals up to and including [activeDate] for each rider.
     * - Daily Sales (RM) and Daily Battery Jobs reset to 0 on days with no entry.
     * - Extra, Other Extra, Advance, Medical, Leave, and Monthly Jobs accumulate across the month.
     */
    fun computeRiderSummaries(
        branchId: String,
        branchRiders: List<RiderDailySales>,
        branchProfiles: List<RiderProfile>,
        activeDate: String
    ): List<RiderCumulativeSummary> {
        val activeMonth = activeDate.take(7) // yyyy-MM
        val defaultPeriod = monthPeriodLabel(activeDate)

        // Build unique rider identity list (profileId to uppercase name)
        val roster = mutableListOf<Pair<String, String>>()
        branchProfiles.forEach { p ->
            roster.add(p.id to p.name.trim().uppercase())
        }
        branchRiders.forEach { r ->
            val cleanName = r.riderName.trim().uppercase()
            val exists = roster.any { (profId, name) ->
                (r.riderProfileId.isNotBlank() && profId == r.riderProfileId) ||
                    name.equals(cleanName, ignoreCase = true)
            }
            if (!exists && cleanName.isNotEmpty()) {
                roster.add(r.riderProfileId to cleanName)
            }
        }

        return roster.map { (profId, name) ->
            val matchingDocs = branchRiders.filter { r ->
                (profId.isNotBlank() && r.riderProfileId == profId) ||
                    r.riderName.equals(name, ignoreCase = true)
            }
            val sameMonthUpToDate = matchingDocs.filter { r ->
                r.reportDate.startsWith(activeMonth) && r.reportDate <= activeDate
            }
            val dayRecord = matchingDocs.firstOrNull { it.reportDate == activeDate }
            val periodLabel = sameMonthUpToDate
                .maxByOrNull { it.reportDate }
                ?.monthlyPeriodLabel
                ?.takeIf { it.isNotBlank() }
                ?: defaultPeriod

            val profile = branchProfiles.firstOrNull { p ->
                (profId.isNotBlank() && p.id == profId) ||
                    p.name.equals(name, ignoreCase = true)
            }

            RiderCumulativeSummary(
                riderProfileId = profId,
                riderName = name,
                branchId = branchId,
                activeDate = activeDate,
                dayRecord = dayRecord,
                dailySalesRm = dayRecord?.dailySalesRm ?: 0.0,
                dailyBatteryJobs = dayRecord?.dailyBatteryJobs ?: 0L,
                extraTotalRm = sameMonthUpToDate.sumOf { it.extraRm },
                otherExtraTotalRm = sameMonthUpToDate.sumOf { it.otherExtraRm },
                advanceTotalRm = sameMonthUpToDate.sumOf { it.advanceRm },
                medicalTotalRm = sameMonthUpToDate.sumOf { it.medicalRm },
                leaveTotalDays = sameMonthUpToDate.sumOf { it.leaveDays },
                monthlyJobsTotal = sameMonthUpToDate.sumOf { it.monthlyJobs },
                monthlyPeriodLabel = periodLabel,
                isWorking = profile?.isWorking == true
            )
        }.sortedBy { it.riderName }
    }

    fun buildWhatsAppReport(
        settings: BranchSettings,
        activeDate: String,
        jobs: List<DailyJob>,
        stockItems: List<StockItem>,
        secondHandItems: List<SecondHandItem>,
        scrapItems: List<ScrapItem>,
        riderSummaries: List<RiderCumulativeSummary>,
        warrantyClaims: List<WarrantyClaim> = emptyList(),
        lastScrapClearDate: String = "",
        lastScrapClearUnits: Long = 0L,
        buyTransactions: List<BuyTransactionRecord> = emptyList()
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        val dailyTotalJobs = jobs.sumOf { it.quantity }
        appendLine("*${settings.branchName.uppercase()} Daily Job List — $displayDate*")
        appendLine()
        val dayBuyTx = buyTransactions
            .filter { it.date == activeDate }
            .sortedBy { it.createdAtMs }
        if (dayBuyTx.isEmpty()) {
            appendLine("*Buy / Refund / Expense:* None")
        } else {
            appendLine("*Buy / Refund / Expense*")
            dayBuyTx.forEach { tx ->
                val itemTxt = if (tx.type == BuyTransactionType.EXPENSE) {
                    tx.itemLabel.ifBlank { "Expense" }
                } else {
                    val base = tx.itemLabel.ifBlank { tx.type.label }
                    "$base x ${tx.quantity}"
                }
                val noteTxt = listOf(
                    tx.warrantyMonths.takeIf { it > 0 }?.let {
                        if (it == 1) "1m warranty (2nd-Hand)" else "${it}m warranty"
                    }.orEmpty(),
                    tx.note.trim(),
                    tx.deductedRiderName.trim().takeIf { it.isNotBlank() }?.let { "Deduct: $it" }.orEmpty()
                )
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                val noteSuffix = if (noteTxt.isNotBlank()) " ($noteTxt)" else ""
                appendLine("• ${tx.type.label}: $itemTxt - ${formatRm(tx.amountRm)}$noteSuffix")
            }
            val totalBuyOut = dayBuyTx.sumOf { it.amountRm }
            appendLine("*Total Out: ${formatRm(totalBuyOut)}*")
        }
        appendLine()
        appendLine("------------------------------------------")
        appendLine()
        if (jobs.isEmpty()) {
            appendLine("No jobs recorded.")
        } else {
            val productJobs = jobs.filter {
                it.parsedJobType == JobType.BATTERY || it.parsedJobType == JobType.SECOND_HAND
            }
            val serviceTotals = linkedMapOf<JobType, Long>()
            jobs.filter {
                it.parsedJobType != JobType.BATTERY && it.parsedJobType != JobType.SECOND_HAND
            }.forEach { job ->
                val type = job.parsedJobType
                serviceTotals[type] = (serviceTotals[type] ?: 0L) + job.quantity
            }

            productJobs.forEach { job ->
                val label = listOf(job.batterySize, job.brandModel)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { job.parsedJobType.label.uppercase() }
                when (job.parsedJobType) {
                    JobType.SECOND_HAND -> appendLine("$label - ${job.quantity} [2nd-Hand]")
                    else -> appendLine("$label - ${job.quantity}")
                }
            }

            serviceTotals.forEach { (type, qty) ->
                appendLine("${type.label} - $qty")
            }
        }
        appendLine()
        appendLine("*Total Jobs: $dailyTotalJobs*")
        val dailyServiceOrder = listOf(
            JobType.WARRANTY,
            JobType.FREE_WARRANTY,
            JobType.JUMPSTART,
            JobType.TROUBLESHOOT,
            JobType.CHARGING
        )
        dailyServiceOrder.forEach { serviceType ->
            val qty = jobs.filter { it.parsedJobType == serviceType }.sumOf { it.quantity }
            if (qty > 0L) {
                appendLine("${serviceType.label} Today: $qty")
            }
        }
        appendLine()
        appendLine("------------------------------------------")
        appendLine()
        appendLine("*Overall Sales Report — ${settings.reportMonthLabel}*")
        appendLine()
        appendLine("Batteries Sold: ${settings.batteriesSold}")
        appendLine("Warranty: ${settings.warrantyCount}")
        appendLine("Free Warranty: ${settings.freeWarrantyCount}")
        appendLine("Jumpstart: ${settings.jumpstartCount}")
        appendLine("Troubleshoot: ${settings.troubleshootCount}")
        appendLine("Battery Charging: ${settings.chargingCount}")
        appendLine("Second-Hand Battery: ${settings.secondHandCount}")
        appendLine()
        appendLine("*Total: ${settings.totalMonthlyServices}*")
        appendLine()
        appendLine("------------------------------------------")
        appendLine("*Stock Closing*")
        appendLine()
        val claimNewByStockId = countWarrantyClaimNewByStockId(stockItems, warrantyClaims)
        val grouped = stockItems
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
            .groupBy { it.groupName }
        grouped.forEach { (group, items) ->
            appendLine("*$group*")
            items.forEach { item ->
                val noteSuffix = item.displayDetail.trim()
                    .takeIf { it.isNotBlank() && it != item.quantity.toString() && it.none(Char::isDigit) }
                    ?.let { " ($it)" }
                    ?: ""
                val claimNew = claimNewByStockId[item.id] ?: 0L
                val warrantySuffix = formatStockWarrantySuffix(item.quantity, claimNew)
                appendLine("${item.variantName} - ${item.quantity}$noteSuffix$warrantySuffix")
            }
            appendLine()
        }
        val totalStock = stockItems.sumOf { it.quantity }
        val totalClaimNew = stockItems.sumOf { claimNewByStockId[it.id] ?: 0L }
        if (totalClaimNew > 0L) {
            appendLine("*Total Stock: $totalStock (Warranty Claim New - $totalClaimNew) = ${totalStock + totalClaimNew}*")
        } else {
            appendLine("*Total Stock: $totalStock*")
        }
        appendLine()
        appendLine("------------------------------------------")
        appendLine("*Second-Hand Battery List*")
        appendLine()
        secondHandItems.sortedBy { it.groupOrder }.forEach { item ->
            val value = buildString {
                if (item.detailText.isNotBlank()) {
                    append(item.detailText)
                } else if (item.quantity > 0) {
                    append(item.quantity)
                }
                if (item.floatingNote.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("+ (${item.floatingNote})")
                } else if (item.floatingQty > 0) {
                    if (isNotEmpty()) append(" ")
                    append("+ (${item.floatingQty} Floating)")
                }
            }
            appendLine("${item.sizeCode} : ${value.ifBlank { "0" }}")
        }
        appendLine()
        appendLine("------------------------------------------")
        appendLine("*Scrap Report — ${settings.reportMonthLabel}*")
        if (lastScrapClearDate.isNotBlank()) {
            val unitsPart = if (lastScrapClearUnits > 0L) " ($lastScrapClearUnits units)" else ""
            appendLine("Last Cleared: ${formatDisplayDate(lastScrapClearDate)}$unitsPart")
        }
        appendLine()
        scrapItems.sortedBy { it.groupOrder }.forEach { item ->
            appendLine("${item.categoryName} : ${item.quantity}")
        }
        appendLine()
        appendLine("*Total Scrap: ${scrapItems.sumOf { it.quantity }}*")
        appendLine()
        appendLine("------------------------------------------")
        appendLine("*Daily Rider Sales — $displayDate*")
        appendLine()
        val reportRiders = riderSummaries.filter { r ->
            r.isWorking ||
                r.hasDayEntry ||
                r.monthlyJobsTotal > 0L ||
                r.extraTotalRm > 0.0 ||
                r.otherExtraTotalRm > 0.0 ||
                r.advanceTotalRm > 0.0 ||
                r.medicalTotalRm > 0.0 ||
                r.leaveTotalDays > 0L
        }
        reportRiders.sortedByDescending { it.dailySalesRm }.forEach { r ->
            appendLine("*${r.riderName}*")
            appendLine("Daily Sales: ${formatRm(r.dailySalesRm)}")
            appendLine("Extra (Total): ${formatRm(r.extraTotalRm)}")
            appendLine("Other Extra (Total): ${formatRm(r.otherExtraTotalRm)}")
            appendLine("Advance (Total): ${if (r.advanceTotalRm > 0) formatRm(r.advanceTotalRm) else "-"}")
            appendLine("Medical (Total): ${if (r.medicalTotalRm > 0) formatRm(r.medicalTotalRm) else "-"}")
            appendLine("Leave (Total): ${if (r.leaveTotalDays > 0) "${r.leaveTotalDays} day(s)" else "-"}")
            appendLine("Daily Battery Jobs: ${r.dailyBatteryJobs}")
            appendLine("*${r.monthlyPeriodLabel}*: *${r.monthlyJobsTotal} MONTHLY JOBS*")
            appendLine()
        }
        val totalRiderMonthlyJobs = reportRiders.sumOf { it.monthlyJobsTotal }
        appendLine("Total Battery Sales (Month): $totalRiderMonthlyJobs")

        val nonRiderJobs = jobs.filter { !PaymentMethod.countsForRiderSales(it.paymentMethod) && it.netAmountRm > 0.0 }
        if (nonRiderJobs.isNotEmpty()) {
            val nonRiderTotal = nonRiderJobs.sumOf { it.netAmountRm }
            val riderPayTotal = jobs.filter { PaymentMethod.countsForRiderSales(it.paymentMethod) }.sumOf { it.netAmountRm }
            appendLine()
            appendLine("------------------------------------------")
            appendLine("*Payment Separation — $displayDate*")
            appendLine("Cash / QR / Bank (Rider): ${formatRm(riderPayTotal)}")
            val groupedNonRider = nonRiderJobs.groupBy { it.parsedPaymentMethod?.label ?: it.paymentMethod }
            groupedNonRider.forEach { (method, list) ->
                appendLine("$method (Non-Rider): ${formatRm(list.sumOf { it.netAmountRm })}")
            }
            appendLine("*Non-Rider Total: ${formatRm(nonRiderTotal)}*")
        }
    }

    fun buildStockListNote(
        branchName: String,
        activeDate: String,
        stockItems: List<StockItem>,
        warrantyClaims: List<WarrantyClaim> = emptyList()
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        val claimNewByStockId = countWarrantyClaimNewByStockId(stockItems, warrantyClaims)
        appendLine("*${branchName.uppercase()} Stock List — $displayDate*")
        appendLine()
        val grouped = stockItems
            .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.variantName })
            .groupBy { it.groupName.ifBlank { "OTHER" } }
        if (grouped.isEmpty()) {
            appendLine("No stock items recorded.")
        } else {
            grouped.forEach { (group, items) ->
                val groupSum = items.sumOf { it.quantity }
                val groupClaimNew = items.sumOf { claimNewByStockId[it.id] ?: 0L }
                val groupHeader = if (groupClaimNew > 0L) {
                    "*$group* ($groupSum + $groupClaimNew WCN = ${groupSum + groupClaimNew})"
                } else {
                    "*$group* ($groupSum)"
                }
                appendLine(groupHeader)
                items.forEach { item ->
                    val noteSuffix = item.displayDetail.trim()
                        .takeIf { it.isNotBlank() && it != item.quantity.toString() && it.none(Char::isDigit) }
                        ?.let { " ($it)" }
                        ?: ""
                    val claimNew = claimNewByStockId[item.id] ?: 0L
                    val warrantySuffix = formatStockWarrantySuffix(item.quantity, claimNew)
                    appendLine("- ${item.variantName}: ${item.quantity}$noteSuffix$warrantySuffix")
                }
                appendLine()
            }
        }
        val totalStock = stockItems.sumOf { it.quantity }
        val totalClaimNew = stockItems.sumOf { claimNewByStockId[it.id] ?: 0L }
        if (totalClaimNew > 0L) {
            appendLine("*Total Stock: $totalStock (Warranty Claim New - $totalClaimNew) = ${totalStock + totalClaimNew} units*")
        } else {
            appendLine("*Total Stock: $totalStock units*")
        }
    }

    private fun formatStockWarrantySuffix(qty: Long, claimNew: Long): String {
        if (claimNew <= 0L) return ""
        return " (Warranty Claim New - $claimNew) = ${qty + claimNew}"
    }

    private fun countWarrantyClaimNewByStockId(
        stockItems: List<StockItem>,
        warrantyClaims: List<WarrantyClaim>
    ): Map<String, Long> {
        if (stockItems.isEmpty() || warrantyClaims.isEmpty()) return emptyMap()
        val counts = mutableMapOf<String, Long>()
        val stockById = stockItems.associateBy { it.id }

        warrantyClaims
            .filter { it.parsedClaimType == WarrantyClaimType.NEW_BATTERY }
            .forEach { claim ->
                val linkedId = claim.deductedStockId.trim()
                val matchedId = if (linkedId.isNotEmpty() && stockById.containsKey(linkedId)) {
                    linkedId
                } else {
                    val cSize = claim.batterySize.trim().uppercase()
                    val cBrand = claim.brandModel.trim().uppercase()
                    stockItems.firstOrNull { item ->
                        val g = item.groupName.trim().uppercase()
                        val v = item.variantName.trim().uppercase()
                        cSize.isNotEmpty() && cBrand.isNotEmpty() &&
                            (g.equals(cSize, ignoreCase = true) || g.contains(cSize) || cSize.contains(g)) &&
                            (v.equals(cBrand, ignoreCase = true) || v.contains(cBrand) || cBrand.contains(v))
                    }?.id
                }
                if (!matchedId.isNullOrBlank()) {
                    counts[matchedId] = (counts[matchedId] ?: 0L) + 1L
                }
            }
        return counts
    }

    fun buildOrderStockNote(
        branchName: String,
        activeDate: String,
        orderItems: List<Pair<StockItem, Long>>
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        appendLine("*${branchName.uppercase()} Stock Order List — $displayDate*")
        appendLine()
        val valid = orderItems.filter { it.second > 0L }
        if (valid.isEmpty()) {
            appendLine("No items selected.")
        } else {
            val grouped = valid
                .sortedWith(compareBy<Pair<StockItem, Long>> { it.first.groupOrder }.thenBy { it.first.variantName })
                .groupBy { it.first.groupName.ifBlank { "OTHER" } }
            grouped.forEach { (group, entries) ->
                appendLine("*$group*")
                entries.forEach { (item, qty) ->
                    appendLine("- ${item.variantName}: Order $qty (Stock left: ${item.quantity})")
                }
                appendLine()
            }
            appendLine("*Total Order: ${valid.sumOf { it.second }} units*")
        }
    }

    fun buildSecondHandListNote(
        branchName: String,
        activeDate: String,
        items: List<SecondHandItem>
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        appendLine("*${branchName.uppercase()} 2nd-Hand Battery List — $displayDate*")
        appendLine()
        if (items.isEmpty()) {
            appendLine("No 2nd-hand stock recorded.")
            return@buildString
        }
        items.sortedBy { it.groupOrder }.forEachIndexed { idx, item ->
            val extra = buildList {
                if (item.detailText.isNotBlank()) add(item.detailText.trim())
                if (item.floatingQty > 0L) add("Floating: ${item.floatingQty}")
                if (item.floatingNote.isNotBlank()) add(item.floatingNote.trim())
            }
            val suffix = if (extra.isNotEmpty()) " (${extra.joinToString(" • ")})" else ""
            appendLine("${idx + 1}. ${item.sizeCode} : ${item.quantity}$suffix")
        }
        appendLine()
        val totalReady = items.sumOf { it.quantity }
        val totalFloating = items.sumOf { it.floatingQty }
        appendLine("*Total Ready: $totalReady units*")
        if (totalFloating > 0L) {
            appendLine("*Total Floating: $totalFloating units*")
        }
    }.trimEnd()

    fun buildScrapListNote(
        branchName: String,
        monthLabel: String,
        activeDate: String,
        items: List<ScrapItem>,
        lastScrapClearDate: String = "",
        lastScrapClearUnits: Long = 0L
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        appendLine("*${branchName.uppercase()} Scrap Battery List — $displayDate*")
        if (monthLabel.isNotBlank()) {
            appendLine("Month: $monthLabel")
        }
        if (lastScrapClearDate.isNotBlank()) {
            val unitsPart = if (lastScrapClearUnits > 0L) " ($lastScrapClearUnits units)" else ""
            appendLine("Last Cleared: ${formatDisplayDate(lastScrapClearDate)}$unitsPart")
        }
        appendLine()
        if (items.isEmpty()) {
            appendLine("No scrap entries recorded.")
            return@buildString
        }
        items.sortedBy { it.groupOrder }.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. ${item.categoryName} : ${item.quantity}")
        }
        appendLine()
        appendLine("*Total Scrap: ${items.sumOf { it.quantity }} units*")
    }.trimEnd()

    fun buildWarrantyClaimsNote(
        branchName: String,
        activeDate: String,
        claims: List<WarrantyClaim>
    ): String = buildString {
        val displayDate = formatDisplayDate(activeDate)
        val activeClaims = claims.filterNot { it.parsedStatus.isCompleted }
        appendLine("*${branchName.uppercase()} Warranty Claims — $displayDate*")
        appendLine()
        if (activeClaims.isEmpty()) {
            appendLine("No active warranty claims.")
            return@buildString
        }

        val sections = WarrantyClaimStatus.entries
            .filterNot { it.isCompleted }
            .mapNotNull { status ->
                val group = activeClaims.filter { it.parsedStatus == status }
                if (group.isEmpty()) null else status to group
            }

        sections.forEachIndexed { sectionIndex, (status, group) ->
            appendLine("*${status.label.uppercase()} (${group.size})*")
            appendLine()
            group.forEachIndexed { index, claim ->
                val sizeBrand = listOf(claim.batterySize, claim.brandModel)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { "WARRANTY ITEM" }
                val stockTag = if (claim.parsedClaimType == WarrantyClaimType.NEW_BATTERY && claim.deductedStockId.isNotBlank()) {
                    " [Stock -1]"
                } else ""
                appendLine("${index + 1}. $sizeBrand (${claim.parsedClaimType.label})$stockTag")

                val line2Parts = buildList {
                    if (claim.date.isNotBlank()) add("Date: ${formatDisplayDate(claim.date)}")
                    if (claim.customerPlate.isNotBlank()) add(claim.customerPlate)
                    if (claim.customerPhone.isNotBlank()) add(claim.customerPhone)
                }
                if (line2Parts.isNotEmpty()) {
                    appendLine("   ${line2Parts.joinToString(" • ")}")
                }

                val line3Parts = buildList {
                    if (claim.supplier.isNotBlank()) add("Supplier: ${claim.supplier}")
                    if (claim.serialNo.isNotBlank()) add("S/N: ${claim.serialNo}")
                }
                if (line3Parts.isNotEmpty()) {
                    appendLine("   ${line3Parts.joinToString(" • ")}")
                }

                if (claim.note.isNotBlank()) {
                    appendLine("   Note: ${claim.note}")
                }
                appendLine()
            }
            if (sectionIndex < sections.lastIndex) {
                appendLine("--------------------")
                appendLine()
            }
        }

        val summaryParts = sections.map { (status, group) -> "${status.label}: ${group.size}" }
        appendLine("*Total Active Claims: ${activeClaims.size}*")
        if (summaryParts.isNotEmpty()) {
            appendLine(summaryParts.joinToString(" • "))
        }
    }.trimEnd()
}
