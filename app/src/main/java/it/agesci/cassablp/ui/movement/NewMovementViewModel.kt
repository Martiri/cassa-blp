package it.agesci.cassablp.ui.movement

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.agesci.cassablp.data.sheets.CassaRepository
import it.agesci.cassablp.domain.ActivitySlot
import it.agesci.cassablp.domain.Destination
import it.agesci.cassablp.domain.MovementDraft
import it.agesci.cassablp.domain.MovementType
import it.agesci.cassablp.domain.MovementValidator
import it.agesci.cassablp.domain.PaymentMethod
import it.agesci.cassablp.domain.SubmitOutcome
import it.agesci.cassablp.ocr.MlKitReceiptScanner
import it.agesci.cassablp.security.EphemeralReceiptManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Immutable
data class NewMovementUiState(
    val step: Int = 1,
    val draft: MovementDraft = MovementDraft(
        date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    ),
    val activities: List<ActivitySlot> = emptyList(),
    val isLoadingActivities: Boolean = false,
    val activitiesError: String? = null,
    val isScanningOcr: Boolean = false,
    val ocrNotice: String? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val submitOutcome: SubmitOutcome? = null
)

class NewMovementViewModel(
    private val repository: CassaRepository,
    private val ocrScanner: MlKitReceiptScanner,
    private val ephemeralReceiptManager: EphemeralReceiptManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewMovementUiState())
    val uiState: StateFlow<NewMovementUiState> = _uiState.asStateFlow()

    private var pendingCameraFile: File? = null

    fun createCameraTarget(): Uri {
        val (file, uri) = ephemeralReceiptManager.createTempReceiptFile()
        pendingCameraFile = file
        return uri
    }

    fun onCameraCaptured(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) {
            ephemeralReceiptManager.deleteFile(file)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningOcr = true, errorMessage = null, ocrNotice = null) }
            ocrScanner.scanAndDeleteTempFile(file)
                .onSuccess { parsed ->
                    _uiState.update { state ->
                        state.copy(
                            isScanningOcr = false,
                            step = 2,
                            ocrNotice = "Dati estratti dallo scontrino (verifica prima di inviare).",
                            draft = state.draft.copy(
                                date = parsed.date ?: state.draft.date,
                                amountInput = parsed.amount ?: state.draft.amountInput,
                                description = parsed.merchant ?: state.draft.description
                            )
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isScanningOcr = false,
                            step = 2,
                            ocrNotice = "Impossibile leggere lo scontrino, inserisci i dati manualmente."
                        )
                    }
                }
        }
    }

    fun onGalleryPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningOcr = true, errorMessage = null, ocrNotice = null) }
            ocrScanner.scanFromUri(uri)
                .onSuccess { parsed ->
                    _uiState.update { state ->
                        state.copy(
                            isScanningOcr = false,
                            step = 2,
                            ocrNotice = "Dati estratti dallo scontrino (verifica prima di inviare).",
                            draft = state.draft.copy(
                                date = parsed.date ?: state.draft.date,
                                amountInput = parsed.amount ?: state.draft.amountInput,
                                description = parsed.merchant ?: state.draft.description
                            )
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isScanningOcr = false,
                            step = 2,
                            ocrNotice = "Impossibile leggere l'immagine, inserisci i dati manualmente."
                        )
                    }
                }
        }
    }

    fun startManual() {
        _uiState.update { it.copy(step = 2, ocrNotice = null, errorMessage = null) }
    }

    fun goToStep(step: Int) {
        _uiState.update { it.copy(step = step.coerceIn(1, 4), errorMessage = null) }
    }

    fun selectDestination(destination: Destination) {
        _uiState.update { state ->
            val allowed = MovementValidator.allowedPaymentMethods(destination)
            val safePayment = if (state.draft.paymentMethod in allowed) {
                state.draft.paymentMethod
            } else {
                allowed.first()
            }
            state.copy(
                errorMessage = null,
                draft = state.draft.copy(
                    destination = destination,
                    paymentMethod = safePayment,
                    activityIndex = if (destination == Destination.CASSA) null else state.draft.activityIndex,
                    activityHeaderRow = if (destination == Destination.CASSA) null else state.draft.activityHeaderRow
                )
            )
        }
        if (destination == Destination.USCITE_CAMPI && _uiState.value.activities.isEmpty()) {
            loadActivities()
        }
    }

    fun loadActivities() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingActivities = true, activitiesError = null) }
            repository.fetchActivities()
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingActivities = false, activities = list) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingActivities = false,
                            activitiesError = e.localizedMessage ?: "Impossibile caricare le 10 attività"
                        )
                    }
                }
        }
    }

    fun selectActivity(slot: ActivitySlot) {
        if (slot.isFull) return
        _uiState.update { state ->
            state.copy(
                errorMessage = null,
                draft = state.draft.copy(
                    activityIndex = slot.index,
                    activityHeaderRow = slot.headerRow
                )
            )
        }
    }

    fun selectType(type: MovementType) {
        _uiState.update { state ->
            state.copy(errorMessage = null, draft = state.draft.copy(type = type))
        }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        val allowed = MovementValidator.allowedPaymentMethods(_uiState.value.draft.destination)
        if (method !in allowed) return
        _uiState.update { state ->
            state.copy(errorMessage = null, draft = state.draft.copy(paymentMethod = method))
        }
    }

    fun updateDate(value: String) {
        _uiState.update { it.copy(errorMessage = null, draft = it.draft.copy(date = value)) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(errorMessage = null, draft = it.draft.copy(description = value)) }
    }

    fun updateAmount(value: String) {
        _uiState.update { it.copy(errorMessage = null, draft = it.draft.copy(amountInput = value)) }
    }

    fun updateOperatorName(value: String) {
        _uiState.update { it.copy(errorMessage = null, draft = it.draft.copy(operatorName = value)) }
    }

    fun updateNotes(value: String) {
        _uiState.update { it.copy(errorMessage = null, draft = it.draft.copy(notes = value)) }
    }

    fun submit() {
        val state = _uiState.value
        val selectedActivity = state.activities.firstOrNull { it.index == state.draft.activityIndex }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.submitMovement(state.draft, selectedActivity)
                .onSuccess { outcome ->
                    // Zero-Persistence: azzera immediatamente il nome operatore in memoria
                    _uiState.update { current ->
                        current.copy(
                            isSubmitting = false,
                            submitOutcome = outcome,
                            draft = current.draft.copy(operatorName = "")
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = e.localizedMessage ?: "Errore durante l'invio"
                        )
                    }
                }
        }
    }
}
