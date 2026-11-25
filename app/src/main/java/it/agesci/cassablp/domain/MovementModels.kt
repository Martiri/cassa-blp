package it.agesci.cassablp.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
enum class Destination(val sheetName: String, val label: String) {
    CASSA("Cassa", "Cassa"),
    USCITE_CAMPI("Uscite/Campi", "Uscite / Campi")
}

@Immutable
enum class MovementType(val label: String) {
    USCITA("Uscita"),
    ENTRATA("Entrata")
}

@Immutable
enum class PaymentMethod(val sheetValue: String, val label: String) {
    CONTANTI("Contanti", "Contanti"),
    CARTA("Carta", "Carta del Branco"),
    BONIFICO("Bonifico", "Bonifico (Amministrazione)")
}

@Immutable
data class ActivitySlot(
    val index: Int,
    val title: String,
    val headerRow: Int,
    val firstEmptyRow: Int?,
    val usedRows: Int,
    val totalRows: Int = 15,
    val currentBalance: String = "€ 0,00"
) {
    val freeSlots: Int get() = (totalRows - usedRows).coerceAtLeast(0)
    val isFull: Boolean get() = firstEmptyRow == null || freeSlots == 0
}

@Immutable
data class DashboardSummary(
    val generalBalance: String = "€ 0,00",
    val cashIn: String = "€ 0,00",
    val cashOut: String = "€ 0,00",
    val cashBalance: String = "€ 0,00",
    val cardIn: String = "€ 0,00",
    val cardOut: String = "€ 0,00",
    val cardBalance: String = "€ 0,00",
    val bankBalance: String = "€ 0,00"
)

@Immutable
data class MovementDraft(
    val destination: Destination = Destination.CASSA,
    val activityIndex: Int? = null,
    val activityHeaderRow: Int? = null,
    val type: MovementType = MovementType.USCITA,
    val paymentMethod: PaymentMethod = PaymentMethod.CONTANTI,
    val date: String = "",
    val description: String = "",
    val amountInput: String = "",
    val operatorName: String = "",
    val notes: String = ""
)

@Serializable
@Immutable
data class QueuedMovement(
    val id: String,
    val createdAtEpochMs: Long,
    val destination: String,
    val activityIndex: Int? = null,
    val type: String,
    val paymentMethod: String,
    val date: String,
    val description: String,
    val amount: Double,
    val operatorName: String,
    val notes: String
)

sealed interface SubmitOutcome {
    data object SyncedOnline : SubmitOutcome
    data class QueuedOffline(val reason: String) : SubmitOutcome
}
