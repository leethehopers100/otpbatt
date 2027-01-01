package com.example.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

data class ParsedStockRow(
    val id: String,
    val groupName: String,
    val variantName: String,
    val quantity: Long,
    val warrantyQty: Long = 0L,
    val unitPriceRm: Double? = null,
    val displayDetail: String = ""
)

enum class StockImportMode(val label: String) {
    SET_QTY("Replace Qty"),
    ADD_QTY("Add to Stock (+)")
}

data class StockImportResult(
    val sourceLabel: String,
    val rows: List<ParsedStockRow>,
    val error: String? = null,
    val dailyReport: ParsedDailyReport? = null
)

data class ParsedJobRow(
    val batterySize: String,
    val brandModel: String,
    val quantity: Long,
    val jobType: JobType = JobType.BATTERY
)

data class ParsedMonthlySummary(
    val batteriesSold: Long = 0L,
    val warrantyCount: Long = 0L,
    val freeWarrantyCount: Long = 0L,
    val jumpstartCount: Long = 0L,
    val troubleshootCount: Long = 0L,
    val chargingCount: Long = 0L,
    val secondHandCount: Long = 0L
)

data class ParsedSecondHandRow(
    val sizeCode: String,
    val quantity: Long = 0L,
    val floatingQty: Long = 0L,
    val detailText: String = "",
    val floatingNote: String = ""
)

data class ParsedScrapRow(
    val categoryName: String,
    val quantity: Long = 0L
)

data class ParsedRiderRow(
    val riderName: String,
    val dailySalesRm: Double = 0.0,
    val extraRm: Double = 0.0,
    val otherExtraRm: Double = 0.0,
    val advanceRm: Double = 0.0,
    val medicalRm: Double = 0.0,
    val leaveDays: Long = 0L,
    val dailyBatteryJobs: Long = 0L,
    val monthlyJobs: Long = 0L,
    val monthlyPeriodLabel: String = ""
)

data class ParsedDailyReport(
    val branchName: String? = null,
    val reportDateIso: String? = null,
    val reportMonthLabel: String? = null,
    val hasJobsSection: Boolean = false,
    val jobs: List<ParsedJobRow> = emptyList(),
    val monthlySummary: ParsedMonthlySummary? = null,
    val hasStockSection: Boolean = false,
    val stockRows: List<ParsedStockRow> = emptyList(),
    val hasSecondHandSection: Boolean = false,
    val secondHandRows: List<ParsedSecondHandRow> = emptyList(),
    val hasScrapSection: Boolean = false,
    val scrapRows: List<ParsedScrapRow> = emptyList(),
    val hasRiderSection: Boolean = false,
    val riderRows: List<ParsedRiderRow> = emptyList(),
    val totalBatterySalesNote: Long? = null
) {
    val hasNonStockSections: Boolean
        get() = hasJobsSection ||
            monthlySummary != null ||
            hasSecondHandSection ||
            hasScrapSection ||
            hasRiderSection

    val hasAnyContent: Boolean
        get() = hasJobsSection ||
            monthlySummary != null ||
            stockRows.isNotEmpty() ||
            hasSecondHandSection ||
            hasScrapSection ||
            hasRiderSection
}

object StockImportParser {

    private val ole2Header = byteArrayOf(
        0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
        0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
    )

    private const val MAX_BYTES = 10 * 1024 * 1024 // 10 MB safety cap

    fun parseFromUri(contentResolver: ContentResolver, uri: Uri): StockImportResult {
        val displayName = resolveDisplayName(contentResolver, uri) ?: "selected file"
        val lowerName = displayName.lowercase()
        val mime = contentResolver.getType(uri)?.lowercase().orEmpty()

        val bytes = try {
            contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) {
                        return StockImportResult(displayName, emptyList(), "File is too large (max 10 MB).")
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return StockImportResult(displayName, emptyList(), "Unable to open $displayName.")
        } catch (e: Exception) {
            return StockImportResult(displayName, emptyList(), "Failed to read file: ${e.message ?: "Unknown error"}")
        }

        if (bytes.isEmpty()) {
            return StockImportResult(displayName, emptyList(), "The selected file is empty.")
        }

        if (hasOle2Magic(bytes) || lowerName.endsWith(".xls") || lowerName.endsWith(".doc")) {
            val isModernZip = lowerName.endsWith(".xlsx") || lowerName.endsWith(".docx") ||
                (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())
            if (!isModernZip) {
                return StockImportResult(
                    displayName,
                    emptyList(),
                    "Legacy .xls/.doc format isn't supported. Please save as .xlsx, .csv, .docx, or .txt, or paste the list into Paste Note."
                )
            }
        }

        return try {
            val result = when {
                lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml") -> parseXlsxResult(displayName, bytes)
                lowerName.endsWith(".docx") || mime.contains("wordprocessingml") -> parseDocxResult(displayName, bytes)
                lowerName.endsWith(".csv") || mime.contains("csv") -> parseTextNoteResult(displayName, decodeUtf8(bytes), forceTable = true)
                lowerName.endsWith(".tsv") || mime.contains("tab-separated") -> parseTextNoteResult(displayName, decodeUtf8(bytes), forceTable = true)
                isZipBytes(bytes) -> {
                    val entries = readZipEntryNames(bytes)
                    when {
                        entries.any { it.startsWith("xl/") } -> parseXlsxResult(displayName, bytes)
                        entries.any { it.startsWith("word/") } -> parseDocxResult(displayName, bytes)
                        else -> StockImportResult(displayName, emptyList())
                    }
                }
                else -> parseTextNoteResult(displayName, decodeUtf8(bytes))
            }

            if (result.dailyReport?.hasNonStockSections == true && result.dailyReport.hasAnyContent) {
                result
            } else if (result.rows.isEmpty()) {
                StockImportResult(
                    displayName,
                    emptyList(),
                    "No stock or daily report data found. Upload a Daily Report note/file, columns (Size | Brand | Qty | Price), or notes like:\n*NS40ZL*\nAMARON GO - 2"
                )
            } else {
                result.copy(rows = expandSlashParsedRows(result.rows))
            }
        } catch (e: Exception) {
            StockImportResult(
                displayName,
                emptyList(),
                "Could not parse $displayName: ${e.message ?: "Unsupported format"}"
            )
        }
    }

