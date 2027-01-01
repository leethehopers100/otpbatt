package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.ReportFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PayslipPdfHelper {

    suspend fun generateAndSharePayslip(
        context: Context,
        branchName: String,
        payslip: CalculatedPayslip
    ): Result<Unit> = runCatching {
        val file = withContext(Dispatchers.IO) {
            val outDir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safeName = payslip.displayName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "staff" }
            val safeMonth = payslip.monthKey.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val pdfFile = File(outDir, "payslip_${safeName}_${safeMonth}.pdf")

            val width = 595 // A4 width in pt
            val height = 842 // A4 height in pt
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(width, height, 1).create()
            val page = doc.startPage(pageInfo)
            drawPayslip(page.canvas, width.toFloat(), height.toFloat(), branchName, payslip)
            doc.finishPage(page)

            FileOutputStream(pdfFile).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()
            pdfFile
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Payslip - ${payslip.displayName} (${payslip.monthLabel})")
            putExtra(
                Intent.EXTRA_TEXT,
                "Payslip for ${payslip.displayName} • ${payslip.monthLabel} (${branchName.uppercase()})"
            )
            clipData = ClipData.newUri(context.contentResolver, "Payslip PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Payslip PDF")
        context.startActivity(chooser)
    }

    private fun drawPayslip(
        canvas: Canvas,
        width: Float,
        height: Float,
        branchName: String,
        p: CalculatedPayslip
    ) {
        val margin = 42f
        val contentWidth = width - margin * 2f

        val bgWhite = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, width, height, bgWhite)

        // Header Banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 76, 129) }
        canvas.drawRoundRect(RectF(margin, 38f, width - margin, 134f), 16f, 16f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 12f
        }
        canvas.drawText("MONTHLY PAYSLIP", margin + 22f, 74f, titlePaint)
        canvas.drawText(branchName.uppercase(), margin + 22f, 96f, subPaint)
        canvas.drawText("Period: ${p.monthLabel}", margin + 22f, 114f, subPaint)

        // Employee Info Box
        var y = 166f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 98, 110)
            textSize = 11f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 36)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valueRightPaint = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 48, 56)
            textSize = 12f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 76, 129)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(224, 229, 236)
            strokeWidth = 1f
        }

        val infoBox = RectF(margin, y, width - margin, y + 66f)
        val infoFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(245, 248, 252) }
        canvas.drawRoundRect(infoBox, 12f, 12f, infoFill)
        canvas.drawText("EMPLOYEE NAME", margin + 16f, y + 24f, labelPaint)
        canvas.drawText(p.displayName.uppercase(), margin + 16f, y + 46f, valuePaint)

        val rightColX = width - margin - 16f
        val labelRight = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("BATTERY UNITS / SALES", rightColX, y + 24f, labelRight)
        canvas.drawText(
            "${p.batteryUnits} units • ${ReportFormatter.formatRm(p.auto.totalSalesRm)}",
            rightColX,
            y + 46f,
            valueRightPaint
        )

        y += 96f

        fun drawRow(label: String, amount: String, bold: Boolean = false, colorOverride: Int? = null) {
            val lp = if (bold) Paint(rowLabelPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) } else rowLabelPaint
            val vp = Paint(valueRightPaint).apply {
                textSize = 12f
                if (!bold) typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                if (colorOverride != null) color = colorOverride
            }
            canvas.drawText(label, margin + 8f, y, lp)
            canvas.drawText(amount, width - margin - 8f, y, vp)
            y += 24f
        }

        // Earnings Section
        canvas.drawText("EARNINGS", margin + 8f, y, sectionTitlePaint)
        y += 10f
        canvas.drawLine(margin, y, width - margin, y, dividerPaint)
        y += 22f

        if (p.basicSalaryRm > 0.0) drawRow("Basic Salary", ReportFormatter.formatRm(p.basicSalaryRm))
        drawRow(
            "Battery Sales (${p.batteryUnits} x ${ReportFormatter.formatRm(p.effectiveBatteryRateRm)})",
            ReportFormatter.formatRm(p.batteryPayRm)
        )
        if (p.commissionRm > 0.0) drawRow("Commission", ReportFormatter.formatRm(p.commissionRm))
        if (p.otPayRm > 0.0) {
            drawRow("Overtime (${String.format("%.1f", p.otHours)} hrs x ${ReportFormatter.formatRm(p.otRatePerHourRm)})", ReportFormatter.formatRm(p.otPayRm))
        }
        if (p.extraRm > 0.0) drawRow("Extra", ReportFormatter.formatRm(p.extraRm))
        if (p.otherExtraRm > 0.0) drawRow("Other Extra", ReportFormatter.formatRm(p.otherExtraRm))
        if (p.medicalRm > 0.0) drawRow("Medical Claim", ReportFormatter.formatRm(p.medicalRm))

        canvas.drawLine(margin, y - 10f, width - margin, y - 10f, dividerPaint)
        y += 10f
        drawRow("GROSS PAY", ReportFormatter.formatRm(p.grossPayRm), bold = true)

        y += 16f

        // Deductions Section
        canvas.drawText("DEDUCTIONS", margin + 8f, y, sectionTitlePaint)
        y += 10f
        canvas.drawLine(margin, y, width - margin, y, dividerPaint)
        y += 22f

        if (p.advanceRm > 0.0) drawRow("Advance", "- ${ReportFormatter.formatRm(p.advanceRm)}", colorOverride = Color.rgb(185, 28, 28))
        if (p.epfEmployeeRm > 0.0) drawRow("KWSP / EPF (Employee ${p.profile.epfEmployeePercent}%)", "- ${ReportFormatter.formatRm(p.epfEmployeeRm)}", colorOverride = Color.rgb(185, 28, 28))
        if (p.socsoEmployeeRm > 0.0) drawRow("SOCSO (Employee)", "- ${ReportFormatter.formatRm(p.socsoEmployeeRm)}", colorOverride = Color.rgb(185, 28, 28))
        if (p.totalDeductionsRm <= 0.0) drawRow("No deductions", ReportFormatter.formatRm(0.0))

        canvas.drawLine(margin, y - 10f, width - margin, y - 10f, dividerPaint)
        y += 10f
        drawRow("TOTAL DEDUCTIONS", ReportFormatter.formatRm(p.totalDeductionsRm), bold = true, colorOverride = Color.rgb(185, 28, 28))

        // Net Pay Highlight Box
        y += 20f
        val netBox = RectF(margin, y, width - margin, y + 66f)
        val netFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 252, 231) }
        val netStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 163, 74)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(netBox, 14f, 14f, netFill)
        canvas.drawRoundRect(netBox, 14f, 14f, netStroke)

        val netLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 128, 61)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val netAmount = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 83, 45)
            textSize = 24f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("NET PAY", margin + 20f, y + 41f, netLabel)
        canvas.drawText(ReportFormatter.formatRm(p.netPayRm), width - margin - 20f, y + 42f, netAmount)

        // Employer Contribution Footer Box
        y += 90f
        canvas.drawText("EMPLOYER CONTRIBUTIONS (INFO)", margin + 8f, y, sectionTitlePaint)
        y += 10f
        canvas.drawLine(margin, y, width - margin, y, dividerPaint)
        y += 22f
        drawRow("KWSP / EPF (Employer ${p.profile.epfEmployerPercent}%)", ReportFormatter.formatRm(p.epfEmployerRm))
        drawRow("SOCSO (Employer)", ReportFormatter.formatRm(p.socsoEmployerRm))
        drawRow("Total Employer Cost", ReportFormatter.formatRm(p.totalEmployerCostRm), bold = true)

        if (p.auto.leaveDays > 0L) {
            y += 6f
            drawRow("Leave Days Recorded", "${p.auto.leaveDays} day${if (p.auto.leaveDays == 1L) "" else "s"}")
        }

        // Bottom signature line
        val footY = height - 64f
        canvas.drawLine(margin, footY, width - margin, footY, dividerPaint)
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 128, 140)
            textSize = 10f
        }
        canvas.drawText(
            "Generated by PB • ${ReportFormatter.formatDisplayDate(ReportFormatter.todayIsoDate())}",
            margin,
            footY + 20f,
            footPaint
        )
    }
}
