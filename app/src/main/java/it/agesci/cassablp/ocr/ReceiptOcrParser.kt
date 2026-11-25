package it.agesci.cassablp.ocr

data class ParsedReceipt(
    val date: String? = null,
    val amount: String? = null,
    val merchant: String? = null
)

object ReceiptOcrParser {

    private val dateRegex = Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2,4})\b""")
    private val moneyRegex = Regex("""\b(\d{1,3}(?:[.\s]\d{3})*[.,]\d{2}|\d+[.,]\d{2})\b""")
    private val totalKeywords = listOf(
        "TOTALE COMPLESSIVO",
        "TOTALE EURO",
        "TOTALE",
        "IMPORTO PAGATO",
        "IMPORTO",
        "PAGATO",
        "DOVUTO"
    )
    private val ignoredHeaderTerms = listOf(
        "DOCUMENTO COMMERCIALE",
        "SCONTRINO",
        "P.IVA",
        "PARTITA IVA",
        "C.F.",
        "CODICE FISCALE",
        "TEL.",
        "TEL:",
        "VIA ",
        "PIAZZA ",
        "CORSO ",
        "VIALE ",
        "DATA",
        "ORA "
    )

    fun parse(rawText: String): ParsedReceipt {
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val date = extractDate(lines)
        val amount = extractTotalAmount(lines)
        val merchant = extractMerchant(lines)
        return ParsedReceipt(date = date, amount = amount, merchant = merchant)
    }

    private fun extractDate(lines: List<String>): String? {
        for (line in lines) {
            val match = dateRegex.find(line) ?: continue
            val day = match.groupValues[1].toIntOrNull() ?: continue
            val month = match.groupValues[2].toIntOrNull() ?: continue
            val yearRaw = match.groupValues[3]
            val year = when (yearRaw.length) {
                2 -> 2000 + (yearRaw.toIntOrNull() ?: continue)
                4 -> yearRaw.toIntOrNull() ?: continue
                else -> continue
            }
            if (day in 1..31 && month in 1..12 && year in 2020..2035) {
                return "%02d/%02d/%04d".format(day, month, year)
            }
        }
        return null
    }

    private fun extractTotalAmount(lines: List<String>): String? {
        // 1. Priorità alle righe con parole chiave di totale
        for (keyword in totalKeywords) {
            for (i in lines.indices) {
                val upper = lines[i].uppercase()
                if (upper.contains(keyword)) {
                    val onSameLine = findMaxMoney(lines[i])
                    if (onSameLine != null) return formatItalianDecimal(onSameLine)
                    val onNextLine = lines.getOrNull(i + 1)?.let { findMaxMoney(it) }
                    if (onNextLine != null) return formatItalianDecimal(onNextLine)
                }
            }
        }
        // 2. Fallback: importo massimo plausibile nello scontrino
        val allValues = lines.mapNotNull { findMaxMoney(it) }.filter { it in 0.05..99999.0 }
        val maxVal = allValues.maxOrNull() ?: return null
        return formatItalianDecimal(maxVal)
    }

    private fun findMaxMoney(line: String): Double? {
        return moneyRegex.findAll(line)
            .mapNotNull { match ->
                val raw = match.groupValues[1].replace(" ", "")
                val normalized = if (raw.contains(".") && raw.contains(",")) {
                    raw.replace(".", "").replace(",", ".")
                } else {
                    raw.replace(",", ".")
                }
                normalized.toDoubleOrNull()
            }
            .maxOrNull()
    }

    private fun formatItalianDecimal(value: Double): String {
        return "%.2f".format(value).replace(".", ",")
    }

    private fun extractMerchant(lines: List<String>): String? {
        return lines.firstOrNull { line ->
            val upper = line.uppercase()
            line.length >= 3 &&
                line.any { it.isLetter() } &&
                ignoredHeaderTerms.none { upper.contains(it) } &&
                !dateRegex.containsMatchIn(line)
        }?.take(60)
    }
}
