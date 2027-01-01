package com.example.data

import java.util.Locale
import java.util.UUID

data class ParsedPastJobRow(
    val id: String = UUID.randomUUID().toString(),
    val jobType: JobType = JobType.BATTERY,
    val batterySize: String = "",
    val brandModel: String = "",
    val quantity: Long = 1L,
    val customerPlate: String = "",
    val paymentMethod: String = "",
    val amountRm: Double = 0.0,
    val extraRm: Double = 0.0,
    val otherExtraRm: Double = 0.0,
    val scrapCategory: String = "",
    val scrapQty: Long = 0L,
    val riderName: String = "",
    val customerPhone: String = "",
    val note: String = ""
)

data class PastJobReportParseResult(
    val detectedDate: String? = null,
    val rows: List<ParsedPastJobRow> = emptyList()
)

object PastJobReportParser {

    private val sectionStopPatterns = listOf(
        "overall sales report",
        "stock closing",
        "second-hand battery list",
        "2nd-hand battery list",
        "scrap report",
        "daily rider sales",
        "payment separation"
    )

    private val skipLineContains = listOf(
        "daily job list",
        "no jobs recorded",
        "warranty today:",
        "free warranty today:",
        "total jobs:"
    )

    private val monthMap = mapOf(
        "jan" to 1, "january" to 1, "januari" to 1,
        "feb" to 2, "february" to 2, "februari" to 2,
        "mar" to 3, "march" to 3, "mac" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5, "mei" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7, "julai" to 7,
        "aug" to 8, "august" to 8, "ogos" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "okt" to 10, "october" to 10, "oktober" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "dis" to 12, "december" to 12, "disember" to 12
    )

