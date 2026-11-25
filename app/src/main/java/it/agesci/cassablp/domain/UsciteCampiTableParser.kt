package it.agesci.cassablp.domain

object UsciteCampiTableParser {

    const val ROWS_PER_ACTIVITY = 15

    /**
     * Rileva dinamicamente le 10 tabelle attività nel foglio 'Uscite/Campi'.
     * Nel foglio reale le intestazioni si trovano alle righe 1, 20, 38, 56, 74, 92, 110, 128, 146, 164.
     * Ciascuna tabella ha 15 righe utili (headerRow + 1 .. headerRow + 15) sulle colonne A:G.
     * La colonna H contiene la formula SALDO ATTIVITA' e non va mai sovrascritta.
     */
    fun parse(rows: List<List<String>>): List<ActivitySlot> {
        val headerIndices = mutableListOf<Int>()
        for (i in rows.indices) {
            val row = rows[i]
            val colA = row.getOrNull(0)?.trim().orEmpty()
            val colH = row.getOrNull(7)?.trim().orEmpty()
            if (colA.equals("DATA", ignoreCase = true) &&
                colH.contains("SALDO", ignoreCase = true)
            ) {
                headerIndices.add(i)
            }
        }

        return headerIndices.mapIndexed { idx, zeroBasedHeader ->
            val oneBasedHeader = zeroBasedHeader + 1
            val customTitle = if (zeroBasedHeader > 0) {
                rows[zeroBasedHeader - 1]
                    .take(7)
                    .firstOrNull { it.isNotBlank() }
                    ?.trim()
            } else {
                null
            }
            val title = customTitle ?: "Attività ${idx + 1}"
            val balance = rows.getOrNull(zeroBasedHeader + 1)
                ?.getOrNull(7)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "€ 0,00"

            var used = 0
            var firstEmpty: Int? = null
            for (offset in 1..ROWS_PER_ACTIVITY) {
                val dataZeroBased = zeroBasedHeader + offset
                val dataRow = rows.getOrNull(dataZeroBased).orEmpty()
                val hasContent = (0..6).any { col -> dataRow.getOrNull(col)?.isNotBlank() == true }
                if (hasContent) {
                    used++
                } else if (firstEmpty == null) {
                    firstEmpty = oneBasedHeader + offset
                }
            }

            ActivitySlot(
                index = idx + 1,
                title = title,
                headerRow = oneBasedHeader,
                firstEmptyRow = firstEmpty,
                usedRows = used,
                totalRows = ROWS_PER_ACTIVITY,
                currentBalance = balance
            )
        }
    }
}
