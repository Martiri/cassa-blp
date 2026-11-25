package it.agesci.cassablp.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

object MovementValidator {

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

    fun allowedPaymentMethods(destination: Destination): List<PaymentMethod> = when (destination) {
        Destination.CASSA -> listOf(PaymentMethod.CONTANTI, PaymentMethod.CARTA)
        Destination.USCITE_CAMPI -> listOf(PaymentMethod.CONTANTI, PaymentMethod.CARTA, PaymentMethod.BONIFICO)
    }

    fun parseAmount(raw: String): Double? {
        val cleaned = raw.trim()
            .replace("€", "")
            .replace(" ", "")
            .let { s ->
                if (s.contains(",") && s.contains(".")) {
                    s.replace(".", "").replace(",", ".")
                } else {
                    s.replace(",", ".")
                }
            }
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value.isFinite()) value else null
    }

    fun isValidDate(date: String): Boolean {
        return try {
            LocalDate.parse(date.trim(), dateFormatter)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun validate(draft: MovementDraft, selectedActivity: ActivitySlot?): Result<Double> {
        if (draft.destination == Destination.CASSA && draft.paymentMethod == PaymentMethod.BONIFICO) {
            return Result.failure(
                IllegalArgumentException("In Cassa non sono ammessi bonifici (riservati all'Amministrazione).")
            )
        }
        if (draft.destination == Destination.USCITE_CAMPI) {
            if (selectedActivity == null) {
                return Result.failure(IllegalArgumentException("Seleziona una tabella attività (1–10)."))
            }
            if (selectedActivity.isFull) {
                return Result.failure(
                    IllegalArgumentException("La tabella ${selectedActivity.title} ha già tutte le 15 righe occupate.")
                )
            }
        }
        if (!isValidDate(draft.date)) {
            return Result.failure(IllegalArgumentException("Inserisci una data valida nel formato gg/mm/aaaa."))
        }
        if (draft.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Inserisci una descrizione dell'operazione."))
        }
        val amount = parseAmount(draft.amountInput)
            ?: return Result.failure(IllegalArgumentException("Inserisci un importo valido maggiore di 0."))
        if (draft.operatorName.isBlank()) {
            return Result.failure(IllegalArgumentException("Il campo 'Eseguito da' è obbligatorio."))
        }
        return Result.success(amount)
    }

    /**
     * Costruisce la riga A:G per Google Sheets:
     * A=Data, B=Descrizione, C=Eseguito da, D=Entrate, E=Uscite, F=Tipo Pagamento, G=Note.
     * Scrive SOLO D o SOLO E lasciando vuota l'altra colonna.
     */
    fun toSheetRow(
        date: String,
        description: String,
        operatorName: String,
        type: MovementType,
        amount: Double,
        paymentMethod: PaymentMethod,
        notes: String
    ): List<JsonElement> {
        val formattedAmount = JsonPrimitive(amount)
        val empty = JsonPrimitive("")
        val entrata = if (type == MovementType.ENTRATA) formattedAmount else empty
        val uscita = if (type == MovementType.USCITA) formattedAmount else empty
        return listOf(
            JsonPrimitive(date.trim()),
            JsonPrimitive(description.trim()),
            JsonPrimitive(operatorName.trim()),
            entrata,
            uscita,
            JsonPrimitive(paymentMethod.sheetValue),
            JsonPrimitive(notes.trim())
        )
    }
}
