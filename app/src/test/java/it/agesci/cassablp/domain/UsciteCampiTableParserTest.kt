package it.agesci.cassablp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsciteCampiTableParserTest {

    @Test
    fun `detects dynamic activity tables and first empty row without touching column H`() {
        val rows = MutableList(45) { emptyList<String>() }
        // Tabella 1 alla riga 1 (index 0)
        rows[0] = listOf("DATA", "OPERAZIONE", "ESEGUITO DA", "ENTRATE", "USCITE", "TIPO", "NOTE", "SALDO ATTIVITA'")
        rows[1] = listOf("10/11/2026", "Cambusa", "Akela", "", "20", "Contanti", "", "€ -20,00")
        // Tabella 2 alla riga 20 (index 19)
        rows[19] = listOf("DATA", "OPERAZIONE", "ESEGUITO DA", "ENTRATE", "USCITE", "TIPO", "NOTE", "SALDO ATTIVITA'")
        for (offset in 1..15) {
            rows[19 + offset] = listOf("01/11/2026", "Voce $offset", "Baloo", "", "5", "Contanti", "")
        }

        val parsed = UsciteCampiTableParser.parse(rows)
        assertEquals(2, parsed.size)

        val act1 = parsed[0]
        assertEquals(1, act1.headerRow)
        assertEquals(3, act1.firstEmptyRow)
        assertEquals(1, act1.usedRows)
        assertEquals("€ -20,00", act1.currentBalance)

        val act2 = parsed[1]
        assertEquals(20, act2.headerRow)
        assertNull(act2.firstEmptyRow)
        assertTrue(act2.isFull)
    }
}
