package com.example.data

/**
 * Parses warranty claims from exported share notes (grouped by status with numbered items)
 * OR simple line/CSV/TSV formats (Excel / Word / Note).
 */
data class ParsedWarrantyRow(
    val batterySize: String,
    val brandModel: String,
    val status: WarrantyClaimStatus = WarrantyClaimStatus.PENDING,
    val claimType: WarrantyClaimType = WarrantyClaimType.SUPPLIER_CLAIM,
    val date: String = "",
    val customerPlate: String = "",
    val customerPhone: String = "",
    val supplier: String = "",
    val serialNo: String = "",
    val note: String = ""
)

object WarrantyImportParser {

    private val sectionHeaderRegex = Regex("""^\*?(DELAY|IN\s*PROGRESS|APPROVED|PROGRESS\s*SUPPLIER|WAITING\s*CUSTOMER\s*PICKUP|REJECTED|COMPLETED|REPLACED)(?:\s*\(\d+\))?\*?\s*:?\s*$""", RegexOption.IGNORE_CASE)
    private val numberedItemRegex = Regex("""^\d+[\.)]\s+(.+)$""")
    private val claimTypeParenRegex = Regex("""\((New Battery|Repair|Supplier Claim)\)""", RegexOption.IGNORE_CASE)
    private val sizeTokens = Regex("""\b(NS\d+[A-Z]*|DIN\d+[A-Z]*|N\d+[A-Z]*|LN\d+[A-Z]*|EFB[\s\-]*[A-Z0-9]*|AGM[\s\-]*[A-Z0-9]*|Q85|M42|S95|T110|55D23[LR]?|75D23[LR]?|80D26[LR]?|95D31[LR]?)\b""", RegexOption.IGNORE_CASE)
    private val phoneRegex = Regex("""\b(\+?6?01[\d\-\s]{7,11})\b""")
    private val isoDateRegex = Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    private val plateRegex = Regex("""\b([A-Z]{1,3}\s?\d{1,4}\s?[A-Z]{0,2})\b""")