    private val isoDateRegex = Regex("""\b(20\d{2})-(\d{1,2})-(\d{1,2})\b""")
    private val slashDateRegex = Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](20\d{2})\b""")
    private val textDateRegex = Regex("""\b(\d{1,2})\s+([A-Za-z]+)\s+(20\d{2})\b""")

    private val numberedPrefixRegex = Regex("""^([1-9])\s*[.):\-]\s*(.+)$""")
    private val amountNumberRegex = Regex("""(?:rm\s*)?([0-9]+(?:[.,][0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val rmAmountRegex = Regex("""(?i)\brm\s*([0-9]+(?:[.,][0-9]{1,2})?)\b""")
    private val phoneRegex = Regex("""(?<!\d)(?:\+?60|0)[\d\s\-]{8,14}\d(?!\d)""")
    private val plateLikeRegex = Regex("""^[A-Z]{1,3}\s*\d{1,4}\s*[A-Z]{0,2}$""", RegexOption.IGNORE_CASE)
    private val batterySizeTokenRegex = Regex(
        """^(NS\d{2,3}[A-Z]*|DIN\d{2,3}[A-Z]*|D\d{2}[A-Z]*|N\d{2,3}[A-Z]*|M\d{2}[A-Z]*|Q\d{2}[A-Z]*|LN\d|EFB|AGM|T\d{3}|\d{2}[A-Z]\d{2}[A-Z]*|\d{3}R)$""",
        RegexOption.IGNORE_CASE
    )
    private val knownBrands = setOf(
        "AMARON", "CENTURY", "CAMEL", "VARTA", "BOSCH", "GP", "YOKOHAMA", "MOTOLITE",
        "BANNER", "DELKOR", "FB", "KOYOKO", "YUASA", "KOBA", "VOLTA", "EXIDE",
        "SOLITE", "ROCKET", "INCOE", "GS", "BOSH", "HITACHI", "PANASONIC", "FURUKAWA",
        "HANKOOK", "ATLAS", "OPTIMA", "MUTLU", "TUFLONG", "TOPLA", "MARATHONER"
    )

    private val qtyEndDashRegex = Regex("""^(.+?)\s*[-–—:]\s*(\d{1,4})\s*(?:units?|pcs?|x)?\s*$""", RegexOption.IGNORE_CASE)
    private val qtyEndXRegex = Regex("""^(.+?)\s+[xX×]\s*(\d{1,4})\s*$""")
    private val qtyEndParenRegex = Regex("""^(.+?)\s*\(\s*(\d{1,4})\s*(?:units?|pcs?|x)?\s*\)\s*$""", RegexOption.IGNORE_CASE)

    /**
     * Parses pasted WhatsApp job reports:
     *
     * Standard 6-line Battery Sale:
     *   KCT4000
     *   BANKIN 345   (also CASH / QR / TERMINAL / PAYLATER / ATOME)
     *   NO SCRAP     (or SCRAP / TRADE IN / NS60L etc.)
     *   D23L CAMEL PLUS
     *   LI
     *   +60 11-6223 3622
     *
     * Multi-line Warranty / Troubleshoot / Service (4 to 10+ lines containing warranty/troubleshoot/service keywords).
     * Also supports multiple reports in a single paste separated by blank lines, "---", or phone-terminated blocks.
     */
    fun parse(
        rawText: String,
        knownRiderNames: List<String> = emptyList()
    ): PastJobReportParseResult {
        if (rawText.isBlank()) return PastJobReportParseResult()

        val allLines = rawText.replace("\r\n", "\n").replace("\r", "\n").lines()
        var detectedDate: String? = null

        val contentLines = mutableListOf<String>()
        for (raw in allLines) {
            val cleaned = raw.trim().replace("*", "").trim()
            if (detectedDate == null && cleaned.isNotEmpty()) {
                detectedDate = extractIsoDate(cleaned)
            }
            val lower = cleaned.lowercase(Locale.ROOT)
            if (sectionStopPatterns.any { lower.contains(it) }) {
                if (contentLines.any { it.isNotBlank() }) break
                continue
            }
            if (skipLineContains.any { lower.contains(it) }) continue
            if (lower.startsWith("tel:") && contentLines.isEmpty()) continue
            contentLines.add(raw)
        }

        val riderLookup = knownRiderNames
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet()

        val blocks = splitIntoBlocks(contentLines)
        val rows = mutableListOf<ParsedPastJobRow>()

        for (block in blocks) {
            if (block.isEmpty()) continue
            val structuredRow = tryParseJobBlock(block, riderLookup)
            if (structuredRow != null) {
                rows.add(structuredRow)
            } else {
                for (line in block) {
                    val cleaned = line.trim().replace("*", "").trim()
                    if (cleaned.isEmpty()) continue
                    if (cleaned.lowercase(Locale.ROOT).startsWith("rider:") ||
                        cleaned.lowercase(Locale.ROOT).startsWith("note:")
                    ) continue
                    parseSimpleJobLine(cleaned)?.let { rows.add(it) }
                }
            }
        }

        return PastJobReportParseResult(
            detectedDate = detectedDate,
            rows = rows
        )
    }

    private fun splitIntoBlocks(lines: List<String>): List<List<String>> {
        val blocks = mutableListOf<List<String>>()
        val current = mutableListOf<String>()

        for (raw in lines) {
            val cleaned = raw.trim().replace("*", "").trim()
            if (cleaned.isEmpty() || cleaned.startsWith("---") || cleaned.startsWith("===")) {
                if (current.isNotEmpty()) {
                    blocks.add(current.toList())
                    current.clear()
                }
                continue
            }

            // Start a new block if numbering resets to "1."
            val numMatch = numberedPrefixRegex.matchEntire(cleaned)
            if (numMatch != null && numMatch.groupValues[1] == "1" && current.size >= 3) {
                blocks.add(current.toList())
                current.clear()
            }

            current.add(cleaned)

            // Auto-split back-to-back pasted reports right after a customer phone line (once block has >= 4 lines)
            if (current.size >= 4 && isLikelyPhone(cleaned)) {
                blocks.add(current.toList())
                current.clear()
            }
        }
        if (current.isNotEmpty()) {
            blocks.add(current.toList())
        }
        return blocks
    }

    private fun tryParseJobBlock(
        block: List<String>,
        knownRiders: Set<String>
    ): ParsedPastJobRow? {
        if (block.isEmpty()) return null
        if (block.size == 1 && extractIsoDate(block.first()) != null) return null

        val lines = block.mapNotNull { raw ->
            val cleaned = raw.trim().replace("*", "").trim()
            val stripped = numberedPrefixRegex.matchEntire(cleaned)?.groupValues?.get(2)?.trim()
                ?: cleaned.replace(Regex("""^[-•·▪]\s*"""), "").trim()
            if (stripped.isEmpty()) null else stripped
        }
        if (lines.size < 3) return null

        // Determine if this block looks like a pasted multi-line job report
        val hasPhone = lines.any { isLikelyPhone(it) }
        val hasPayment = lines.any { parsePaymentLine(it) != null }
        val hasScrap = lines.any { isScrapLine(it) }
        val hasPlate = lines.any { isPlateLine(it) }
        val hasService = lines.any { detectJobType(it) != null }
        val hasProduct = lines.any { looksLikeProductLine(it) }

        val score = listOf(hasPhone, hasPayment, hasScrap, hasPlate, hasService, hasProduct).count { it }
        if (score < 2 && !(lines.size in 5..7 && hasPlate)) {
            return null
        }

        // Remove leading date-only line if present
        val working = if (lines.size >= 4 && extractIsoDate(lines.first()) != null) {
            lines.drop(1).toMutableList()
        } else {
            lines.toMutableList()
        }

        var customerPlate = ""
        var paymentMethod = ""
        var amountRm = 0.0
        var extraRm = 0.0
        var otherExtraRm = 0.0
        var scrapCategory = ""
        var scrapQty = 0L
        var jobType: JobType? = null
        var batterySize = ""
        var brandModel = ""
        var riderName = ""
        var customerPhone = ""
        val extraNotes = mutableListOf<String>()
        val usedIndices = mutableSetOf<Int>()

        // Fast-path exact 6-line standard Battery Sale format when line 1 looks like plate & line 2 is payment & line 3 is scrap
        if (working.size == 6 && isPlateLine(working[0]) && parsePaymentLine(working[1]) != null && isScrapLine(working[2])) {
            val pay = parsePaymentLine(working[1])!!
            val scrap = parseScrapLine(working[2])
            val (size, brand) = splitSizeAndBrand(working[3])
            val phone = if (isLikelyPhone(working[5])) working[5].trim() else ""
            val detectedType = detectJobType(working[3]) ?: JobType.BATTERY
            return ParsedPastJobRow(
                jobType = detectedType,
                batterySize = size,
                brandModel = brand,
                quantity = 1L,
                customerPlate = working[0].trim().uppercase(Locale.ROOT).take(30),
                paymentMethod = pay.first,
                amountRm = pay.second,
                scrapCategory = scrap.first,
                scrapQty = scrap.second,
                riderName = working[4].trim().uppercase(Locale.ROOT).take(40),
                customerPhone = phone.take(30)
            )
        }

        // Smart flexible field-by-field detection for 4–12+ line Battery, Warranty, Troubleshoot, or Service reports

        // 0. Check explicit labeled lines first (e.g. "Plate: ...", "Rider: ...")
        working.forEachIndexed { idx, line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx in 1..20) {
                val key = line.substring(0, colonIdx).trim().lowercase(Locale.ROOT)
                val value = line.substring(colonIdx + 1).trim()
                if (value.isNotEmpty()) {
                    when {
                        key.contains("plate") || key.contains("plat") -> {
                            customerPlate = value.uppercase(Locale.ROOT).take(30)
                            usedIndices.add(idx)
                        }
                        key.contains("rider") -> {
                            riderName = value.uppercase(Locale.ROOT).take(40)
                            usedIndices.add(idx)
                        }
                        key.contains("customer") || key.contains("phone") || key == "tel" || key == "hp" -> {
                            customerPhone = value.take(30)
                            usedIndices.add(idx)
                        }
                        key.contains("scrap") || key.contains("trade") -> {
                            val parsedScrap = parseScrapLine(value)
                            scrapCategory = parsedScrap.first
                            scrapQty = parsedScrap.second
                            usedIndices.add(idx)
                        }
                        key.contains("other extra") || key.contains("extra lain") || key.contains("o.extra") || key.contains("o extra") -> {
                            extractAmountRm(value)?.let {
                                otherExtraRm += it
                                usedIndices.add(idx)
                            }
                        }
                        key.contains("extra") || key == "ext" -> {
                            extractAmountRm(value)?.let {
                                extraRm += it
                                usedIndices.add(idx)
                            }
                        }
                        key.contains("bank") || key.contains("cash") || key.contains("qr") || key.contains("pay") || key.contains("total") || key.contains("harga") || key.contains("rm") -> {
                            val pay = parsePaymentLine(line) ?: parsePaymentLine(value)
                            if (pay != null) {
                                paymentMethod = pay.first
                                amountRm = pay.second
                                usedIndices.add(idx)
                            } else {
                                extractAmountRm(value)?.let {
                                    amountRm = it
                                    usedIndices.add(idx)
                                }
                            }
                        }
                        key.contains("service") || key.contains("servis") -> {
                            detectJobType(value)?.let { jobType = it }
                            extraNotes.add(value)
                            usedIndices.add(idx)
                        }
                        key.contains("bateri") || key.contains("battery") || key.contains("product") || key.contains("produk") || key.contains("size") -> {
                            val (s, b) = splitSizeAndBrand(value)
                            batterySize = s
                            brandModel = b
                            usedIndices.add(idx)
                        }
                    }
                }
            }
        }

        // 1. Customer phone
        if (customerPhone.isEmpty()) {
            val idx = working.indices.lastOrNull { it !in usedIndices && isLikelyPhone(working[it]) } ?: -1
            if (idx >= 0) {
                customerPhone = working[idx].trim().take(30)
                usedIndices.add(idx)
            }
        }

        // 1b. Extra & Other Extra lines (check OTHER EXTRA before EXTRA)
        for (idx in working.indices) {
            if (idx in usedIndices) continue
            val extraParsed = parseExtraLine(working[idx])
            if (extraParsed != null) {
                if (extraParsed.first) {
                    otherExtraRm += extraParsed.second
                } else {
                    extraRm += extraParsed.second
                }
                usedIndices.add(idx)
            }
        }

        // 2. Payment + Amount line (e.g. BANKIN 345, CASH 280, QR 310, TERMINAL 380, PAYLATER 350, ATOME 400)
        if (paymentMethod.isEmpty()) {
            val idx = working.indices.firstOrNull { it !in usedIndices && parsePaymentLine(working[it]) != null } ?: -1
            if (idx >= 0) {
                val pay = parsePaymentLine(working[idx])!!
                paymentMethod = pay.first
                amountRm = pay.second
                usedIndices.add(idx)
                // Also detect if line accidentally mentions service alongside payment (e.g. "BANKIN 50 JUMPSTART")
                detectJobType(working[idx])?.let { detected ->
                    if (jobType == null) jobType = detected
                }
            }
        }

        // 3. Scrap / Trade-In line
        if (scrapCategory.isEmpty()) {
            val idx = working.indices.firstOrNull { it !in usedIndices && isScrapLine(working[it]) } ?: -1
            if (idx >= 0) {
                val scrap = parseScrapLine(working[idx])
                scrapCategory = scrap.first
                scrapQty = scrap.second
                usedIndices.add(idx)
            }
        }

        // 4. Service / Warranty / Troubleshoot keyword detection (scans remaining lines)
        for (idx in working.indices) {
            if (idx in usedIndices) continue
            val line = working[idx]
            val detected = detectJobType(line)
            if (detected != null) {
                if (jobType == null || (jobType == JobType.BATTERY && detected != JobType.BATTERY)) {
                    jobType = detected
                }
                // Check if this same line also includes a battery product (e.g. "WARRANTY NS60L AMARON")
                val strippedService = stripServiceWords(line)
                if (looksLikeProductLine(strippedService) && batterySize.isEmpty() && brandModel.isEmpty()) {
                    val (s, b) = splitSizeAndBrand(strippedService)
                    batterySize = s
                    brandModel = b
                    usedIndices.add(idx)
                } else if (strippedService.isEmpty() || strippedService.length <= 4) {
                    usedIndices.add(idx)
                } else {
                    extraNotes.add(line)
                    usedIndices.add(idx)
                }
            }
        }

        // 5. License plate (prefer first unused line that matches plate pattern)
        if (customerPlate.isEmpty()) {
            val idx = working.indices.firstOrNull { it !in usedIndices && isPlateLine(working[it]) } ?: -1
            if (idx >= 0) {
                customerPlate = working[idx].trim().uppercase(Locale.ROOT).take(30)
                usedIndices.add(idx)
            }
        }

        // 6. Battery product (size + brand, e.g. "D23L CAMEL PLUS", "NS60L AMARON")
        if (batterySize.isEmpty() && brandModel.isEmpty()) {
            val idx = working.indices.firstOrNull { it !in usedIndices && looksLikeProductLine(working[it]) } ?: -1
            if (idx >= 0) {
                val (s, b) = splitSizeAndBrand(working[idx])
                batterySize = s
                brandModel = b
                usedIndices.add(idx)
            }
        }

        // 7. Rider name (prefer matching known rider name, else short remaining line right before phone or last short name line)
        if (riderName.isEmpty()) {
            val knownIdx = working.indices.firstOrNull {
                it !in usedIndices && working[it].trim().uppercase(Locale.ROOT) in knownRiders
            } ?: -1
            if (knownIdx >= 0) {
                riderName = working[knownIdx].trim().uppercase(Locale.ROOT).take(40)
                usedIndices.add(knownIdx)
            } else {
                val candidateIdx = working.indices.lastOrNull { idx ->
                    idx !in usedIndices && isLikelyRiderName(working[idx])
                } ?: -1
                if (candidateIdx >= 0) {
                    riderName = working[candidateIdx].trim().uppercase(Locale.ROOT).take(40)
                    usedIndices.add(candidateIdx)
                }
            }
        }

        // 8. Capture any remaining lines into notes so nothing from multi-line troubleshoot/warranty reports is lost
        working.indices.forEach { idx ->
            if (idx !in usedIndices) {
                extraNotes.add(working[idx])
            }
        }

        // Fallback standalone amount if still 0 and a note line contains "RM xxx"
        if (amountRm == 0.0) {
            val rmIdx = extraNotes.indexOfFirst { rmAmountRegex.containsMatchIn(it) }
            if (rmIdx >= 0) {
                extractAmountRm(extraNotes[rmIdx])?.let { amountRm = it }
            }
        }

        val finalJobType = jobType ?: JobType.BATTERY
        return ParsedPastJobRow(
            jobType = finalJobType,
            batterySize = batterySize,
            brandModel = brandModel,
            quantity = 1L,
            customerPlate = customerPlate,
            paymentMethod = paymentMethod,
            amountRm = amountRm,
            extraRm = extraRm.coerceIn(0.0, 100000.0),
            otherExtraRm = otherExtraRm.coerceIn(0.0, 100000.0),
            scrapCategory = scrapCategory,
            scrapQty = scrapQty,
            riderName = riderName,
            customerPhone = customerPhone,
            note = extraNotes.joinToString(" • ").take(300)
        )
    }

    /**
     * Parses Extra and Other Extra lines:
     * Returns Pair(isOtherExtra, amountRm) or null if not an extra line.
     */
    fun parseExtraLine(raw: String): Pair<Boolean, Double>? {
        val cleaned = raw.trim().replace("*", "").trim()
        if (cleaned.isEmpty() || isLikelyPhone(cleaned)) return null
        val lower = cleaned.lowercase(Locale.ROOT)
        val isOtherExtra = lower.contains("other extra") ||
            lower.contains("extra lain") ||
            lower.contains("o.extra") ||
            lower.contains("o extra") ||
            Regex("""\bo\.?\s*ext\b""").containsMatchIn(lower)
        val isExtra = !isOtherExtra && (
            lower.contains("extra") ||
                lower.contains("duit lebih") ||
                Regex("""\bext\b""").containsMatchIn(lower)
            )
        if (!isOtherExtra && !isExtra) return null
        val amount = extractAmountRm(cleaned) ?: return null
        return isOtherExtra to amount
    }

    /**
     * Parses payment lines like:
     * - "BANKIN 345", "BANK IN RM 345", "TRANSFER 280", "ONLINE 300" -> BANK
     * - "CASH 345", "TUNAI RM 200" -> CASH
     * - "QR 345", "QRPAY 280", "DUITNOW 310" -> QR
     * - "TERMINAL 380", "CC 380", "CARD 380", "KAD 380" -> TERMINAL_CC
     * - "PAYLATER 350", "SPAYLATER 350", "PAY LATER 350" -> PAYLATER
     * - "ATOME 400" -> ATOME
     */
    fun parsePaymentLine(raw: String): Pair<String, Double>? {
        val cleaned = raw.trim().replace("*", "").trim()
        if (cleaned.isEmpty() || isLikelyPhone(cleaned)) return null
        val lower = cleaned.lowercase(Locale.ROOT)
        // Avoid matching product lines that happen to contain digits like "D23L CAMEL PLUS"
        if (looksLikeProductLine(cleaned)) return null

        val method = when {
            lower.contains("bankin") || lower.contains("bank in") || lower.contains("bank transfer") ||
                lower.startsWith("bank ") || lower == "bank" || lower.contains("transfer") ||
                lower.contains("online") || lower.contains("ibft") || lower.contains("cimb") ||
                lower.contains("maybank") || lower.contains("m2u") -> PaymentMethod.BANK
            lower.contains("cash") || lower.contains("tunai") || lower.contains("cod") -> PaymentMethod.CASH
            lower.contains("qrpay") || lower.contains("qr pay") || lower.contains("duitnow") ||
                Regex("""\bqr\b""").containsMatchIn(lower) -> PaymentMethod.QR
            lower.contains("terminal") || lower.contains("credit card") || lower.contains("debit") ||
                Regex("""\b(cc|card|kad)\b""").containsMatchIn(lower) -> PaymentMethod.TERMINAL_CC
            lower.contains("paylater") || lower.contains("pay later") || lower.contains("spaylater") -> PaymentMethod.PAYLATER
            lower.contains("atome") -> PaymentMethod.ATOME
            else -> return null
        }

        val amount = extractAmountRm(cleaned) ?: 0.0
        return method.name to amount
    }

    private fun extractAmountRm(text: String): Double? {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || isLikelyPhone(cleaned)) return null
        rmAmountRegex.find(cleaned)?.let { m ->
            return m.groupValues[1].replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 100000.0)
        }
        // Pull the first standalone number after removing words like "bankin", "cash", etc.
        val matches = amountNumberRegex.findAll(cleaned).toList()
        if (matches.isEmpty()) return null
        val best = matches.lastOrNull()?.groupValues?.get(1) ?: return null
        val parsed = best.replace(",", ".").toDoubleOrNull() ?: return null
        return parsed.takeIf { it in 0.0..100000.0 }
    }

    private fun isScrapLine(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return false
        return lower.contains("scrap") ||
            lower.contains("trade in") ||
            lower.contains("trade-in") ||
            lower.contains("tradein") ||
            lower in setOf("no scrap", "tiada scrap", "tak ada scrap", "xde scrap", "no trade in", "no trade-in")
    }

    private fun parseScrapLine(raw: String): Pair<String, Long> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "" to 0L
        val lower = trimmed.lowercase(Locale.ROOT)
        val isNone = lower.contains("no scrap") ||
            lower.contains("no trade") ||
            lower.contains("tiada") ||
            lower.contains("tak ada") ||
            lower.contains("takda") ||
            lower.contains("xde") ||
            lower in setOf("-", "none", "no", "nil", "n/a", "na", "0")
        if (isNone) return "" to 0L

        val cleaned = trimmed
            .replace(Regex("""\b(scrap|trade[\s\-]?in|tradein)\b""", RegexOption.IGNORE_CASE), "")
            .trim(' ', '-', ':', '/', ',')
        val label = if (cleaned.isNotBlank()) cleaned.uppercase(Locale.ROOT) else "TRADE IN"
        return label.take(40) to 1L
    }

    private fun isPlateLine(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isLikelyPhone(trimmed)) return false
        val upper = trimmed.uppercase(Locale.ROOT)
        // Reject known battery size codes that resemble plates (e.g. "NS60L", "D23L", "N70")
        if (batterySizeTokenRegex.matches(upper)) return false
        return plateLikeRegex.matches(upper)
    }

    private fun isLikelyPhone(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return phoneRegex.containsMatchIn(trimmed)
    }

    private fun looksLikeProductLine(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isLikelyPhone(trimmed) || isScrapLine(trimmed)) return false
        if (trimmed.length < 3) return false
        val tokens = trimmed.uppercase(Locale.ROOT)
            .split(Regex("""[\s/]+"""))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return false
        val hasSizeCode = tokens.any { batterySizeTokenRegex.matches(it) }
        val hasBrand = tokens.any { it in knownBrands }
        return hasSizeCode || hasBrand
    }

    private fun isLikelyRiderName(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isLikelyPhone(trimmed) || isScrapLine(trimmed)) return false
        if (looksLikeProductLine(trimmed)) return false
        if (parsePaymentLine(trimmed) != null || parseExtraLine(trimmed) != null) return false
        if (trimmed.any { it.isDigit() }) return false
        val words = trimmed.split(Regex("""\s+""")).filter { it.isNotBlank() }
        return words.size in 1..3 && trimmed.length in 1..25
    }

    private fun stripServiceWords(raw: String): String {
        return raw
            .replace(
                Regex(
                    """\b(free\s*warranty|free\s*waranti|warranty|waranti|troubleshoot|trobleshoot|trouble\s*shoot|jumpstart|jump\s*start|jumper|battery\s*charging|charging|charge|cas\s*bateri|2nd[\s\-]?hand|second[\s\-]?hand|claim)\b""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ':', '/', ',')
    }

    fun splitSizeAndBrand(raw: String): Pair<String, String> {
        val cleaned = raw
            .replace(Regex("""\b(2nd[\s\-]?hand|second[\s\-]?hand)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isEmpty()) return "" to ""
        val tokens = cleaned.split(" ").filter { it.isNotBlank() }
        if (tokens.size == 1) return tokens[0].uppercase(Locale.ROOT).take(40) to ""

        val sizeIdx = tokens.indexOfFirst { batterySizeTokenRegex.matches(it) }
        return if (sizeIdx >= 0) {
            val size = tokens[sizeIdx].uppercase(Locale.ROOT).take(40)
            val brand = tokens.filterIndexed { i, _ -> i != sizeIdx }
                .joinToString(" ")
                .uppercase(Locale.ROOT)
                .take(60)
            size to brand
        } else {
            tokens[0].uppercase(Locale.ROOT).take(40) to
                tokens.drop(1).joinToString(" ").uppercase(Locale.ROOT).take(60)
        }
    }

    private fun extractIsoDate(line: String): String? {
        isoDateRegex.find(line)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            if (mo in 1..12 && d in 1..31) {
                return String.format(Locale.US, "%04d-%02d-%02d", y, mo, d)
            }
        }
        slashDateRegex.find(line)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val y = m.groupValues[3].toIntOrNull() ?: return@let
            if (mo in 1..12 && d in 1..31) {
                return String.format(Locale.US, "%04d-%02d-%02d", y, mo, d)
            }
        }
        textDateRegex.find(line)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val moStr = m.groupValues[2].lowercase(Locale.ROOT)
            val y = m.groupValues[3].toIntOrNull() ?: return@let
            val mo = monthMap[moStr] ?: return@let
            if (d in 1..31) {
                return String.format(Locale.US, "%04d-%02d-%02d", y, mo, d)
            }
        }
        return null
    }

    private fun parseSimpleJobLine(line: String): ParsedPastJobRow? {
        var text = line
            .replace(Regex("""^\d+[.)]\s*"""), "")
            .replace(Regex("""^[-•·▪]\s*"""), "")
            .trim()
        if (text.isEmpty()) return null

        var jobType = JobType.BATTERY
        val tagRegex = Regex("""\[([^\]]+)]""")
        tagRegex.findAll(text).forEach { match ->
            detectJobType(match.groupValues[1])?.let { detected ->
                jobType = detected
            }
        }
        text = tagRegex.replace(text, "").trim()

        var qty = 1L
        val dashMatch = qtyEndDashRegex.matchEntire(text)
        val xMatch = if (dashMatch == null) qtyEndXRegex.matchEntire(text) else null
        val parenMatch = if (dashMatch == null && xMatch == null) qtyEndParenRegex.matchEntire(text) else null

        when {
            dashMatch != null -> {
                text = dashMatch.groupValues[1].trim()
                qty = dashMatch.groupValues[2].toLongOrNull()?.coerceIn(1L, 999L) ?: 1L
            }
            xMatch != null -> {
                text = xMatch.groupValues[1].trim()
                qty = xMatch.groupValues[2].toLongOrNull()?.coerceIn(1L, 999L) ?: 1L
            }
            parenMatch != null -> {
                text = parenMatch.groupValues[1].trim()
                qty = parenMatch.groupValues[2].toLongOrNull()?.coerceIn(1L, 999L) ?: 1L
            }
        }

        text = text.trimEnd('-', '–', '—', ':', ' ').trim()
        if (text.isEmpty()) {
            if (jobType == JobType.BATTERY) return null
            return ParsedPastJobRow(jobType = jobType, quantity = qty)
        }

        if (jobType == JobType.BATTERY) {
            detectJobType(text)?.let { detected ->
                jobType = detected
            }
        }

        val lowerText = text.lowercase(Locale.ROOT)
        val isPureServiceLabel = jobType != JobType.BATTERY && jobType != JobType.SECOND_HAND && (
            lowerText == jobType.label.lowercase(Locale.ROOT) ||
                lowerText == jobType.shortLabel.lowercase(Locale.ROOT) ||
                lowerText in setOf("warranty", "free warranty", "jumpstart", "jump start", "troubleshoot", "trobleshoot", "charging", "battery charging", "charge")
            )
        if (isPureServiceLabel) {
            return ParsedPastJobRow(jobType = jobType, quantity = qty)
        }

        val (size, brand) = splitSizeAndBrand(text)
        return ParsedPastJobRow(
            jobType = jobType,
            batterySize = size,
            brandModel = brand,
            quantity = qty
        )
    }

    private fun detectJobType(text: String): JobType? {
        val lower = text.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return null
        return when {
            lower.contains("free warranty") || lower.contains("free waranti") || lower == "free w." || lower == "free w" -> JobType.FREE_WARRANTY
            lower.contains("warranty") || lower.contains("waranti") || lower.contains("claim") -> JobType.WARRANTY
            lower.contains("2nd-hand") || lower.contains("2nd hand") || lower.contains("second-hand") || lower.contains("second hand") -> JobType.SECOND_HAND
            lower.contains("jumpstart") || lower.contains("jump start") || lower.contains("jumper") -> JobType.JUMPSTART
            lower.contains("troubleshoot") || lower.contains("trobleshoot") || lower.contains("trouble shoot") || lower.contains("checking") || lower == "check" -> JobType.TROUBLESHOOT
            lower.contains("charging") || lower.contains("charge") || lower.contains("cas bateri") -> JobType.CHARGING
            else -> null
        }
    }
}
