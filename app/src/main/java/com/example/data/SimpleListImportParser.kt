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

object SimpleListImportParser {

    private const val MAX_BYTES = 10 * 1024 * 1024

    fun readRawTextFromUri(contentResolver: ContentResolver, uri: Uri): Pair<String, String?> {
        val displayName = resolveDisplayName(contentResolver, uri) ?: "selected file"
        val lower = displayName.lowercase()
        val bytes = try {
            contentResolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_BYTES) return displayName to null
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return displayName to null
        } catch (_: Exception) {
            return displayName to null
        }

        if (bytes.isEmpty()) return displayName to ""

        val text = try {
            when {
                lower.endsWith(".xlsx") -> extractXlsxText(bytes)
                lower.endsWith(".docx") -> extractDocxText(bytes)
                isZip(bytes) -> {
                    val names = zipEntryNames(bytes)
                    when {
                        names.any { it.startsWith("xl/") } -> extractXlsxText(bytes)
                        names.any { it.startsWith("word/") } -> extractDocxText(bytes)
                        else -> bytes.toString(Charsets.UTF_8)
                    }
                }
                else -> bytes.toString(Charsets.UTF_8)
            }
        } catch (_: Exception) {
            bytes.toString(Charsets.UTF_8)
        }
        return displayName to text
    }

    fun parseSecondHandText(rawText: String): List<ParsedSecondHandRow> {
        val results = mutableListOf<ParsedSecondHandRow>()
        val cleaned = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        cleaned.lines().forEach { rawLine ->
            val line = rawLine.trim().replace(Regex("^\\d+[.)]\\s*"), "").replace(Regex("^[-•*]\\s*"), "").trim()
            if (line.isBlank()) return@forEach
            val lower = line.lowercase()
            if (
                lower.contains("2nd-hand battery list") ||
                lower.contains("second hand") ||
                lower.startsWith("total ") ||
                lower.startsWith("month:") ||
                lower.startsWith("date:") ||
                lower.contains("sizecode") ||
                line.startsWith("---") ||
                line.startsWith("===")
            ) return@forEach

            var floatingQty = 0L
            val floatingMatch = Regex("(?i)floating\\s*[:=]?\\s*(\\d+)").find(line)
            if (floatingMatch != null) {
                floatingQty = floatingMatch.groupValues[1].toLongOrNull() ?: 0L
            }

            // Strip trailing parenthetical metadata for clean size/qty extraction
            val mainPart = line.substringBefore("(").trim()
            val detailText = if ("(" in line && ")" in line) {
                line.substringAfter("(").substringBeforeLast(")")
                    .split("•", ",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.lowercase().startsWith("floating") }
                    .joinToString(" • ")
            } else ""

            val parts = splitKeyQty(mainPart) ?: return@forEach
            val (code, qty) = parts
            if (code.length < 2 || code.all { it.isDigit() }) return@forEach
            results.add(
                ParsedSecondHandRow(
                    sizeCode = code.uppercase().take(40),
                    quantity = qty.coerceIn(0L, 10000L),
                    floatingQty = floatingQty.coerceIn(0L, 10000L),
                    detailText = detailText.take(120),
                    floatingNote = if (floatingQty > 0L) "$floatingQty Floating" else ""
                )
            )
        }
        return results.distinctBy { it.sizeCode.uppercase() }
    }

    fun parseScrapText(rawText: String): List<ParsedScrapRow> {
        val results = mutableListOf<ParsedScrapRow>()
        val cleaned = rawText.removePrefix("\uFEFF").replace("\r\n", "\n").replace("\r", "\n")
        cleaned.lines().forEach { rawLine ->
            val line = rawLine.trim().replace(Regex("^\\d+[.)]\\s*"), "").replace(Regex("^[-•*]\\s*"), "").trim()
            if (line.isBlank()) return@forEach
            val lower = line.lowercase()
            if (
                lower.contains("scrap battery list") ||
                lower.contains("scrap report") ||
                lower.startsWith("total ") ||
                lower.startsWith("month:") ||
                lower.startsWith("date:") ||
                lower.contains("category") ||
                line.startsWith("---") ||
                line.startsWith("===")
            ) return@forEach

            val mainPart = line.substringBefore("(").trim()
            val parts = splitKeyQty(mainPart) ?: return@forEach
            val (cat, qty) = parts
            if (cat.isEmpty() || cat.all { it.isDigit() }) return@forEach
            results.add(
                ParsedScrapRow(
                    categoryName = cat.uppercase().take(50),
                    quantity = qty.coerceIn(0L, 100000L)
                )
            )
        }
        return results.distinctBy { it.categoryName.uppercase() }
    }

    private fun splitKeyQty(line: String): Pair<String, Long>? {
        val sepMatch = Regex("^(.+?)\\s*[:=\\t,;]+\\s*(\\d+)\\s*(?:pcs|pc|units?|unit|nos)?$", RegexOption.IGNORE_CASE).find(line)
        if (sepMatch != null) {
            return sepMatch.groupValues[1].trim() to (sepMatch.groupValues[2].toLongOrNull() ?: return null)
        }
        val dashMatch = Regex("^(.+?)\\s+-\\s*(\\d+)\\s*(?:pcs|pc|units?|unit|nos)?$", RegexOption.IGNORE_CASE).find(line)
        if (dashMatch != null) {
            return dashMatch.groupValues[1].trim() to (dashMatch.groupValues[2].toLongOrNull() ?: return null)
        }
        val spaceMatch = Regex("^(.+?)\\s+(\\d+)\\s*(?:pcs|pc|units?|unit|nos)?$", RegexOption.IGNORE_CASE).find(line)
        if (spaceMatch != null) {
            return spaceMatch.groupValues[1].trim() to (spaceMatch.groupValues[2].toLongOrNull() ?: return null)
        }
        return null
    }

    private fun resolveDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun zipEntryNames(bytes: ByteArray): Set<String> {
        val names = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                names.add(entry.name)
                zis.closeEntry()
            }
        }
        return names
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val xmlBytes = readZipEntry(bytes, "word/document.xml") ?: return ""
        val sb = StringBuilder()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xmlBytes.toString(Charsets.UTF_8)))
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.TEXT) {
                sb.append(parser.text)
            } else if (event == XmlPullParser.END_TAG && (parser.name == "w:p" || parser.name == "p")) {
                sb.append('\n')
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun extractXlsxText(bytes: ByteArray): String {
        val sharedStrings = mutableListOf<String>()
        readZipEntry(bytes, "xl/sharedStrings.xml")?.let { ssBytes ->
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(ssBytes.toString(Charsets.UTF_8)))
            val cur = StringBuilder()
            var inSi = false
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> if (parser.name == "si" || parser.name.endsWith(":si")) {
                        inSi = true; cur.setLength(0)
                    }
                    XmlPullParser.TEXT -> if (inSi) cur.append(parser.text)
                    XmlPullParser.END_TAG -> if (parser.name == "si" || parser.name.endsWith(":si")) {
                        inSi = false; sharedStrings.add(cur.toString())
                    }
                }
                event = parser.next()
            }
        }

        val sheetBytes = readZipEntry(bytes, "xl/worksheets/sheet1.xml") ?: return ""
        val sb = StringBuilder()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(sheetBytes.toString(Charsets.UTF_8)))
        var cellType = ""
        var inV = false
        val valBuf = StringBuilder()
        var rowCells = mutableListOf<String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when {
                    parser.name == "row" || parser.name.endsWith(":row") -> rowCells = mutableListOf()
                    parser.name == "c" || parser.name.endsWith(":c") -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                    }
                    parser.name == "v" || parser.name == "t" || parser.name.endsWith(":v") || parser.name.endsWith(":t") -> {
                        inV = true; valBuf.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> if (inV) valBuf.append(parser.text)
                XmlPullParser.END_TAG -> when {
                    parser.name == "v" || parser.name == "t" || parser.name.endsWith(":v") || parser.name.endsWith(":t") -> {
                        inV = false
                        val raw = valBuf.toString().trim()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                        } else raw
                        if (resolved.isNotEmpty()) rowCells.add(resolved)
                    }
                    parser.name == "row" || parser.name.endsWith(":row") -> {
                        if (rowCells.isNotEmpty()) sb.appendLine(rowCells.joinToString("\t"))
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString()
    }

    private fun readZipEntry(bytes: ByteArray, entryName: String): ByteArray? {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (entry.name.equals(entryName, ignoreCase = true)) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(4096)
                    while (true) {
                        val read = zis.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                    }
                    return out.toByteArray()
                }
                zis.closeEntry()
            }
        }
        return null
    }
}