    fun parseText(rawText: String, defaultDate: String): List<ParsedWarrantyRow> {
        val lines = rawText.replace("\r\n", "\n").replace("\r", "\n").lines()
        val result = mutableListOf<ParsedWarrantyRow>()
        var currentStatus = WarrantyClaimStatus.PENDING
        var pending: ParsedWarrantyRow? = null

        fun flush() {
            pending?.let { if (it.batterySize.isNotBlank() || it.brandModel.isNotBlank()) result.add(it) }
            pending = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val lower = line.lowercase()
            if (line.startsWith("---")) {
                flush()
                continue
            }
            if (lower.startsWith("*total claims") || lower.startsWith("total claims") ||
                lower.contains("warranty claims —") || lower.contains("warranty claims -")
            ) {
                flush()
                continue
            }

            // Status section header
            val headerMatch = sectionHeaderRegex.find(line)
            if (headerMatch != null) {
                flush()
                currentStatus = WarrantyClaimStatus.fromRaw(headerMatch.groupValues[1])
                continue
            }

            // Numbered entry from Share Note
            val numMatch = numberedItemRegex.find(line)
            if (numMatch != null) {
                flush()
                val body = numMatch.groupValues[1]
                    .replace(Regex("""\[Stock\s*-\d+\]""", RegexOption.IGNORE_CASE), "")
                    .trim()
                val typeMatch = claimTypeParenRegex.find(body)
                val claimType = if (typeMatch != null) {
                    WarrantyClaimType.fromRaw(typeMatch.groupValues[1].replace(" ", "_"))
                } else {
                    WarrantyClaimType.SUPPLIER_CLAIM
                }
                val cleanItem = if (typeMatch != null) body.removeRange(typeMatch.range).trim() else body
                val (sz, brand) = splitSizeAndBrand(cleanItem)
                pending = ParsedWarrantyRow(
                    batterySize = sz,
                    brandModel = brand,
                    status = currentStatus,
                    claimType = claimType,
                    date = defaultDate
                )
                continue
            }

            // Detail lines belonging to current numbered item
            if (pending != null) {
                var cur = pending!!
                if (lower.startsWith("note:")) {
                    val n = line.substringAfter(":").trim()
                    pending = cur.copy(note = listOf(cur.note, n).filter { it.isNotBlank() }.joinToString(" | "))
                    continue
                }
                val parts = line.split("•", "|", ";").map { it.trim() }.filter { it.isNotBlank() }
                var matchedDetail = false
                for (p in parts) {
                    val pl = p.lowercase()
                    when {
                        pl.startsWith("supplier:") -> {
                            cur = cur.copy(supplier = p.substringAfter(":").trim())
                            matchedDetail = true
                        }
                        pl.startsWith("s/n:") || pl.startsWith("serial:") -> {
                            cur = cur.copy(serialNo = p.substringAfter(":").trim())
                            matchedDetail = true
                        }
                        pl.startsWith("date:") -> {
                            val d = isoDateRegex.find(p)?.value
                            if (d != null) cur = cur.copy(date = d)
                            matchedDetail = true
                        }
                        phoneRegex.containsMatchIn(p) && cur.customerPhone.isBlank() -> {
                            cur = cur.copy(customerPhone = phoneRegex.find(p)!!.value.trim())
                            matchedDetail = true
                        }
                        plateRegex.matches(p.uppercase()) && cur.customerPlate.isBlank() -> {
                            cur = cur.copy(customerPlate = p.uppercase())
                            matchedDetail = true
                        }
                    }
                }
                if (matchedDetail) {
                    pending = cur
                    continue
                }
            }

            // Fallback: CSV / TSV / pipe-delimited row (e.g. Excel export: Size, Brand, Plate, Phone, Supplier, Status, Note)
            if (line.contains("\t") || line.contains(",") || line.contains("|")) {
                val sep = when {
                    line.contains("\t") -> "\t"
                    line.contains("|") -> "|"
                    else -> ","
                }
                val cols = line.split(sep).map { it.trim() }
                if (cols.size >= 2) {
                    val firstLower = cols[0].lowercase()
                    if (firstLower == "size" || firstLower == "battery size" || firstLower == "date") continue
                    flush()
                    val (sz, brand) = if (cols[0].isNotBlank() && cols[1].isNotBlank()) {
                        cols[0].uppercase() to cols[1]
                    } else {
                        splitSizeAndBrand(cols.firstOrNull { it.isNotBlank() }.orEmpty())
                    }
                    val rest = cols.drop(2)
                    var plate = ""
                    var phone = ""
                    var supplier = ""
                    var status = currentStatus
                    var note = ""
                    for (c in rest) {
                        val cl = c.lowercase()
                        when {
                            c.isBlank() -> Unit
                            cl in listOf("delay", "pending", "in progress", "approved", "progress supplier", "waiting customer pickup", "rejected", "completed", "replaced") ->
                                status = WarrantyClaimStatus.fromRaw(c)
                            phoneRegex.containsMatchIn(c) && phone.isBlank() ->
                                phone = phoneRegex.find(c)!!.value.trim()
                            plateRegex.matches(c.uppercase()) && plate.isBlank() ->
                                plate = c.uppercase()
                            supplier.isBlank() -> supplier = c
                            else -> note = listOf(note, c).filter { it.isNotBlank() }.joinToString(" | ")
                        }
                    }
                    if (sz.isNotBlank() || brand.isNotBlank()) {
                        result.add(
                            ParsedWarrantyRow(
                                batterySize = sz,
                                brandModel = brand,
                                status = status,
                                claimType = WarrantyClaimType.SUPPLIER_CLAIM,
                                date = defaultDate,
                                customerPlate = plate,
                                customerPhone = phone,
                                supplier = supplier,
                                note = note
                            )
                        )
                    }
                }
            }
        }
        flush()
        return result
    }

    private fun splitSizeAndBrand(raw: String): Pair<String, String> {
        val clean = raw.trim()
        val match = sizeTokens.find(clean)
        return if (match != null) {
            val sz = match.value.trim().uppercase()
            val brand = clean.removeRange(match.range).trim().ifBlank { "BATTERY" }
            sz to brand
        } else {
            val tokens = clean.split(Regex("\\s+"), limit = 2)
            val sz = tokens.getOrNull(0).orEmpty().uppercase().ifBlank { "WARRANTY" }
            val brand = tokens.getOrNull(1).orEmpty().ifBlank { "BATTERY" }
            sz to brand
        }
    }
}