    fun parseStockOnlyFromUri(contentResolver: ContentResolver, uri: Uri): StockImportResult {
        val displayName = resolveDisplayName(contentResolver, uri) ?: "selected file"
        val lowerName = displayName.lowercase()
        val mime = contentResolver.getType(uri)?.lowercase().orEmpty()

        val bytes = try {
            contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) {
                        return StockImportResult(displayName, emptyList(), "File is too large (max 10 MB).")
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return StockImportResult(displayName, emptyList(), "Unable to open $displayName.")
        } catch (e: Exception) {
            return StockImportResult(displayName, emptyList(), "Failed to read file: ${e.message ?: "Unknown error"}")
        }

        if (bytes.isEmpty()) {
            return StockImportResult(displayName, emptyList(), "The selected file is empty.")
        }

        if (hasOle2Magic(bytes) || lowerName.endsWith(".xls") || lowerName.endsWith(".doc")) {
            val isModernZip = lowerName.endsWith(".xlsx") || lowerName.endsWith(".docx") ||
                (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte())
            if (!isModernZip) {
                return StockImportResult(
                    displayName,
                    emptyList(),
                    "Legacy .xls/.doc format isn't supported. Please save as .xlsx, .csv, .docx, or .txt, or paste the stock list."
                )
            }
        }

        return try {
            val rawRows = when {
                lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml") -> parseXlsxStockOnly(bytes)
                lowerName.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                    val lines = extractDocxLines(bytes)
                    parseStockOnlyTextNote(lines.joinToString("\n"))
                }
                lowerName.endsWith(".csv") || mime.contains("csv") ->
                    parseStockOnlyTextNote(decodeUtf8(bytes), forceTable = true)
                lowerName.endsWith(".tsv") || mime.contains("tab-separated") ->
                    parseStockOnlyTextNote(decodeUtf8(bytes), forceTable = true)
                isZipBytes(bytes) -> {
                    val entries = readZipEntryNames(bytes)
                    when {
                        entries.any { it.startsWith("xl/") } -> parseXlsxStockOnly(bytes)
                        entries.any { it.startsWith("word/") } -> parseStockOnlyTextNote(extractDocxLines(bytes).joinToString("\n"))
                        else -> emptyList()
                    }
                }
                else -> parseStockOnlyTextNote(decodeUtf8(bytes))
            }

            if (rawRows.isEmpty()) {
                StockImportResult(
                    displayName,
                    emptyList(),
                    "No stock items found. Use columns (Category/Size | Brand | Qty | Price) or notes like:\n*NS40ZL*\nAMARON GO - 2"
                )
            } else {
                StockImportResult(displayName, expandSlashParsedRows(rawRows))
            }
        } catch (e: Exception) {
            StockImportResult(
                displayName,
                emptyList(),
                "Could not parse $displayName: ${e.message ?: "Unsupported format"}"
            )
        }
    }

    fun parseStockOnlyTextNoteResult(sourceLabel: String, rawText: String): StockImportResult {
        val rows = parseStockOnlyTextNote(rawText)
        return if (rows.isEmpty()) {
            StockImportResult(
                sourceLabel = sourceLabel,
                rows = emptyList(),
                error = "No stock items found. Example format:\n*NS40ZL*\nAMARON GO - 2\nCENTURY MARATHONER - 1"
            )
        } else {
            StockImportResult(sourceLabel = sourceLabel, rows = rows)
        }
    }

    private fun parseStockOnlyTextNote(rawText: String, forceTable: Boolean = false): List<ParsedStockRow> {
        val cleaned = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        val nonEmptyLines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmptyLines.isEmpty()) return emptyList()

        // If user pasted a full WhatsApp report containing a *Stock Closing* section, extract ONLY the stock section accurately.
        val stockSectionStart = nonEmptyLines.indexOfFirst { isStockClosingHeader(normalizeHeaderCheck(it)) }
        if (stockSectionStart >= 0) {
            val sectionLines = mutableListOf<String>()
            for (i in (stockSectionStart + 1) until nonEmptyLines.size) {
                val line = nonEmptyLines[i]
                val clean = normalizeHeaderCheck(line)
                if (isSeparatorLine(line)) continue
                if (isJobListHeader(clean) || isOverallSalesHeader(clean) || isSecondHandHeader(clean) ||
                    isScrapHeader(clean) || isRiderSalesHeader(clean) || isPaymentSeparationHeader(clean)
                ) {
                    break
                }
                sectionLines.add(line)
            }
            val parsedSection = parseWhatsAppStockNote(sectionLines)
            if (parsedSection.isNotEmpty()) return expandSlashParsedRows(parsedSection)
        }

        return parseTextNote(rawText, forceTable = forceTable)
    }

    private fun parseXlsxStockOnly(bytes: ByteArray): List<ParsedStockRow> {
        val allSheets = extractAllXlsxSheets(bytes)
        if (allSheets.isEmpty()) return emptyList()

        // If there are multiple sheets, prefer sheets containing stock keywords or combine all sheets with sheet name as fallback category.
        val combinedRows = mutableListOf<ParsedStockRow>()
        for ((sheetName, sheetRows) in allSheets) {
            if (sheetRows.isEmpty()) continue
            val tableParsed = parseTableRows(sheetRows, defaultGroup = cleanGroupHeader(sheetName).takeIf {
                it.isNotBlank() && !it.startsWith("SHEET") && !it.equals("STOCK", ignoreCase = true)
            } ?: "GENERAL")
            if (tableParsed.isNotEmpty()) {
                combinedRows.addAll(tableParsed)
                continue
            }
            // Fallback: convert row cells to lines preserving single-cell category headers (e.g., NS40ZL, DIN55)
            val lines = sheetRows.mapNotNull { r ->
                val nonBlank = r.map { it.trim() }.filter { it.isNotEmpty() }
                when {
                    nonBlank.isEmpty() -> null
                    nonBlank.size == 1 -> nonBlank.first()
                    else -> nonBlank.joinToString(" - ")
                }
            }
            val noteParsed = parseWhatsAppStockNote(lines)
            if (noteParsed.isNotEmpty()) {
                val fallbackGroup = cleanGroupHeader(sheetName).takeIf {
                    it.isNotBlank() && !it.startsWith("SHEET") && !it.equals("STOCK", ignoreCase = true)
                }
                combinedRows.addAll(
                    if (fallbackGroup != null) {
                        noteParsed.map { row ->
                            if (row.groupName == "GENERAL") row.copy(groupName = fallbackGroup) else row
                        }
                    } else noteParsed
                )
            }
        }
        return combinedRows
    }

    fun parseTextNoteResult(
        sourceLabel: String,
        rawText: String,
        forceTable: Boolean = false
    ): StockImportResult {
        val cleaned = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        val nonEmptyLines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmptyLines.isEmpty()) {
            return StockImportResult(sourceLabel, emptyList())
        }

        // First detect if this matches a full or multi-section Daily Report note
        if (looksLikeDailyReport(nonEmptyLines)) {
            val report = parseDailyReportLines(nonEmptyLines)
            if (report.hasNonStockSections && report.hasAnyContent) {
                return StockImportResult(
                    sourceLabel = sourceLabel,
                    rows = report.stockRows,
                    dailyReport = report
                )
            }
        }

        val rows = parseTextNote(rawText, forceTable = forceTable)
        return StockImportResult(sourceLabel = sourceLabel, rows = rows)
    }

    fun parseTextNote(rawText: String, forceTable: Boolean = false): List<ParsedStockRow> {
        val cleaned = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        val nonEmptyLines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmptyLines.isEmpty()) return emptyList()

        // Detect delimited table (CSV/TSV/semicolon)
        val firstLine = nonEmptyLines.first()
        val tabCount = nonEmptyLines.count { '\t' in it }
        val commaCount = nonEmptyLines.count { ',' in it }
        val semiCount = nonEmptyLines.count { ';' in it }
        val looksTabular = forceTable ||
            (tabCount >= 2 && tabCount >= nonEmptyLines.size / 2) ||
            (commaCount >= 2 && commaCount >= nonEmptyLines.size / 2) ||
            (semiCount >= 2 && semiCount >= nonEmptyLines.size / 2)

        if (looksTabular) {
            val delim = when {
                '\t' in firstLine || tabCount >= maxOf(commaCount, semiCount) -> '\t'
                ';' in firstLine && semiCount > commaCount -> ';'
                else -> ','
            }
            val tableRows = nonEmptyLines.map { splitCsvLine(it, delim) }
            val parsed = parseTableRows(tableRows)
            if (parsed.isNotEmpty()) return expandSlashParsedRows(parsed)
        }

        // Otherwise parse WhatsApp / plain-text Stock Closing format
        return expandSlashParsedRows(parseWhatsAppStockNote(nonEmptyLines))
    }

    private fun parseXlsxResult(sourceLabel: String, bytes: ByteArray): StockImportResult {
        val rawRows = extractXlsxRows(bytes)
        if (rawRows.isEmpty()) return StockImportResult(sourceLabel, emptyList())

        val lineCandidates = rawRows.map { row ->
            row.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\t")
        }.filter { it.isNotBlank() }

        if (looksLikeDailyReport(lineCandidates)) {
            val report = parseDailyReportLines(lineCandidates)
            if (report.hasNonStockSections && report.hasAnyContent) {
                return StockImportResult(
                    sourceLabel = sourceLabel,
                    rows = report.stockRows,
                    dailyReport = report
                )
            }
        }

        val stockOnly = parseXlsxStockOnly(bytes)
        if (stockOnly.isNotEmpty()) return StockImportResult(sourceLabel, stockOnly)

        val tableParsed = parseTableRows(rawRows)
        if (tableParsed.isNotEmpty()) return StockImportResult(sourceLabel, tableParsed)

        val lines = rawRows.map { r -> r.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" - ") }
            .filter { it.isNotBlank() }
        return StockImportResult(sourceLabel, parseWhatsAppStockNote(lines))
    }

    private fun parseDocxResult(sourceLabel: String, bytes: ByteArray): StockImportResult {
        val lines = extractDocxLines(bytes)
        if (lines.isEmpty()) return StockImportResult(sourceLabel, emptyList())
        return parseTextNoteResult(sourceLabel, lines.joinToString("\n"))
    }

    private fun extractAllXlsxSheets(bytes: ByteArray): List<Pair<String, List<List<String>>>> {
        val zipEntries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name.replace('\\', '/')
                if (name == "xl/sharedStrings.xml" ||
                    name == "xl/workbook.xml" ||
                    (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))
                ) {
                    zipEntries[name] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }
        val sheetKeys = zipEntries.keys
            .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
            .sortedWith(compareBy { key ->
                Regex("sheet(\\d+)\\.xml").find(key)?.groupValues?.get(1)?.toIntOrNull() ?: 999
            })
        if (sheetKeys.isEmpty()) return emptyList()

        val sheetNames = zipEntries["xl/workbook.xml"]?.let { parseWorkbookSheetNames(it) }.orEmpty()
        val sharedStrings = zipEntries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) }.orEmpty()

        return sheetKeys.mapIndexed { idx, key ->
            val name = sheetNames.getOrNull(idx).orEmpty().ifBlank { "Sheet${idx + 1}" }
            name to parseWorksheetXml(zipEntries.getValue(key), sharedStrings)
        }
    }

    private fun parseWorkbookSheetNames(xmlBytes: ByteArray): List<String> {
        val names = mutableListOf<String>()
        return try {
            val parser = newPullParser(decodeUtf8(xmlBytes))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && localTag(parser.name) == "sheet") {
                    val name = parser.getAttributeValue(null, "name").orEmpty().trim()
                    if (name.isNotBlank()) names.add(name)
                }
                event = parser.next()
            }
            names
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractXlsxRows(bytes: ByteArray): List<List<String>> {
        val sheets = extractAllXlsxSheets(bytes)
        return sheets.firstOrNull()?.second.orEmpty()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = newPullParser(decodeUtf8(xmlBytes))
        var inSi = false
        var inText = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = localTag(parser.name)
                    if (tag == "si") {
                        inSi = true
                        current.setLength(0)
                    } else if (inSi && tag == "t") {
                        inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inText) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    val tag = localTag(parser.name)
                    if (tag == "t") {
                        inText = false
                    } else if (tag == "si") {
                        result.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = newPullParser(decodeUtf8(xmlBytes))

        var currentRow = mutableListOf<Pair<Int, String>>()
        var inRow = false
        var cellColIdx = -1
        var cellType = ""
        var inValue = false
        var inInlineText = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableListOf()
                        }
                        "c" -> {
                            if (inRow) {
                                val ref = parser.getAttributeValue(null, "r").orEmpty()
                                cellColIdx = columnRefToIndex(ref, currentRow.size)
                                cellType = parser.getAttributeValue(null, "t").orEmpty()
                                cellText.setLength(0)
                            }
                        }
                        "v" -> if (inRow) inValue = true
                        "t" -> if (inRow && cellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inRow && (inValue || inInlineText)) {
                        cellText.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            if (inRow) {
                                val raw = cellText.toString().trim()
                                val resolved = when (cellType) {
                                    "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                                    else -> raw
                                }
                                if (cellColIdx >= 0) {
                                    currentRow.add(cellColIdx to resolved.trim())
                                }
                                cellType = ""
                            }
                        }
                        "row" -> {
                            if (inRow && currentRow.isNotEmpty()) {
                                val maxCol = currentRow.maxOf { it.first }
                                val dense = MutableList(maxCol + 1) { "" }
                                currentRow.forEach { (idx, value) ->
                                    if (idx in dense.indices) dense[idx] = value
                                }
                                if (dense.any { it.isNotBlank() }) rows.add(dense)
                            }
                            inRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun extractDocxLines(bytes: ByteArray): List<String> {
        var docXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name.replace('\\', '/') == "word/document.xml") {
                    docXml = zis.readBytes()
                    break
                }
                zis.closeEntry()
            }
        }
        val xmlBytes = docXml ?: return emptyList()
        val parser = newPullParser(decodeUtf8(xmlBytes))

        val lines = mutableListOf<String>()
        var inTableRow = false
        var inTableCell = false
        var inParagraph = false
        var inText = false
        val currentParagraph = StringBuilder()
        val currentCell = StringBuilder()
        val currentRowCells = mutableListOf<String>()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTag(parser.name)) {
                        "tr" -> {
                            inTableRow = true
                            currentRowCells.clear()
                        }
                        "tc" -> {
                            if (inTableRow) {
                                inTableCell = true
                                currentCell.setLength(0)
                            }
                        }
                        "p" -> {
                            inParagraph = true
                            currentParagraph.setLength(0)
                        }
                        "t" -> if (inParagraph) inText = true
                        "tab" -> if (inParagraph) currentParagraph.append('\t')
                        "br" -> if (inParagraph) currentParagraph.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inParagraph && inText) {
                        currentParagraph.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localTag(parser.name)) {
                        "t" -> inText = false
                        "p" -> {
                            val paraText = currentParagraph.toString().trim()
                            if (inTableCell) {
                                if (paraText.isNotEmpty()) {
                                    if (currentCell.isNotEmpty()) currentCell.append(" ")
                                    currentCell.append(paraText)
                                }
                            } else if (paraText.isNotEmpty()) {
                                paraText.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { lines.add(it) }
                            }
                            inParagraph = false
                        }
                        "tc" -> {
                            if (inTableCell) {
                                currentRowCells.add(currentCell.toString().trim())
                                inTableCell = false
                            }
                        }
                        "tr" -> {
                            if (inTableRow && currentRowCells.any { it.isNotBlank() }) {
                                lines.add(currentRowCells.joinToString("\t"))
                            }
                            inTableRow = false
                        }
                    }
                }
            }
            event = parser.next()
        }

        return lines
    }

    private fun isBatterySizeHeaderToken(text: String): Boolean {
        val clean = text.replace("*", "").replace(":", "").trim().uppercase()
        if (clean.isBlank() || clean.length > 42) return false
        if (isFooterLine(clean)) return false
        // Common battery group/size codes contain letters+digits like NS40ZL, NS60L, DIN55, 55D23L, EFB-Q85, AGM-LN3, N70Z, etc.
        val sizePattern = Regex("^(?:NS|DIN|N|Q|M|S|T|B|D|LN|H|EFB|AGM|JIS)?\\s*[0-9]{1,3}[A-Z0-9\\s/\\-()]*$", RegexOption.IGNORE_CASE)
        val prefixPattern = Regex("^(?:NS|DIN|EFB|AGM|JIS|NX|LN|MF|L\\d|GROUP|SIZE|CAT|CATEGORY|SAIZ|KATEGORI)[A-Z0-9\\s/\\-()]*$", RegexOption.IGNORE_CASE)
        return sizePattern.matches(clean) || prefixPattern.matches(clean)
    }

    private fun parseTableRows(rows: List<List<String>>, defaultGroup: String = "GENERAL"): List<ParsedStockRow> {
        if (rows.isEmpty()) return emptyList()

        val headerKeywords = listOf(
            "group", "size", "category", "saiz", "kategori", "type",
            "model", "brand", "variant", "jenama", "item", "product", "name",
            "qty", "quantity", "stock", "jumlah", "kuantiti", "unit", "bal", "closing",
            "price", "harga", "rm", "warranty", "waranti", "detail", "note", "catatan"
        )

        // Find real header row within the first 5 rows (skips spreadsheet title banners)
        var headerRowIdx = -1
        for (i in 0 until minOf(5, rows.size)) {
            val clean = rows[i].map { it.trim().lowercase() }
            val matchCount = clean.count { cell ->
                cell.isNotBlank() && headerKeywords.any { kw -> cell == kw || cell.contains(kw) }
            }
            if (matchCount >= 2) {
                headerRowIdx = i
                break
            }
        }

        val groupIdx: Int
        val brandIdx: Int
        val qtyIdx: Int
        val warrantyIdx: Int
        val priceIdx: Int
        val detailIdx: Int
        val dataRows: List<List<String>>

        if (headerRowIdx >= 0) {
            val headerClean = rows[headerRowIdx].map { it.trim().lowercase() }
            groupIdx = headerClean.indexOfFirst {
                it.contains("group") || it.contains("size") || it.contains("category") ||
                    it.contains("saiz") || it.contains("kategori") || it == "type"
            }
            brandIdx = headerClean.indexOfFirst {
                it.contains("brand") || it.contains("variant") || it.contains("model") ||
                    it.contains("jenama") || it.contains("item") || it.contains("product") || it.contains("name")
            }
            qtyIdx = headerClean.indexOfFirst {
                it.contains("qty") || it.contains("quantity") || it.contains("stock") ||
                    it.contains("jumlah") || it.contains("kuantiti") || it.contains("unit") ||
                    it.contains("bal") || it.contains("closing")
            }
            warrantyIdx = headerClean.indexOfFirst { it.contains("warr") || it.contains("waranti") }
            priceIdx = headerClean.indexOfFirst { it.contains("price") || it.contains("harga") || it == "rm" || it.contains("(rm)") }
            detailIdx = headerClean.indexOfFirst { it.contains("detail") || it.contains("note") || it.contains("catatan") }
            dataRows = rows.drop(headerRowIdx + 1)
        } else {
            val twoOrThreeColMatches = rows.count { row ->
                row.count { it.isNotBlank() } >= 2 &&
                    row.lastOrNull { it.isNotBlank() }?.let { parseFlexibleLong(it) != null || parseFlexiblePrice(it) != null } == true
            }
            if (twoOrThreeColMatches == 0) return emptyList()
            val maxCols = rows.maxOf { it.size }
            if (maxCols >= 3) {
                groupIdx = 0
                brandIdx = 1
                qtyIdx = 2
                priceIdx = if (maxCols >= 4) 3 else -1
                warrantyIdx = if (maxCols >= 5) 4 else -1
                detailIdx = if (maxCols >= 6) 5 else -1
            } else {
                groupIdx = -1
                brandIdx = 0
                qtyIdx = 1
                priceIdx = -1
                warrantyIdx = -1
                detailIdx = -1
            }
            dataRows = rows
        }

        val parsed = mutableListOf<ParsedStockRow>()
        var currentGroup = defaultGroup.ifBlank { "GENERAL" }
        dataRows.forEachIndexed { idx, row ->
            fun cell(i: Int): String = if (i in row.indices) row[i].trim() else ""

            val nonBlank = row.map { it.trim() }.filter { it.isNotEmpty() }
            if (nonBlank.isEmpty()) return@forEachIndexed

            // Detect single-cell category header row inside spreadsheet (e.g., "NS40ZL", "*DIN55*", "EFB-Q85")
            if (nonBlank.size == 1) {
                val solo = nonBlank.first()
                if (!isFooterLine(solo) && (isBatterySizeHeaderToken(solo) || solo.none(Char::isDigit))) {
                    currentGroup = cleanGroupHeader(solo)
                }
                return@forEachIndexed
            }

            val rawGroup = cell(groupIdx)
            val rawBrand = cell(brandIdx)
            val rawQty = cell(qtyIdx)

            // Handle section header rows where category col is filled and brand/qty are blank
            if (rawGroup.isNotBlank() && rawBrand.isBlank() && rawQty.isBlank()) {
                if (!isFooterLine(rawGroup)) {
                    currentGroup = cleanGroupHeader(rawGroup)
                }
                return@forEachIndexed
            }

            // Skip repeated header rows inside multi-page spreadsheets
            val joinedLower = nonBlank.joinToString(" ").lowercase()
            if (headerRowIdx >= 0 && rawBrand.lowercase() in listOf("brand", "model", "variant", "item", "product", "jenama")) {
                return@forEachIndexed
            }
            if (joinedLower.startsWith("total") || joinedLower.startsWith("jumlah")) {
                return@forEachIndexed
            }

            var group = rawGroup.ifBlank { currentGroup }.let(::cleanGroupHeader).take(50)
            if (rawGroup.isNotBlank()) currentGroup = group

            var variant = rawBrand.take(80)
            // If brand column is empty but group column holds "NS40ZL - AMARON" style text
            if (variant.isBlank() && rawGroup.contains(" - ")) {
                group = cleanGroupHeader(rawGroup.substringBefore(" - "))
                variant = rawGroup.substringAfter(" - ").trim().take(80)
            }
            if (variant.isBlank() || isFooterLine(variant) || isFooterLine(group)) return@forEachIndexed

            // Strip trailing unit words like "2 pcs", "3 units" from qty cell
            val cleanQtyStr = rawQty
                .replace(Regex("\\b(pcs|pc|units?|unit|nos?|bh)\\b", RegexOption.IGNORE_CASE), "")
                .trim()
            val qty = parseFlexibleLong(cleanQtyStr)
            if (qty == null && cleanQtyStr.isNotBlank() && cleanQtyStr != "-") return@forEachIndexed
            val finalQty = (qty ?: 0L).coerceIn(0L, 10000L)

            val warranty = cell(warrantyIdx).let { parseFlexibleLong(it) ?: 0L }.coerceIn(0L, 10000L)
            val price = cell(priceIdx).takeIf { it.isNotBlank() }?.let(::parseFlexiblePrice)
            val detail = cell(detailIdx).take(120)

            parsed.add(
                ParsedStockRow(
                    id = "imp_${idx}_${group}_${variant}".replace(Regex("[^a-zA-Z0-9_]"), "_"),
                    groupName = group.ifBlank { "GENERAL" },
                    variantName = variant,
                    quantity = finalQty,
                    warrantyQty = warranty,
                    unitPriceRm = price,
                    displayDetail = detail
                )
            )
        }
        return parsed
    }

    private fun parseWhatsAppStockNote(lines: List<String>): List<ParsedStockRow> {
        val parsed = mutableListOf<ParsedStockRow>()
        var currentGroup = "GENERAL"

        lines.forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isBlank()) return@forEachIndexed
            val lower = line.lowercase()
            if (isSeparatorLine(line) ||
                lower.startsWith("*jumlah") || lower.startsWith("jumlah") ||
                lower.startsWith("*total") || lower.startsWith("total stock") ||
                lower.startsWith("total :") || lower.startsWith("total:") ||
                lower.startsWith("*stock closing") || lower == "stock closing" ||
                lower.startsWith("*stock list") || lower.contains("stock list —") ||
                lower.contains("stock list -")
            ) {
                return@forEachIndexed
            }

            // Bold header like *NS40ZL* or *DIN55 (12V)* or *NS40ZL* (4)
            val isBoldHeader = line.startsWith("*") && (line.endsWith("*") || line.contains("* (")) && !line.contains(" - ")
            if (isBoldHeader) {
                val stripped = line.substringAfter("*").substringBefore("*").trim()
                if (stripped.isNotBlank() && !isFooterLine(stripped)) {
                    currentGroup = cleanGroupHeader(stripped)
                    return@forEachIndexed
                }
            }

            // Standalone header ending with ":" and nothing after it (e.g. "NS40ZL:" or "DIN55 :")
            if (line.endsWith(":") && !line.contains(" - ")) {
                val candidate = line.removeSuffix(":").trim()
                if (candidate.isNotBlank() && candidate.length <= 45 && !isFooterLine(candidate)) {
                    currentGroup = cleanGroupHeader(candidate)
                    return@forEachIndexed
                }
            }

            // Normalize bullet prefixes ("- ", "• ", "1. ")
            val normalizedLine = line
                .removePrefix("•").removePrefix("·")
                .let { if (it.startsWith("- ") && !it.contains(" - ")) it.removePrefix("- ") else it }
                .replace(Regex("^\\d+\\.\\s+"), "")
                .replace(Regex("^[-–—]\\s+"), "")
                .trim()

            // Split item line by last " - " / " : " / ":" followed by quantity/price/detail
            val splitMatch = Regex("^(.+?)\\s*(?:[-–—:]|-(?=\\d))\\s*(\\d.*|RM\\s*\\d.*)$", RegexOption.IGNORE_CASE)
                .find(normalizedLine)
            if (splitMatch == null) {
                // Standalone category header — now ALSO matches headers with digits like NS40ZL, DIN55, 55D23L, EFB-Q85!
                if (!normalizedLine.contains(" - ") &&
                    !normalizedLine.contains(" : ") &&
                    !isFooterLine(normalizedLine) &&
                    normalizedLine.length <= 42 &&
                    (isBatterySizeHeaderToken(normalizedLine) || normalizedLine.none { it.isDigit() })
                ) {
                    currentGroup = cleanGroupHeader(normalizedLine)
                }
                return@forEachIndexed
            }

            val rawBrand = splitMatch.groupValues[1].trim().removePrefix("*").removeSuffix("*").trim()
            val rawRest = splitMatch.groupValues[2].trim()
            if (rawBrand.isBlank() || isFooterLine(rawBrand)) return@forEachIndexed

            // Guard against misreading a header like "DIN55 (12V)" or "55D23L" as an item
            if (rawRest.endsWith(")") && rawBrand.none { it.isLetter() }) {
                return@forEachIndexed
            }

            // If line is formatted like "NS40ZL: AMARON GO - 2" or "NS40ZL | AMARON GO - 2"
            var group = currentGroup
            var brand = rawBrand
            val inlineSep = listOf(":", "|").firstOrNull { rawBrand.contains(it) }
            if (inlineSep != null) {
                val left = rawBrand.substringBefore(inlineSep).trim()
                val right = rawBrand.substringAfter(inlineSep).trim()
                if (left.isNotBlank() && right.isNotBlank()) {
                    group = cleanGroupHeader(left)
                    brand = right
                }
            }

            // Extract optional [RM 240] or RM 240
            var price: Double? = null
            var restNoPrice = rawRest
            val priceMatch = Regex("\\[?\\s*RM\\s*([0-9]+(?:[.,][0-9]+)?)\\s*]?", RegexOption.IGNORE_CASE).find(restNoPrice)
            if (priceMatch != null) {
                price = priceMatch.groupValues[1].replace(",", "").toDoubleOrNull()?.coerceIn(0.0, 100000.0)
                restNoPrice = restNoPrice.removeRange(priceMatch.range).trim()
            }

            // Extract warranty quantity if written like "+ 1L Warranty" or "(+2W)" and exclude it from sellable stock
            var warrantyQty = 0L
            val warrRegex = Regex("\\+?\\s*\\(?\\s*\\+?\\s*([0-9]+)\\s*[A-Za-z]*\\s*(?:warranty|warr|w)\\b\\s*\\)?", RegexOption.IGNORE_CASE)
            warrRegex.findAll(restNoPrice).forEach { m ->
                warrantyQty += m.groupValues[1].toLongOrNull() ?: 0L
            }
            val withoutWarranty = warrRegex.replace(restNoPrice, " ").trim()
            val mainQtyPart = withoutWarranty.substringBefore("(").trim()

            // Sum numeric tokens across expressions like "2 + 1" or "3L / 2LS" -> 5 or simple "2" -> 2
            val qtyTokens = Regex("\\d+").findAll(mainQtyPart).mapNotNull { it.value.toLongOrNull() }.toList()
            val qty = qtyTokens.sum().coerceIn(0L, 10000L)
            val detail = withoutWarranty
                .replace(Regex("\\d+"), "")
                .replace(Regex("[+/(),\\-\\s]+"), " ")
                .trim()
                .takeIf { it.length > 2 && it.lowercase() !in setOf("pcs", "pc", "unit", "units", "ls", "rs", "nos", "bh") }
                ?.take(120)
                ?: ""

            parsed.add(
                ParsedStockRow(
                    id = "note_${idx}_${group}_${brand}".replace(Regex("[^a-zA-Z0-9_]"), "_"),
                    groupName = group.take(50).ifBlank { "GENERAL" },
                    variantName = brand.take(80),
                    quantity = qty,
                    warrantyQty = warrantyQty.coerceIn(0L, 10000L),
                    unitPriceRm = price,
                    displayDetail = detail
                )
            )
        }
        return parsed
    }

    private fun expandSlashParsedRows(rows: List<ParsedStockRow>): List<ParsedStockRow> {
        val expanded = mutableListOf<ParsedStockRow>()
        val seenKeys = mutableSetOf<String>()
        rows.forEach { row ->
            val pairs = StockNameHelper.expandPairs(row.groupName, row.variantName)
            if (pairs.isEmpty()) return@forEach
            pairs.forEachIndexed { splitIdx, (g, v) ->
                val dedupeKey = "${g.lowercase()}|${v.lowercase()}"
                if (splitIdx == 0) {
                    if (seenKeys.add(dedupeKey)) {
                        expanded.add(
                            row.copy(
                                groupName = g,
                                variantName = v
                            )
                        )
                    }
                } else if (seenKeys.add(dedupeKey)) {
                    expanded.add(
                        row.copy(
                            id = "${row.id}_split_$splitIdx",
                            groupName = g,
                            variantName = v,
                            quantity = 0L,
                            warrantyQty = 0L,
                            displayDetail = ""
                        )
                    )
                }
            }
        }
        return expanded
    }

    private enum class ReportSection {
        NONE,
        JOBS,
        OVERALL_SALES,
        STOCK,
        SECOND_HAND,
        SCRAP,
        RIDERS,
        PAYMENT_SEPARATION
    }

    private fun looksLikeDailyReport(lines: List<String>): Boolean {
        var matchedSections = 0
        var matchedJobHeader = false
        var matchedOverallHeader = false
        var matchedSecondHandHeader = false
        var matchedScrapHeader = false
        var matchedRiderHeader = false
        var matchedStockClosingHeader = false

        lines.forEach { raw ->
            val clean = normalizeHeaderCheck(raw)
            when {
                isJobListHeader(clean) -> matchedJobHeader = true
                isOverallSalesHeader(clean) -> matchedOverallHeader = true
                isStockClosingHeader(clean) -> matchedStockClosingHeader = true
                isSecondHandHeader(clean) -> matchedSecondHandHeader = true
                isScrapHeader(clean) -> matchedScrapHeader = true
                isRiderSalesHeader(clean) -> matchedRiderHeader = true
            }
        }
        if (matchedJobHeader) matchedSections++
        if (matchedOverallHeader) matchedSections++
        if (matchedStockClosingHeader) matchedSections++
        if (matchedSecondHandHeader) matchedSections++
        if (matchedScrapHeader) matchedSections++
        if (matchedRiderHeader) matchedSections++

        val hasNonStockHeader = matchedJobHeader || matchedOverallHeader ||
            matchedSecondHandHeader || matchedScrapHeader || matchedRiderHeader

        // Also detect if there's a single non-stock section like Overall Sales + counters or Daily Job List
        return hasNonStockHeader && (matchedSections >= 1)
    }

    private fun normalizeHeaderCheck(raw: String): String =
        raw.replace('\t', ' ')
            .replace("*", "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()

    private fun isSeparatorLine(raw: String): Boolean {
        val compact = raw.replace('\t', ' ').trim()
        return compact.isNotEmpty() && compact.all { it == '-' || it == '_' || it == '=' || it == '─' || it == ' ' }
    }

    private fun isJobListHeader(clean: String): Boolean =
        clean.contains("daily job list") || clean == "job list" || clean.startsWith("job list ") || clean.startsWith("job list—") || clean.startsWith("job list-")

    private fun isOverallSalesHeader(clean: String): Boolean =
        clean.contains("overall sales report") || clean.contains("overall sales") || clean.contains("monthly sales report")

    private fun isStockClosingHeader(clean: String): Boolean =
        clean == "stock closing" || clean.startsWith("stock closing ") || clean.startsWith("stock closing—") || clean.startsWith("stock closing-")

    private fun isSecondHandHeader(clean: String): Boolean =
        clean.contains("second-hand battery list") ||
            clean.contains("second hand battery list") ||
            clean.contains("2nd-hand battery list") ||
            clean.contains("2nd hand battery list") ||
            clean == "second-hand battery" ||
            clean == "2nd-hand battery"

    private fun isScrapHeader(clean: String): Boolean =
        clean.contains("scrap report") || clean == "scrap list" || clean.startsWith("scrap list ")

    private fun isRiderSalesHeader(clean: String): Boolean =
        clean.contains("daily rider sales") || clean == "rider sales" || clean.startsWith("rider sales ")

    private fun isPaymentSeparationHeader(clean: String): Boolean =
        clean.contains("payment separation")

    private fun parseDailyReportLines(rawLines: List<String>): ParsedDailyReport {
        var section = ReportSection.NONE
        var branchName: String? = null
        var reportDateIso: String? = null
        var reportMonthLabel: String? = null

        var hasJobsSection = false
        var hasOverallSection = false
        var hasStockSection = false
        var hasSecondHandSection = false
        var hasScrapSection = false
        var hasRiderSection = false

        val jobLines = mutableListOf<String>()
        val overallLines = mutableListOf<String>()
        val stockLines = mutableListOf<String>()
        val secondHandLines = mutableListOf<String>()
        val scrapLines = mutableListOf<String>()
        val riderLines = mutableListOf<String>()

        rawLines.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || isSeparatorLine(trimmed)) return@forEach

            val cleanHeader = normalizeHeaderCheck(trimmed)
            val displayHeader = trimmed.replace('\t', ' ').replace("*", "").replace(Regex("\\s+"), " ").trim()

            when {
                isJobListHeader(cleanHeader) -> {
                    section = ReportSection.JOBS
                    hasJobsSection = true
                    if (branchName == null) {
                        val before = displayHeader.substringBefore("Daily Job List", missingDelimiterValue = "").trim()
                            .ifBlank { displayHeader.substringBefore("daily job list", missingDelimiterValue = "").trim() }
                        val idx = displayHeader.lowercase().indexOf("daily job list")
                        val extracted = if (idx > 0) displayHeader.substring(0, idx).trim() else before
                        if (extracted.isNotBlank()) branchName = extracted.uppercase().take(40)
                    }
                    if (reportDateIso == null) {
                        reportDateIso = extractDateFromHeader(displayHeader)
                    }
                }
                isOverallSalesHeader(cleanHeader) -> {
                    section = ReportSection.OVERALL_SALES
                    hasOverallSection = true
                    if (reportMonthLabel == null) {
                        reportMonthLabel = extractTrailingLabel(displayHeader)
                    }
                }
                isStockClosingHeader(cleanHeader) -> {
                    section = ReportSection.STOCK
                    hasStockSection = true
                }
                isSecondHandHeader(cleanHeader) -> {
                    section = ReportSection.SECOND_HAND
                    hasSecondHandSection = true
                }
                isScrapHeader(cleanHeader) -> {
                    section = ReportSection.SCRAP
                    hasScrapSection = true
                    if (reportMonthLabel == null) {
                        reportMonthLabel = extractTrailingLabel(displayHeader)
                    }
                }
                isRiderSalesHeader(cleanHeader) -> {
                    section = ReportSection.RIDERS
                    hasRiderSection = true
                    if (reportDateIso == null) {
                        reportDateIso = extractDateFromHeader(displayHeader)
                    }
                }
                isPaymentSeparationHeader(cleanHeader) -> {
                    section = ReportSection.PAYMENT_SEPARATION
                }
                else -> when (section) {
                    ReportSection.JOBS -> jobLines.add(trimmed)
                    ReportSection.OVERALL_SALES -> overallLines.add(trimmed)
                    ReportSection.STOCK -> stockLines.add(trimmed)
                    ReportSection.SECOND_HAND -> secondHandLines.add(trimmed)
                    ReportSection.SCRAP -> scrapLines.add(trimmed)
                    ReportSection.RIDERS -> riderLines.add(trimmed)
                    ReportSection.PAYMENT_SEPARATION, ReportSection.NONE -> Unit
                }
            }
        }

        val parsedJobs = if (hasJobsSection) parseJobListSection(jobLines) else emptyList()
        val parsedMonthly = if (hasOverallSection) parseOverallSalesSection(overallLines) else null
        val parsedStock = if (hasStockSection) parseStockSection(stockLines) else emptyList()
        val parsedSecondHand = if (hasSecondHandSection) parseSecondHandSection(secondHandLines) else emptyList()
        val parsedScrap = if (hasScrapSection) parseScrapSection(scrapLines) else emptyList()
        val (parsedRiders, totalBatterySalesNote) = if (hasRiderSection) {
            parseRiderSalesSection(riderLines)
        } else {
            emptyList<ParsedRiderRow>() to null
        }

        return ParsedDailyReport(
            branchName = branchName,
            reportDateIso = reportDateIso,
            reportMonthLabel = reportMonthLabel?.take(40),
            hasJobsSection = hasJobsSection,
            jobs = parsedJobs,
            monthlySummary = parsedMonthly,
            hasStockSection = hasStockSection && parsedStock.isNotEmpty(),
            stockRows = parsedStock,
            hasSecondHandSection = hasSecondHandSection,
            secondHandRows = parsedSecondHand,
            hasScrapSection = hasScrapSection,
            scrapRows = parsedScrap,
            hasRiderSection = hasRiderSection,
            riderRows = parsedRiders,
            totalBatterySalesNote = totalBatterySalesNote
        )
    }

    private fun extractTrailingLabel(header: String): String? {
        val separators = listOf("—", "–", " - ")
        for (sep in separators) {
            if (header.contains(sep)) {
                val tail = header.substringAfterLast(sep).trim()
                if (tail.isNotBlank()) return tail.uppercase()
            }
        }
        return null
    }

    private fun extractDateFromHeader(header: String): String? {
        val candidate = extractTrailingLabel(header) ?: header
        return parseFlexibleReportDateToIso(candidate)
    }

    private fun parseFlexibleReportDateToIso(raw: String): String? {
        val s = raw.trim()
        // ISO: 2026-12-20
        Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(s)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            if (mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        // DMY numeric: 20/12/2026 or 20-12-2026
        Regex("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})").find(s)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val y = m.groupValues[3].toIntOrNull() ?: return@let
            if (mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        // Text month: 20 Dec 2026 or 20 December 2026
        Regex("(\\d{1,2})\\s+([A-Za-z]{3,9})\\s+(\\d{4})").find(s)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val moStr = m.groupValues[2].lowercase().take(3)
            val y = m.groupValues[3].toIntOrNull() ?: return@let
            val mo = when (moStr) {
                "jan" -> 1
                "feb" -> 2
                "mar" -> 3
                "apr" -> 4
                "may" -> 5
                "jun" -> 6
                "jul" -> 7
                "aug" -> 8
                "sep" -> 9
                "oct" -> 10
                "nov" -> 11
                "dec" -> 12
                else -> return@let
            }
            if (d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        return null
    }

    private fun parseJobListSection(lines: List<String>): List<ParsedJobRow> {
        val out = mutableListOf<ParsedJobRow>()
        lines.forEach { raw ->
            val clean = raw.replace("*", "").trim()
            val lower = clean.lowercase()
            if (clean.isBlank() ||
                lower.startsWith("no jobs") ||
                lower.startsWith("total jobs") ||
                lower.startsWith("total:") ||
                lower.startsWith("jumlah")
            ) {
                return@forEach
            }

            val label: String
            val qty: Long
            if ('\t' in clean) {
                val cols = clean.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
                if (cols.size >= 3 && parseFlexibleLong(cols.last()) != null) {
                    val size = cols[0].take(40)
                    val brand = cols.drop(1).dropLast(1).joinToString(" ").take(80)
                    val q = (parseFlexibleLong(cols.last()) ?: 1L).coerceIn(1L, 100L)
                    out.add(ParsedJobRow(size, brand, q, detectJobType("$size $brand")))
                    return@forEach
                } else if (cols.size == 2 && parseFlexibleLong(cols[1]) != null) {
                    label = cols[0]
                    qty = (parseFlexibleLong(cols[1]) ?: 1L).coerceIn(1L, 100L)
                } else {
                    return@forEach
                }
            } else {
                val match = Regex("^(.+?)\\s*[-:]\\s*(\\d+)\\s*$").find(clean) ?: return@forEach
                label = match.groupValues[1].trim()
                qty = (match.groupValues[2].toLongOrNull() ?: 1L).coerceIn(1L, 100L)
            }

            if (label.isBlank() || isFooterLine(label)) return@forEach
            val jobType = detectJobType(label)
            val (size, brand) = splitJobLabel(label, jobType)
            out.add(ParsedJobRow(size, brand, qty, jobType))
        }
        return out
    }

    private fun detectJobType(label: String): JobType {
        val l = label.lowercase()
        return when {
            l.contains("free warranty") -> JobType.FREE_WARRANTY
            l.contains("warranty") -> JobType.WARRANTY
            l.contains("jumpstart") || l.contains("jump start") -> JobType.JUMPSTART
            l.contains("troubleshoot") -> JobType.TROUBLESHOOT
            l.contains("charging") || l.contains("charge") -> JobType.CHARGING
            l.contains("second-hand") || l.contains("second hand") || l.contains("2nd-hand") || l.contains("2nd hand") -> JobType.SECOND_HAND
            else -> JobType.BATTERY
        }
    }

    private fun splitJobLabel(label: String, jobType: JobType): Pair<String, String> {
        val normalized = label.replace(Regex("\\s+"), " ").trim()
        if (jobType != JobType.BATTERY && !normalized.any(Char::isDigit)) {
            return normalized.take(40) to ""
        }
        val firstSpace = normalized.indexOf(' ')
        return if (firstSpace > 0) {
            normalized.substring(0, firstSpace).trim().take(40) to
                normalized.substring(firstSpace + 1).trim().take(80)
        } else {
            normalized.take(40) to ""
        }
    }

    private fun parseOverallSalesSection(lines: List<String>): ParsedMonthlySummary {
        var batteriesSold = 0L
        var warrantyCount = 0L
        var freeWarrantyCount = 0L
        var jumpstartCount = 0L
        var troubleshootCount = 0L
        var chargingCount = 0L
        var secondHandCount = 0L

        lines.forEach { raw ->
            val clean = raw.replace("*", "").replace('\t', ':').trim()
            val lower = clean.lowercase()
            if (lower.startsWith("total:") || lower.startsWith("total ") || lower.startsWith("jumlah")) return@forEach
            val valueStr = clean.substringAfterLast(':', missingDelimiterValue = "").trim()
                .ifBlank { Regex("(\\d+)\\s*$").find(clean)?.groupValues?.get(1).orEmpty() }
            val value = parseFlexibleLong(valueStr)?.coerceIn(0L, 100000L) ?: return@forEach
            when {
                lower.startsWith("batteries sold") || lower.startsWith("battery sold") -> batteriesSold = value
                lower.startsWith("free warranty") -> freeWarrantyCount = value
                lower.startsWith("warranty") -> warrantyCount = value
                lower.startsWith("jumpstart") || lower.startsWith("jump start") -> jumpstartCount = value
                lower.startsWith("troubleshoot") -> troubleshootCount = value
                lower.startsWith("battery charging") || lower.startsWith("charging") -> chargingCount = value
                lower.startsWith("second-hand") || lower.startsWith("second hand") || lower.startsWith("2nd-hand") || lower.startsWith("2nd hand") -> secondHandCount = value
            }
        }
        return ParsedMonthlySummary(
            batteriesSold = batteriesSold,
            warrantyCount = warrantyCount,
            freeWarrantyCount = freeWarrantyCount,
            jumpstartCount = jumpstartCount,
            troubleshootCount = troubleshootCount,
            chargingCount = chargingCount,
            secondHandCount = secondHandCount
        )
    }

    private fun parseStockSection(lines: List<String>): List<ParsedStockRow> {
        if (lines.isEmpty()) return emptyList()
        val tabRows = lines.filter { '\t' in it }
        if (tabRows.size >= 2 && tabRows.size >= lines.size / 2) {
            val tableRows = lines.map { splitCsvLine(it, '\t') }
            val parsedTable = parseTableRows(tableRows)
            if (parsedTable.isNotEmpty()) return expandSlashParsedRows(parsedTable)
        }
        val normalizedLines = lines.map { raw ->
            if ('\t' in raw) {
                val cols = raw.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
                when {
                    cols.size == 1 -> cols[0]
                    cols.size == 2 -> "${cols[0]} - ${cols[1]}"
                    else -> cols.joinToString(" - ")
                }
            } else {
                raw
            }
        }
        return expandSlashParsedRows(parseWhatsAppStockNote(normalizedLines))
    }

    private fun parseSecondHandSection(lines: List<String>): List<ParsedSecondHandRow> {
        val out = mutableListOf<ParsedSecondHandRow>()
        val seen = mutableSetOf<String>()
        lines.forEachIndexed { idx, raw ->
            val clean = raw.replace("*", "").trim()
            val lower = clean.lowercase()
            if (clean.isBlank() || lower.startsWith("total") || lower.startsWith("jumlah") || lower.startsWith("no ")) {
                return@forEachIndexed
            }

            val sizeCode: String
            val valuePart: String
            if ('\t' in clean) {
                val cols = clean.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
                if (cols.size < 2) return@forEachIndexed
                sizeCode = cols[0].removeSuffix(":").trim().uppercase().take(40)
                valuePart = cols.drop(1).joinToString(" ").trim()
            } else {
                val m = Regex("^(.+?)\\s*[:\\-]\\s*(.*)$").find(clean) ?: return@forEachIndexed
                sizeCode = m.groupValues[1].trim().uppercase().take(40)
                valuePart = m.groupValues[2].trim()
            }
            if (sizeCode.isBlank() || isFooterLine(sizeCode) || !seen.add(sizeCode.lowercase())) return@forEachIndexed

            // Extract optional "+ (1 Floating)" or "+ (note)"
            var floatingNote = ""
            var floatingQty = 0L
            var mainPart = valuePart
            val floatMatch = Regex("\\+\\s*\\(([^)]+)\\)").find(valuePart)
            if (floatMatch != null) {
                floatingNote = floatMatch.groupValues[1].trim().take(80)
                floatingQty = Regex("(\\d+)").find(floatingNote)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                mainPart = valuePart.removeRange(floatMatch.range).trim()
            }

            val isSimpleNumber = Regex("^\\d+$").matches(mainPart.trim())
            val qty: Long
            val detailText: String
            if (isSimpleNumber) {
                qty = (mainPart.trim().toLongOrNull() ?: 0L).coerceIn(0L, 10000L)
                detailText = ""
            } else if (mainPart.isBlank() || mainPart == "-") {
                qty = 0L
                detailText = ""
            } else {
                qty = Regex("\\d+").findAll(mainPart)
                    .mapNotNull { it.value.toLongOrNull() }
                    .sum()
                    .coerceIn(0L, 10000L)
                detailText = mainPart.take(120)
            }

            out.add(
                ParsedSecondHandRow(
                    sizeCode = sizeCode,
                    quantity = qty,
                    floatingQty = floatingQty.coerceIn(0L, 10000L),
                    detailText = detailText,
                    floatingNote = floatingNote
                )
            )
        }
        return out
    }

    private fun parseScrapSection(lines: List<String>): List<ParsedScrapRow> {
        val out = mutableListOf<ParsedScrapRow>()
        val seen = mutableSetOf<String>()
        lines.forEach { raw ->
            val clean = raw.replace("*", "").trim()
            val lower = clean.lowercase()
            if (clean.isBlank() || lower.startsWith("total") || lower.startsWith("jumlah") || lower.startsWith("no ")) {
                return@forEach
            }

            val cat: String
            val qty: Long
            if ('\t' in clean) {
                val cols = clean.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
                if (cols.size < 2) return@forEach
                cat = cols[0].removeSuffix(":").trim().uppercase().take(50)
                qty = (parseFlexibleLong(cols.last()) ?: 0L).coerceIn(0L, 100000L)
            } else {
                val m = Regex("^(.+?)\\s*[:\\-]\\s*([\\d,]+)\\s*$").find(clean) ?: return@forEach
                cat = m.groupValues[1].trim().uppercase().take(50)
                qty = (parseFlexibleLong(m.groupValues[2]) ?: 0L).coerceIn(0L, 100000L)
            }
            if (cat.isBlank() || isFooterLine(cat) || !seen.add(cat.lowercase())) return@forEach
            out.add(ParsedScrapRow(categoryName = cat, quantity = qty))
        }
        return out
    }

    private fun parseRiderSalesSection(lines: List<String>): Pair<List<ParsedRiderRow>, Long?> {
        val riders = mutableListOf<ParsedRiderRow>()
        var totalBatterySalesNote: Long? = null

        var currentName: String? = null
        var dailySalesRm = 0.0
        var extraRm = 0.0
        var otherExtraRm = 0.0
        var advanceRm = 0.0
        var medicalRm = 0.0
        var leaveDays = 0L
        var dailyBatteryJobs = 0L
        var monthlyJobs = 0L
        var monthlyPeriodLabel = ""

        fun flushCurrent() {
            val name = currentName?.trim().orEmpty()
            if (name.isNotBlank()) {
                riders.add(
                    ParsedRiderRow(
                        riderName = name.uppercase().take(50),
                        dailySalesRm = dailySalesRm.coerceIn(0.0, 1_000_000.0),
                        extraRm = extraRm.coerceIn(0.0, 100_000.0),
                        otherExtraRm = otherExtraRm.coerceIn(0.0, 100_000.0),
                        advanceRm = advanceRm.coerceIn(0.0, 100_000.0),
                        medicalRm = medicalRm.coerceIn(0.0, 100_000.0),
                        leaveDays = leaveDays.coerceIn(0L, 365L),
                        dailyBatteryJobs = dailyBatteryJobs.coerceIn(0L, 1000L),
                        monthlyJobs = monthlyJobs.coerceIn(0L, 100000L),
                        monthlyPeriodLabel = monthlyPeriodLabel.take(60)
                    )
                )
            }
            currentName = null
            dailySalesRm = 0.0
            extraRm = 0.0
            otherExtraRm = 0.0
            advanceRm = 0.0
            medicalRm = 0.0
            leaveDays = 0L
            dailyBatteryJobs = 0L
            monthlyJobs = 0L
            monthlyPeriodLabel = ""
        }

        lines.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return@forEach
            val clean = trimmed.replace("*", "").replace('\t', ':').trim()
            val lower = clean.lowercase()

            if (lower.startsWith("total battery sales")) {
                flushCurrent()
                val num = Regex("(\\d+)").find(clean.substringAfter(":", missingDelimiterValue = clean))
                    ?.groupValues?.get(1)?.toLongOrNull()
                if (num != null) totalBatterySalesNote = num.coerceIn(0L, 1000000L)
                return@forEach
            }

            // Monthly jobs line: e.g. "*1 - 31 Dec 2026*: *12 MONTHLY JOBS*"
            if (lower.contains("monthly job")) {
                val period = clean.substringBefore(":", missingDelimiterValue = "").trim()
                val count = Regex("(\\d+)\\s*monthly job", RegexOption.IGNORE_CASE)
                    .find(clean)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                if (currentName != null) {
                    if (period.isNotBlank()) monthlyPeriodLabel = period
                    monthlyJobs = count
                }
                return@forEach
            }

            val isFieldLine = lower.startsWith("daily sales") ||
                lower.startsWith("extra") ||
                lower.startsWith("other extra") ||
                lower.startsWith("advance") ||
                lower.startsWith("medical") ||
                lower.startsWith("leave") ||
                lower.startsWith("daily battery job")

            if (!isFieldLine) {
                val isBoldName = trimmed.startsWith("*") && trimmed.endsWith("*") && !trimmed.contains(":")
                val isPlainName = !clean.contains(":") && !clean.contains("=") && clean.length <= 45 && clean.none(Char::isDigit)
                if (isBoldName || isPlainName) {
                    flushCurrent()
                    currentName = clean
                }
                return@forEach
            }

            if (currentName == null) return@forEach
            val valuePart = clean.substringAfter(":", missingDelimiterValue = "").trim()
            when {
                lower.startsWith("daily sales") -> {
                    dailySalesRm = parseFlexiblePrice(valuePart) ?: 0.0
                }
                lower.startsWith("other extra") -> {
                    otherExtraRm = parseFlexiblePrice(valuePart) ?: 0.0
                }
                lower.startsWith("extra") -> {
                    extraRm = parseFlexiblePrice(valuePart) ?: 0.0
                }
                lower.startsWith("advance") -> {
                    advanceRm = parseFlexiblePrice(valuePart) ?: 0.0
                }
                lower.startsWith("medical") -> {
                    medicalRm = parseFlexiblePrice(valuePart) ?: 0.0
                }
                lower.startsWith("leave") -> {
                    leaveDays = Regex("(\\d+)").find(valuePart)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                }
                lower.startsWith("daily battery job") -> {
                    dailyBatteryJobs = parseFlexibleLong(valuePart) ?: 0L
                }
            }
        }
        flushCurrent()
        return riders to totalBatterySalesNote
    }

    private fun cleanGroupHeader(raw: String): String =
        raw.trim().removePrefix("*").removeSuffix("*").trim().uppercase().take(50)

    private fun isFooterLine(text: String): Boolean {
        val l = text.trim().lowercase()
        return l.startsWith("jumlah") || l.startsWith("total") || l == "stock closing"
    }

    private fun parseFlexibleLong(raw: String): Long? {
        val clean = raw.trim().replace(",", "")
        if (clean.isEmpty()) return null
        clean.toLongOrNull()?.let { return it }
        clean.toDoubleOrNull()?.let { return it.toLong() }
        return null
    }

    private fun parseFlexiblePrice(raw: String): Double? {
        val clean = raw.trim()
            .replace(Regex("RM", RegexOption.IGNORE_CASE), "")
            .replace(",", "")
            .trim()
        return clean.toDoubleOrNull()?.takeIf { it >= 0.0 }?.coerceIn(0.0, 100000.0)
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    private fun columnRefToIndex(ref: String, fallback: Int): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return fallback
        var idx = 0
        for (ch in letters) {
            idx = idx * 26 + (ch - 'A' + 1)
        }
        return idx - 1
    }

    private fun localTag(rawName: String?): String {
        if (rawName.isNullOrEmpty()) return ""
        return rawName.substringAfter(':')
    }

    private fun newPullParser(xml: String): XmlPullParser {
        return XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }.newPullParser().apply {
            setInput(StringReader(xml))
        }
    }

    private fun decodeUtf8(bytes: ByteArray): String =
        String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")

    private fun hasOle2Magic(bytes: ByteArray): Boolean {
        if (bytes.size < ole2Header.size) return false
        return ole2Header.indices.all { bytes[it] == ole2Header[it] }
    }

    private fun isZipBytes(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun readZipEntryNames(bytes: ByteArray): Set<String> {
        val names = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val e = zis.nextEntry ?: break
                names.add(e.name.replace('\\', '/'))
                zis.closeEntry()
            }
        }
        return names
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }
}
