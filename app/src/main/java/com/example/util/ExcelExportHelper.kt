package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.DailyJob
import com.example.data.ReportFormatter
import com.example.data.RiderCumulativeSummary
import com.example.data.ScrapItem
import com.example.data.SecondHandItem
import com.example.data.StockItem
import com.example.data.WarrantyClaim
import com.example.data.WarrantyClaimType
import java.io.File

/**
 * Generates UTF-8 BOM CSV files opened cleanly by Microsoft Excel, Google Sheets,
 * and WPS Office via the existing FileProvider cache directory.
 */
object ExcelExportHelper {

    private const val UTF8_BOM = "\uFEFF"

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun row(vararg cells: Any?): String =
        cells.joinToString(",") { cell -> csvEscape(cell?.toString().orEmpty()) }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifBlank { "pb_export" }

    private fun writeAndShareCsv(
        context: Context,
        fileName: String,
        chooserTitle: String,
        csvBody: String
    ) {
        runCatching {
            val exportDir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safeName = if (fileName.endsWith(".csv", ignoreCase = true)) fileName else "$fileName.csv"
            val file = File(exportDir, sanitizeFileName(safeName))
            file.writeText(UTF8_BOM + csvBody, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, safeName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure { err ->
            Toast.makeText(
                context,
                err.message ?: "Unable to export Excel file",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun shareStockTemplateCsv(context: Context, branchName: String = "") {
        val csv = buildString {
            appendLine(row("Category", "Brand", "Quantity", "Warranty Qty", "Price RM", "Detail"))
            appendLine(row("NS40ZL", "AMARON GO", 2, 0, 240, ""))
            appendLine(row("NS40ZL", "CAMEL", 4, 0, 195, ""))
            appendLine(row("NS60L", "CENTURY MARATHONER", 3, 1, 250, "Sample note"))
            appendLine(row("DIN55", "AMARON PRO", 2, 0, 320, ""))
            appendLine(row("NS70", "VARTA", 1, 0, 360, ""))
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_Stock_Template.csv",
            chooserTitle = "Export Stock Excel Template",
            csvBody = csv
        )
    }

    fun shareSecondHandTemplateCsv(context: Context) {
        val csv = buildString {
            appendLine(row("Size", "Ready Qty", "Floating Qty", "Detail", "Floating Note"))
            appendLine(row("NS40ZL", 2, 0, "Tested good", ""))
            appendLine(row("NS60L", 1, 1, "1", "1 Floating"))
            appendLine(row("DIN55", 1, 0, "", ""))
        }
        writeAndShareCsv(
            context = context,
            fileName = "PB_2ndHand_Template.csv",
            chooserTitle = "Export 2nd-Hand Excel Template",
            csvBody = csv
        )
    }

    fun shareScrapTemplateCsv(context: Context) {
        val csv = buildString {
            appendLine(row("Category", "Quantity"))
            appendLine(row("S", 10))
            appendLine(row("M", 6))
            appendLine(row("L", 4))
            appendLine(row("XL", 2))
        }
        writeAndShareCsv(
            context = context,
            fileName = "PB_Scrap_Template.csv",
            chooserTitle = "Export Scrap Excel Template",
            csvBody = csv
        )
    }

    fun shareStockReportCsv(
        context: Context,
        branchName: String,
        activeDate: String,
        stockItems: List<StockItem>,
        warrantyClaims: List<WarrantyClaim> = emptyList()
    ) {
        val wcnMap = warrantyClaims
            .filter { it.parsedClaimType == WarrantyClaimType.NEW_BATTERY }
            .groupBy { "${it.batterySize.trim().uppercase()}|${it.brandModel.trim().uppercase()}" }
            .mapValues { (_, list) -> list.size.toLong() }

        // Matches StockImportParser headers on the first 6 columns so exported files can be re-uploaded cleanly.
        val csv = buildString {
            appendLine(row("Category", "Brand", "Quantity", "Warranty Qty", "Price RM", "Detail", "Warranty Claim New", "Total With WCN"))
            stockItems
                .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.groupName }.thenBy { it.variantName })
                .forEach { item ->
                    val key = "${item.groupName.trim().uppercase()}|${item.variantName.trim().uppercase()}"
                    val wcn = wcnMap[key] ?: 0L
                    appendLine(
                        row(
                            item.groupName,
                            item.variantName,
                            item.quantity,
                            item.warrantyQty,
                            item.unitPriceRm?.let { String.format(java.util.Locale.US, "%.2f", it) }.orEmpty(),
                            item.displayDetail,
                            wcn,
                            item.quantity + wcn
                        )
                    )
                }
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_Stock_Report_${activeDate}.csv",
            chooserTitle = "Export Stock Report (Excel)",
            csvBody = csv
        )
    }

    fun shareSecondHandReportCsv(
        context: Context,
        branchName: String,
        activeDate: String,
        items: List<SecondHandItem>
    ) {
        val csv = buildString {
            appendLine(row("Size", "Ready Qty", "Floating Qty", "Detail", "Floating Note"))
            items.forEach { item ->
                appendLine(row(item.sizeCode, item.quantity, item.floatingQty, item.detailText, item.floatingNote))
            }
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_2ndHand_Report_${activeDate}.csv",
            chooserTitle = "Export 2nd-Hand Report (Excel)",
            csvBody = csv
        )
    }

    fun shareScrapReportCsv(
        context: Context,
        branchName: String,
        activeDate: String,
        items: List<ScrapItem>,
        clearHistory: List<ScrapClearRecord>
    ) {
        val csv = buildString {
            appendLine(row("Category", "Quantity"))
            items.forEach { item ->
                appendLine(row(item.categoryName, item.quantity))
            }
            if (clearHistory.isNotEmpty()) {
                appendLine()
                appendLine(row("Scrap Clear History"))
                appendLine(row("Clear Date", "Units Cleared", "Breakdown", "Note"))
                clearHistory.forEach { rec ->
                    appendLine(row(rec.date, rec.totalUnits, rec.breakdown, rec.note))
                }
            }
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_Scrap_Report_${activeDate}.csv",
            chooserTitle = "Export Scrap Report (Excel)",
            csvBody = csv
        )
    }

    fun shareDailyReportCsv(
        context: Context,
        branchName: String,
        activeDate: String,
        jobs: List<DailyJob>,
        stockItems: List<StockItem>,
        secondHandItems: List<SecondHandItem>,
        scrapItems: List<ScrapItem>,
        riderSummaries: List<RiderCumulativeSummary>,
        warrantyClaims: List<WarrantyClaim>,
        lastScrapClearDate: String = "",
        lastScrapClearUnits: Long = 0L,
        buyTransactions: List<BuyTransactionRecord> = emptyList()
    ) {
        val wcnMap = warrantyClaims
            .filter { it.parsedClaimType == WarrantyClaimType.NEW_BATTERY }
            .groupBy { "${it.batterySize.trim().uppercase()}|${it.brandModel.trim().uppercase()}" }
            .mapValues { (_, list) -> list.size.toLong() }

        val csv = buildString {
            appendLine(row("PB DAILY CLOSING REPORT", branchName.ifBlank { "BRANCH" }, activeDate))
            appendLine()

            val dayBuyTx = buyTransactions
                .filter { it.date == activeDate }
                .sortedBy { it.createdAtMs }
            appendLine(row("BUY / REFUND / EXPENSE"))
            appendLine(row("Date", "Type", "Item", "Qty", "Warranty", "Amount RM", "Payment", "Rider Deducted", "Note"))
            if (dayBuyTx.isEmpty()) {
                appendLine(row(activeDate, "None", "", "", "", "0.00", "", "", ""))
            } else {
                dayBuyTx.forEach { tx ->
                    appendLine(
                        row(
                            tx.date,
                            tx.type.label,
                            tx.itemLabel,
                            if (tx.type == BuyTransactionType.EXPENSE) "" else tx.quantity,
                            when {
                                tx.warrantyMonths == 1 -> "1m (2nd-Hand)"
                                tx.warrantyMonths > 1 -> "${tx.warrantyMonths}m"
                                else -> ""
                            },
                            String.format(java.util.Locale.US, "%.2f", tx.amountRm),
                            tx.paymentMethod,
                            tx.deductedRiderName,
                            tx.note
                        )
                    )
                }
                appendLine(
                    row(
                        "",
                        "TOTAL OUT",
                        "",
                        "",
                        "",
                        String.format(java.util.Locale.US, "%.2f", dayBuyTx.sumOf { it.amountRm }),
                        "",
                        "",
                        ""
                    )
                )
            }
            appendLine()

            appendLine(row("DAILY JOBS"))
            appendLine(row("Date", "Type", "Size/Service", "Brand", "Qty", "Payment", "Rider", "Net RM", "Scrap Note", "Discount RM"))
            jobs.forEach { j ->
                appendLine(
                    row(
                        j.date,
                        j.jobType,
                        j.batterySize,
                        j.brandModel,
                        j.quantity,
                        j.paymentMethod,
                        j.riderName.ifBlank { "WALK-IN" },
                        String.format(java.util.Locale.US, "%.2f", j.netAmountRm),
                        j.scrapCategory,
                        String.format(java.util.Locale.US, "%.2f", j.discountRm)
                    )
                )
            }
            appendLine()

            appendLine(row("RIDERS SUMMARY"))
            appendLine(row("Rider", "Today Sales RM", "Today Jobs", "Monthly Jobs", "Extra RM", "Other Extra RM", "Advance RM", "Medical RM", "Leave Days"))
            riderSummaries.forEach { r ->
                appendLine(
                    row(
                        r.riderName,
                        String.format(java.util.Locale.US, "%.2f", r.dailySalesRm),
                        r.dailyBatteryJobs,
                        r.monthlyJobsTotal,
                        String.format(java.util.Locale.US, "%.2f", r.extraTotalRm),
                        String.format(java.util.Locale.US, "%.2f", r.otherExtraTotalRm),
                        String.format(java.util.Locale.US, "%.2f", r.advanceTotalRm),
                        String.format(java.util.Locale.US, "%.2f", r.medicalTotalRm),
                        r.leaveTotalDays
                    )
                )
            }
            appendLine()

            appendLine(row("STOCK CLOSING"))
            appendLine(row("Category", "Brand", "Quantity", "Warranty Qty", "Price RM", "Detail", "Warranty Claim New", "Total With WCN"))
            stockItems
                .sortedWith(compareBy<StockItem> { it.groupOrder }.thenBy { it.groupName }.thenBy { it.variantName })
                .forEach { item ->
                    val key = "${item.groupName.trim().uppercase()}|${item.variantName.trim().uppercase()}"
                    val wcn = wcnMap[key] ?: 0L
                    appendLine(
                        row(
                            item.groupName,
                            item.variantName,
                            item.quantity,
                            item.warrantyQty,
                            item.unitPriceRm?.let { String.format(java.util.Locale.US, "%.2f", it) }.orEmpty(),
                            item.displayDetail,
                            wcn,
                            item.quantity + wcn
                        )
                    )
                }
            appendLine()

            appendLine(row("2ND-HAND STOCK"))
            appendLine(row("Size", "Ready Qty", "Floating Qty", "Detail", "Floating Note"))
            secondHandItems.forEach { item ->
                appendLine(row(item.sizeCode, item.quantity, item.floatingQty, item.detailText, item.floatingNote))
            }
            appendLine()

            appendLine(row("SCRAP STOCK"))
            if (lastScrapClearDate.isNotBlank()) {
                appendLine(row("Last Cleared", lastScrapClearDate, "$lastScrapClearUnits units"))
            }
            appendLine(row("Category", "Quantity"))
            scrapItems.forEach { item ->
                appendLine(row(item.categoryName, item.quantity))
            }
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_Daily_Report_${activeDate}.csv",
            chooserTitle = "Export Daily Closing Report (Excel)",
            csvBody = csv
        )
    }

    fun shareAttendanceReportCsv(
        context: Context,
        branchName: String,
        monthLabel: String,
        records: List<RiderAttendanceRecord>
    ) {
        val csv = buildString {
            appendLine(row("Date", "Rider", "Clock In", "Clock Out", "Duration", "Minutes", "Note"))
            records
                .sortedWith(compareBy<RiderAttendanceRecord> { it.date }.thenBy { it.riderName }.thenBy { it.clockInTime })
                .forEach { rec ->
                    val mins = RiderAttendanceStore.computeDurationMinutes(rec)
                    val dur = if (rec.isOpen) "On Duty" else RiderAttendanceStore.formatDuration(mins)
                    appendLine(
                        row(
                            rec.date,
                            rec.riderName,
                            if (rec.clockInTime.isNotBlank()) RiderAttendanceStore.formatTime12h(rec.clockInTime) else "—",
                            if (rec.clockOutTime.isNotBlank()) RiderAttendanceStore.formatTime12h(rec.clockOutTime) else "On Duty",
                            dur,
                            if (rec.isOpen) "" else mins,
                            rec.note
                        )
                    )
                }
        }
        val tag = branchName.ifBlank { "PB" }
        writeAndShareCsv(
            context = context,
            fileName = "${tag}_Working_Hours_${monthLabel}.csv",
            chooserTitle = "Export Working Hours Report (Excel)",
            csvBody = csv
        )
    }
}
