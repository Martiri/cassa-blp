package it.agesci.cassablp.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptOcrParserTest {

    @Test
    fun `extracts merchant, italian date and total from receipt`() {
        val raw = """
            SUPERMERCATO CONAD
            VIA ROMA 12 - MILANO
            P.IVA 01234567890
            DATA 25/11/2026 ORA 14:10
            PANE INTEGRALE     2,40
            LATTE PARZ. SCR.   1,50
            TOTALE COMPLESSIVO 3,90
            CONTANTI           5,00
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)
        assertEquals("SUPERMERCATO CONAD", parsed.merchant)
        assertEquals("25/11/2026", parsed.date)
        assertEquals("3,90", parsed.amount)
    }

    @Test
    fun `falls back to max plausible amount when keyword is missing`() {
        val raw = """
            CARTOLERIA LUPETTI
            12-03-26
            PENNE BLU 4,50
            QUADERNI  12,80
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)
        assertEquals("12/03/2026", parsed.date)
        assertEquals("12,80", parsed.amount)
    }
}
