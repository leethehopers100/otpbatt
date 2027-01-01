package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.DailyJob
import com.example.data.ReportFormatter
import com.example.ui.theme.AppTemplate
import com.example.ui.theme.ReceiptPaperSize
import com.example.ui.theme.ReceiptTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class GeneratedReceipt(
    val uri: Uri,
    val file: File,
    val previewBitmap: Bitmap
)

object ReceiptPdfHelper {

    suspend fun generateReceiptPreview(
        context: Context,
        branchName: String,
        branchAddress: String = "",
        branchPhone: String = "",
        job: DailyJob,
        receiptTemplate: ReceiptTemplate = ReceiptTemplate.CLASSIC_GRADIENT,
        appTemplate: AppTemplate = AppTemplate.NEURAL_CYAN,
        paperSize: ReceiptPaperSize = ReceiptPaperSize.COMPACT
    ): Result<GeneratedReceipt> = runCatching {
        val (uri, pdfFile) = generateReceiptPdf(
            context = context,
            branchName = branchName,
            branchAddress = branchAddress,
            branchPhone = branchPhone,
            job = job,
            receiptTemplate = receiptTemplate,
            appTemplate = appTemplate,
            paperSize = paperSize
        )
        val bitmap = withContext(Dispatchers.IO) {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    require(renderer.pageCount > 0) { "Generated PDF has no pages." }
                    renderer.openPage(0).use { page ->
                        val scale = if (paperSize == ReceiptPaperSize.A4) 2.0f else 2.4f
                        val bmpWidth = (page.width * scale).toInt().coerceAtLeast(1)
                        val bmpHeight = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }
        GeneratedReceipt(uri = uri, file = pdfFile, previewBitmap = bitmap)
    }

    fun shareGeneratedReceipt(
        context: Context,
        branchName: String,
        job: DailyJob,
        uri: Uri,
        pdfFile: File
    ): Result<Unit> = runCatching {
        val label = listOf(job.batterySize, job.brandModel)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val shareText = buildString {
            append("Receipt - $branchName")
            if (label.isNotBlank()) append("\n$label (x${job.quantity})")
            if (job.amountRm > 0.0 || job.discountRm > 0.0) {
                append("\nTotal: ${ReportFormatter.formatRm(job.netAmountRm)}")
            }
            if (job.customerPlate.isNotBlank()) {
                append("\nPlate: ${job.customerPlate}")
            }
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Receipt - $branchName (${ReportFormatter.formatDisplayDate(job.date)})")
            putExtra(Intent.EXTRA_TEXT, shareText)
            clipData = ClipData.newUri(context.contentResolver, pdfFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share PDF Receipt").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            throw ActivityNotFoundException("No app available to share PDF receipts.").apply { initCause(e) }
        }
    }

    private suspend fun generateReceiptPdf(
        context: Context,
        branchName: String,
        branchAddress: String,
        branchPhone: String,
        job: DailyJob,
        receiptTemplate: ReceiptTemplate,
        appTemplate: AppTemplate,
        paperSize: ReceiptPaperSize
    ): Pair<Uri, File> = withContext(Dispatchers.IO) {
        val receiptsDir = File(context.cacheDir, "receipts").apply {
            if (!exists()) mkdirs()
            listFiles()?.forEach { old ->
                if (old.isFile && old.name.endsWith(".pdf")) old.delete()
            }
        }

        val safeDate = job.date.replace(Regex("[^0-9]"), "").ifEmpty {
            SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        }
        val shortCode = buildReceiptCode(job)
        val sizeSuffix = if (paperSize == ReceiptPaperSize.A4) "_A4" else ""
        val outFile = File(receiptsDir, "PB_Receipt_${safeDate}_${shortCode}${sizeSuffix}.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(paperSize.widthPt, paperSize.heightPt, 1).create()
        val page = document.startPage(pageInfo)

        try {
            val cleanBranch = branchName.ifBlank { "PB" }
            val receiptNo = "RCP-$safeDate-$shortCode"
            val w = paperSize.widthPt.toFloat()
            val h = paperSize.heightPt.toFloat()
            val margin = if (paperSize == ReceiptPaperSize.A4) 40f else 24f

            when (receiptTemplate) {
                ReceiptTemplate.CLASSIC_GRADIENT ->
                    drawStyledReceipt(page.canvas, w, h, margin, cleanBranch, branchAddress, branchPhone, receiptNo, job, appTemplate, isA4 = paperSize == ReceiptPaperSize.A4, mode = StyleMode.CLASSIC)
                ReceiptTemplate.MINIMAL_CLEAN ->
                    drawStyledReceipt(page.canvas, w, h, margin, cleanBranch, branchAddress, branchPhone, receiptNo, job, appTemplate, isA4 = paperSize == ReceiptPaperSize.A4, mode = StyleMode.MINIMAL)
                ReceiptTemplate.DARK_EXECUTIVE ->
                    drawStyledReceipt(page.canvas, w, h, margin, cleanBranch, branchAddress, branchPhone, receiptNo, job, appTemplate, isA4 = paperSize == ReceiptPaperSize.A4, mode = StyleMode.EXECUTIVE)
                ReceiptTemplate.THERMAL_POS ->
                    drawThermalReceipt(page.canvas, w, h, margin, cleanBranch, branchAddress, branchPhone, receiptNo, job, isA4 = paperSize == ReceiptPaperSize.A4)
            }
            document.finishPage(page)
            outFile.outputStream().use { stream -> document.writeTo(stream) }
        } finally {
            document.close()
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        uri to outFile
    }

    private enum class StyleMode { CLASSIC, MINIMAL, EXECUTIVE }

    private fun buildReceiptCode(job: DailyJob): String {
        val source = job.id.ifBlank {
            "${job.date}|${job.batterySize}|${job.brandModel}|${job.customerPlate}|${System.currentTimeMillis()}"
        }
        return abs(source.hashCode()).toString(36).uppercase(Locale.US).takeLast(4).padStart(4, '0')
    }

    private fun drawStyledReceipt(
        canvas: Canvas,
        width: Float,
        height: Float,
        margin: Float,
        branchName: String,
        branchAddress: String,
        branchPhone: String,
        receiptNo: String,
        job: DailyJob,
        appTemplate: AppTemplate,
        isA4: Boolean,
        mode: StyleMode
    ) {
        val contentWidth = width - margin * 2f
        val accentStart = Color.parseColor(appTemplate.palette.accentHexStart)
        val accentEnd = Color.parseColor(appTemplate.palette.accentHexEnd)
        val deepNavy = Color.parseColor("#0F172A")
        val goldBright = Color.parseColor("#FBBF24")
        val darkInk = Color.parseColor("#0F172A")
        val mutedInk = Color.parseColor("#475569")
        val softSurface = Color.parseColor("#F4F6F9")
        val borderColor = Color.parseColor("#CBD5E1")
        val dividerColor = Color.parseColor("#E2E8F0")

        val scale = if (isA4) 1.18f else 1f
        val addrClean = branchAddress.trim()
        val phoneClean = branchPhone.trim()
        val extraHeaderLines = (if (addrClean.isNotBlank()) 1 else 0) + (if (phoneClean.isNotBlank()) 1 else 0)
        val headerHeight = (if (isA4) 136f else 112f) + (extraHeaderLines * 14f)

        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val yAfterHeader: Float = when (mode) {
            StyleMode.CLASSIC, StyleMode.EXECUTIVE -> {
                val startC = if (mode == StyleMode.EXECUTIVE) deepNavy else accentStart
                val endC = if (mode == StyleMode.EXECUTIVE) Color.parseColor("#1E293B") else accentEnd
                canvas.drawRect(
                    0f, 0f, width, headerHeight,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(0f, 0f, width, headerHeight, startC, endC, Shader.TileMode.CLAMP)
                    }
                )
                if (mode == StyleMode.EXECUTIVE) {
                    canvas.drawRect(0f, headerHeight - 4f, width, headerHeight, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldBright })
                } else {
                    val deco = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(24, 255, 255, 255) }
                    canvas.drawCircle(width - 30f, 20f, 68f * scale, deco)
                }

                val tagColor = if (mode == StyleMode.EXECUTIVE) goldBright else Color.WHITE
                canvas.drawText(
                    if (isA4) "OFFICIAL INVOICE / RECEIPT" else "OFFICIAL RECEIPT",
                    margin, 28f * scale,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = tagColor
                        textSize = 9.5f * scale
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        letterSpacing = 0.1f
                    }
                )
                canvas.drawText(
                    branchName.uppercase(Locale.US).take(30),
                    margin, 56f * scale,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 20f * scale
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                )
                var metaY = 74f * scale
                val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(225, 255, 255, 255)
                    textSize = 10f * scale
                }
                canvas.drawText("PB Automotive Battery & Road Assist", margin, metaY, subHeaderPaint)
                if (addrClean.isNotBlank()) {
                    metaY += 14f
                    canvas.drawText(addrClean.take(if (isA4) 76 else 52), margin, metaY, subHeaderPaint)
                }
                if (phoneClean.isNotBlank()) {
                    metaY += 14f
                    canvas.drawText("Tel: $phoneClean", margin, metaY, subHeaderPaint)
                }

                val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tagColor
                    textSize = 10.5f * scale
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val rightSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 255, 255, 255)
                    textSize = 9.5f * scale
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(ReportFormatter.formatDisplayDate(job.date), width - margin, 28f * scale, rightBold)
                canvas.drawText(receiptNo, width - margin, 44f * scale, rightSub)
                canvas.drawText(SimpleDateFormat("hh:mm a", Locale.US).format(Date()), width - margin, 60f * scale, rightSub)
                headerHeight + (if (isA4) 30f else 22f)
            }

