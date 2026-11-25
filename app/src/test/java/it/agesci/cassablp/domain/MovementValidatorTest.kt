package it.agesci.cassablp.domain

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MovementValidatorTest {

    @Test
    fun `blocks bonifico when destination is Cassa`() {
        val draft = MovementDraft(
            destination = Destination.CASSA,
            type = MovementType.USCITA,
            paymentMethod = PaymentMethod.BONIFICO,
            date = "25/11/2026",
            description = "Cambusa",
            amountInput = "25,50",
            operatorName = "Akela"
        )
        val result = MovementValidator.validate(draft, null)
        assertTrue(result.isFailure)
    }

    @Test
    fun `allows bonifico when destination is Uscite Campi with free slot`() {
        val slot = ActivitySlot(index = 1, title = "Attività 1", headerRow = 1, firstEmptyRow = 2, usedRows = 0)
        val draft = MovementDraft(
            destination = Destination.USCITE_CAMPI,
            activityIndex = 1,
            type = MovementType.USCITA,
            paymentMethod = PaymentMethod.BONIFICO,
            date = "25/11/2026",
            description = "Caparra casa",
            amountInput = "120,00",
            operatorName = "Bagheera"
        )
        val result = MovementValidator.validate(draft, slot)
        assertTrue(result.isSuccess)
        assertEquals(120.0, result.getOrThrow(), 0.001)
    }

    @Test
    fun `writes only column D for Entrata and only column E for Uscita`() {
        val entrataRow = MovementValidator.toSheetRow(
            date = "25/11/2026",
            description = "Quota uscita",
            operatorName = "Akela",
            type = MovementType.ENTRATA,
            amount = 15.0,
            paymentMethod = PaymentMethod.CONTANTI,
            notes = ""
        )
        assertEquals(JsonPrimitive(15.0), entrataRow[3])
        assertEquals(JsonPrimitive(""), entrataRow[4])

        val uscitaRow = MovementValidator.toSheetRow(
            date = "25/11/2026",
            description = "Spesa",
            operatorName = "Akela",
            type = MovementType.USCITA,
            amount = 10.5,
            paymentMethod = PaymentMethod.CARTA,
            notes = "Nota"
        )
        assertEquals(JsonPrimitive(""), uscitaRow[3])
        assertEquals(JsonPrimitive(10.5), uscitaRow[4])
    }
}