            StyleMode.MINIMAL -> {
                canvas.drawRect(0f, 0f, 9f, height, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentStart })
                val badgeRect = RectF(margin, 28f, margin + 44f, 66f)
                canvas.drawRoundRect(badgeRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepNavy })
                canvas.drawText(
                    "PB", margin + 22f, 53f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE; textSize = 18f; textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                )
                canvas.drawText(
                    branchName.uppercase(Locale.US).take(26),
                    margin + 56f, 44f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = darkInk; textSize = 19f * scale
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                )
                var metaY = 60f
                val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 9.5f * scale }
                canvas.drawText("Automotive Battery & Road Assist", margin + 56f, metaY, subP)
                if (addrClean.isNotBlank()) { metaY += 13f; canvas.drawText(addrClean.take(if (isA4) 70 else 44), margin + 56f, metaY, subP) }
                if (phoneClean.isNotBlank()) { metaY += 13f; canvas.drawText("Tel: $phoneClean", margin + 56f, metaY, subP) }

                val rBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentStart; textSize = 10f * scale; textAlign = Paint.Align.RIGHT
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val rSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 9.5f * scale; textAlign = Paint.Align.RIGHT }
                canvas.drawText(ReportFormatter.formatDisplayDate(job.date), width - margin, 42f, rBold)
                canvas.drawText(receiptNo, width - margin, 57f, rSub)

                val lineY = maxOf(86f, metaY + 14f)
                canvas.drawLine(margin, lineY, width - margin, lineY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentStart; strokeWidth = 2f })
                lineY + (if (isA4) 26f else 20f)
            }
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk; textSize = 9.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); letterSpacing = 0.05f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk; textSize = 12f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 11f * scale }
        val rightBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dividerColor; strokeWidth = 1f }
        val boxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softSurface }

        var y = yAfterHeader

        // Customer Box
        if (job.hasCustomerInfo) {
            val bH = 54f * scale
            canvas.drawRoundRect(RectF(margin, y, width - margin, y + bH), 10f, 10f, boxFill)
            canvas.drawRoundRect(RectF(margin, y, width - margin, y + bH), 10f, 10f, borderPaint)
            canvas.drawText("CUSTOMER DETAILS", margin + 14f, y + 19f * scale, labelPaint)
            val parts = buildList {
                if (job.customerPlate.isNotBlank()) add("Vehicle Plate: ${job.customerPlate}")
                if (job.customerPhone.isNotBlank()) add("Tel: ${job.customerPhone}")
            }
            canvas.drawText(parts.joinToString("   •   "), margin + 14f, y + 39f * scale, valuePaint)
            y += bH + (if (isA4) 24f else 18f)
        }

        // Item Table
        val tHeaderH = 28f * scale
        canvas.drawRoundRect(RectF(margin, y, width - margin, y + tHeaderH), 8f, 8f, boxFill)
        canvas.drawText("ITEM / SERVICE DESCRIPTION", margin + 12f, y + 18f * scale, labelPaint)
        canvas.drawText("QTY", width - margin - (if (isA4) 130f else 96f), y + 18f * scale, Paint(labelPaint).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText("AMOUNT", width - margin - 12f, y + 18f * scale, Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT })

        y += tHeaderH + (if (isA4) 24f else 18f)
        val itemTitle = job.batterySize.ifBlank { job.parsedJobType.label }
        val itemSub = "${job.brandModel.ifBlank { job.parsedJobType.label }}  •  ${job.parsedJobType.label}"
        canvas.drawText(itemTitle.take(32), margin + 12f, y, valuePaint)
        canvas.drawText("${job.quantity}", width - margin - (if (isA4) 130f else 96f), y, Paint(valuePaint).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText(
            if (job.amountRm > 0.0) ReportFormatter.formatRm(job.amountRm) else "-",
            width - margin - 12f, y, rightBold
        )
        y += 16f * scale
        val subItemPaint = Paint(bodyPaint).apply { color = mutedInk; textSize = 10f * scale }
        canvas.drawText(itemSub.take(50), margin + 12f, y, subItemPaint)

        y += if (isA4) 28f else 18f
        canvas.drawLine(margin, y, width - margin, y, dividerPaint)
        y += if (isA4) 24f else 18f

        // Subtotal / Discount
        val discInk = Color.parseColor("#B45309")
        if (job.discountRm > 0.0 && job.amountRm > 0.0) {
            canvas.drawText("Subtotal", margin + 12f, y, bodyPaint)
            canvas.drawText(ReportFormatter.formatRm(job.amountRm), width - margin - 12f, y, rightBody)
            y += 18f * scale
            val dp = Paint(bodyPaint).apply { color = discInk }
            canvas.drawText("Discount", margin + 12f, y, dp)
            canvas.drawText("-${ReportFormatter.formatRm(job.discountRm)}", width - margin - 12f, y, Paint(dp).apply { textAlign = Paint.Align.RIGHT })
            y += 18f * scale
        }

        // Total Box
        val (totalBg, totalInk) = when (mode) {
            StyleMode.EXECUTIVE -> deepNavy to goldBright
            StyleMode.MINIMAL -> softSurface to accentStart
            StyleMode.CLASSIC -> Color.parseColor("#D1FAE5") to Color.parseColor("#047857")
        }
        val totalBoxH = 50f * scale
        val totalLeft = if (isA4) width * 0.44f else margin
        val totalRect = RectF(totalLeft, y, width - margin, y + totalBoxH)
        canvas.drawRoundRect(totalRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = totalBg })
        if (mode == StyleMode.MINIMAL) {
            canvas.drawRoundRect(totalRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentStart; style = Paint.Style.STROKE; strokeWidth = 1.5f
            })
        }
        canvas.drawText(
            "TOTAL AMOUNT", totalLeft + 14f, y + 30f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = totalInk; textSize = 11f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); letterSpacing = 0.04f
            }
        )
        val totalStr = if (job.amountRm > 0.0 || job.discountRm > 0.0) ReportFormatter.formatRm(job.netAmountRm) else "RM 0.00"
        canvas.drawText(
            totalStr, width - margin - 14f, y + 32f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = totalInk; textSize = 19f * scale; textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        y += totalBoxH + (if (isA4) 28f else 20f)

        // Metadata rows
        val payLabel = job.parsedPaymentMethod?.label ?: job.paymentMethod.trim()
        if (payLabel.isNotBlank()) {
            canvas.drawText("Payment Method", margin + 12f, y, subItemPaint)
            canvas.drawText(payLabel, width - margin - 12f, y, rightBold)
            y += 19f * scale
        }
        if (job.scrapCategory.isNotBlank() && job.scrapQty > 0L) {
            canvas.drawText("Trade-in / Scrap Returned", margin + 12f, y, subItemPaint)
            canvas.drawText("${job.scrapCategory} ×${job.scrapQty}", width - margin - 12f, y, rightBold)
            y += 19f * scale
        }
        if (job.riderName.isNotBlank() && !job.riderName.equals("WALK-IN", ignoreCase = true)) {
            canvas.drawText("Served By", margin + 12f, y, subItemPaint)
            canvas.drawText(job.riderName, width - margin - 12f, y, rightBold)
            y += 19f * scale
        }

        // Note Box
        if (job.note.isNotBlank()) {
            y += 8f
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = darkInk; textSize = 10.5f * scale }
            val layout = StaticLayout.Builder
                .obtain(job.note.take(360), 0, job.note.take(360).length, textPaint, (contentWidth - 28f).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()
            val noteH = (layout.height + 36f * scale).coerceAtMost(150f * scale)
            canvas.drawRoundRect(
                RectF(margin, y, width - margin, y + noteH), 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFBEB") }
            )
            canvas.drawText("NOTE", margin + 14f, y + 18f * scale, Paint(labelPaint).apply { color = Color.parseColor("#B45309") })
            canvas.save()
            canvas.translate(margin + 14f, y + 26f * scale)
            layout.draw(canvas)
            canvas.restore()
            y += noteH + 20f
        }

        // Extra A4 signature & warranty section
        if (isA4) {
            val sigTop = height - 150f
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#94A3B8"); strokeWidth = 1f }
            canvas.drawLine(margin, sigTop, margin + 180f, sigTop, sigPaint)
            canvas.drawLine(width - margin - 180f, sigTop, width - margin, sigTop, sigPaint)
            canvas.drawText("Customer Signature", margin, sigTop + 16f, subItemPaint)
            canvas.drawText("Authorized Representative", width - margin, sigTop + 16f, Paint(subItemPaint).apply { textAlign = Paint.Align.RIGHT })
        }

        // Footer
        val footerTop = height - (if (isA4) 90f else 68f)
        canvas.drawLine(margin, footerTop, width - margin, footerTop, dividerPaint)
        canvas.drawText(
            "Thank you for your business!", width / 2f, footerTop + 22f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (mode == StyleMode.EXECUTIVE) deepNavy else accentStart
                textSize = 12f * scale; textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "Please keep this receipt for warranty reference.", width / 2f, footerTop + 38f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 9.5f * scale; textAlign = Paint.Align.CENTER }
        )
        canvas.drawText(
            listOf(branchName, phoneClean.takeIf { it.isNotBlank() }?.let { "Tel: $it" }, "PB Official Receipt").filterNotNull().joinToString(" • "),
            width / 2f, footerTop + 53f * scale,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 9f * scale; textAlign = Paint.Align.CENTER }
        )
    }

    private fun drawThermalReceipt(
        canvas: Canvas,
        width: Float,
        height: Float,
        margin: Float,
        branchName: String,
        branchAddress: String,
        branchPhone: String,
        receiptNo: String,
        job: DailyJob,
        isA4: Boolean
    ) {
        val ink = Color.parseColor("#111827")
        val muted = Color.parseColor("#4B5563")
        val mono = Typeface.MONOSPACE
        val monoBold = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val scale = if (isA4) 1.18f else 1f

        canvas.drawColor(Color.parseColor("#FCFCFA"))

        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF"); strokeWidth = 1.2f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 18f * scale; textAlign = Paint.Align.CENTER; typeface = monoBold }
        val centerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 9.5f * scale; textAlign = Paint.Align.CENTER; typeface = mono }
        val leftText = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 10.5f * scale; typeface = mono }
        val leftBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11f * scale; typeface = monoBold }
        val rightText = Paint(leftText).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(leftBold).apply { textAlign = Paint.Align.RIGHT }

        var y = 44f
        canvas.drawText("*** PB BATTERY ***", width / 2f, y, centerBold); y += 18f * scale
        canvas.drawText(branchName.uppercase(Locale.US).take(30), width / 2f, y, centerSub); y += 14f * scale
        if (branchAddress.isNotBlank()) {
            canvas.drawText(branchAddress.trim().take(if (isA4) 64 else 42), width / 2f, y, centerSub); y += 13f * scale
        }
        if (branchPhone.isNotBlank()) {
            canvas.drawText("TEL: ${branchPhone.trim()}", width / 2f, y, centerSub); y += 13f * scale
        }
        canvas.drawText("DATE: ${ReportFormatter.formatDisplayDate(job.date)}", width / 2f, y, centerSub); y += 13f * scale
        canvas.drawText("REF : $receiptNo", width / 2f, y, centerSub); y += 18f * scale
        canvas.drawLine(margin, y, width - margin, y, dashPaint); y += 22f * scale

        if (job.hasCustomerInfo) {
            if (job.customerPlate.isNotBlank()) {
                canvas.drawText("PLATE", margin, y, leftText)
                canvas.drawText(job.customerPlate.uppercase(Locale.US), width - margin, y, rightBold)
                y += 16f * scale
            }
            if (job.customerPhone.isNotBlank()) {
                canvas.drawText("PHONE", margin, y, leftText)
                canvas.drawText(job.customerPhone, width - margin, y, rightText)
                y += 16f * scale
            }
            y += 4f; canvas.drawLine(margin, y, width - margin, y, dashPaint); y += 20f * scale
        }

        canvas.drawText("ITEM", margin, y, leftBold)
        canvas.drawText("QTY", width - 135f * scale, y, Paint(leftBold).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText("AMT (RM)", width - margin, y, rightBold); y += 18f * scale

        val itemTitle = job.batterySize.ifBlank { job.parsedJobType.label }
        canvas.drawText(itemTitle.take(26), margin, y, leftBold)
        canvas.drawText("${job.quantity}", width - 135f * scale, y, Paint(leftBold).apply { textAlign = Paint.Align.CENTER })
        canvas.drawText(if (job.amountRm > 0.0) String.format(Locale.US, "%.2f", job.amountRm) else "0.00", width - margin, y, rightBold); y += 15f * scale
        canvas.drawText(listOf(job.brandModel, job.parsedJobType.label).filter { it.isNotBlank() }.joinToString(" / ").take(42), margin, y, Paint(leftText).apply { color = muted; textSize = 9.5f * scale })
        y += 22f * scale; canvas.drawLine(margin, y, width - margin, y, dashPaint); y += 20f * scale

        if (job.discountRm > 0.0) {
            canvas.drawText("SUBTOTAL", margin, y, leftText)
            canvas.drawText(ReportFormatter.formatRm(job.amountRm), width - margin, y, rightText); y += 16f * scale
            canvas.drawText("DISCOUNT", margin, y, leftText)
            canvas.drawText("-${ReportFormatter.formatRm(job.discountRm)}", width - margin, y, rightText); y += 18f * scale
        }

        val totalBig = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 16f * scale; typeface = monoBold }
        canvas.drawText("TOTAL", margin, y + 4f, totalBig)
        canvas.drawText(if (job.amountRm > 0.0 || job.discountRm > 0.0) ReportFormatter.formatRm(job.netAmountRm) else "RM 0.00", width - margin, y + 4f, Paint(totalBig).apply { textAlign = Paint.Align.RIGHT })
        y += 28f * scale; canvas.drawLine(margin, y, width - margin, y, dashPaint); y += 20f * scale

        val payLabel = job.parsedPaymentMethod?.label ?: job.paymentMethod.trim()
        if (payLabel.isNotBlank()) { canvas.drawText("PAYMENT", margin, y, leftText); canvas.drawText(payLabel.uppercase(Locale.US), width - margin, y, rightBold); y += 16f * scale }
        if (job.scrapCategory.isNotBlank() && job.scrapQty > 0L) { canvas.drawText("TRADE-IN", margin, y, leftText); canvas.drawText("${job.scrapCategory} x${job.scrapQty}", width - margin, y, rightText); y += 16f * scale }
        if (job.riderName.isNotBlank() && !job.riderName.equals("WALK-IN", ignoreCase = true)) { canvas.drawText("TECH", margin, y, leftText); canvas.drawText(job.riderName, width - margin, y, rightText); y += 16f * scale }

        val barTop = height - (if (isA4) 140f else 118f)
        canvas.drawLine(margin, barTop - 16f, width - margin, barTop - 16f, dashPaint)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        val seed = abs(receiptNo.hashCode())
        var bx = width * 0.2f
        var idx = 0
        while (bx < width * 0.8f) {
            val bw = if (((seed shr (idx % 16)) + idx) % 3 == 0) 3.5f else 1.5f
            val gap = if (((seed shr (idx % 12)) + idx * 7) % 2 == 0) 2.5f else 4f
            canvas.drawRect(bx, barTop, bx + bw, barTop + 34f, barPaint)
            bx += bw + gap; idx++
        }
        canvas.drawText(receiptNo, width / 2f, barTop + 50f, centerSub)
        canvas.drawText("THANK YOU • KEEP FOR WARRANTY", width / 2f, barTop + 70f, centerSub)
        canvas.drawText("PB Official Receipt", width / 2f, barTop + 86f, centerSub)
    }
}
