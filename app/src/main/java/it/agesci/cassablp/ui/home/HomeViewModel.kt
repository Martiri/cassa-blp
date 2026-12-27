package it.agesci.cassablp.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.agesci.cassablp.data.sheets.CassaRepository
import it.agesci.cassablp.data.update.AppUpdateClient
import it.agesci.cassablp.data.update.AppUpdateInfo
import it.agesci.cassablp.domain.DashboardSummary
import it.agesci.cassablp.domain.QueuedMovement
import it.agesci.cassablp.security.EncryptedOfflineQueue
import it.agesci.cassablp.security.SecurePrefsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val summary: DashboardSummary = DashboardSummary(),
    val isGoogleConnected: Boolean = false,
    val pendingQueue: List<QueuedMovement> = emptyList(),
    val statusMessage: String? = null,
    val isSyncingQueue: Boolean = false
)

class HomeViewModel(
    private val repository: CassaRepository,
    private val offlineQueue: EncryptedOfflineQueue,
    private val securePrefsStore: SecurePrefsStore
) : ViewModel() {

    private val _loading = MutableStateFlow(false)
    private val _summary = MutableStateFlow(DashboardSummary())
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _syncingQueue = MutableStateFlow(false)
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        _loading,
        _summary,
        offlineQueue.pending,
        _statusMessage,
        _syncingQueue
    ) { loading, summary, queue, msg, syncing ->
        HomeUiState(
            isLoading = loading,
            summary = summary,
            isGoogleConnected = securePrefsStore.isGoogleConnected,
            pendingQueue = queue,
            statusMessage = msg,
            isSyncingQueue = syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        refresh()
        viewModelScope.launch {
            _availableUpdate.value = AppUpdateClient().checkLatestRelease()
        }
    }

    fun dismissUpdate() {
        _availableUpdate.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _statusMessage.value = null
            try {
                repository.fetchDashboardSummary()
                    .onSuccess { _summary.value = it }
                    .onFailure { _statusMessage.value = it.localizedMessage }
            } catch (t: Throwable) {
                _statusMessage.value = t.localizedMessage ?: "Errore imprevisto"
            } finally {
                _loading.value = false
            }
        }
    }

    fun syncOfflineQueue() {
        viewModelScope.launch {
            _syncingQueue.value = true
            try {
                val synced = repository.syncPendingQueue()
                _statusMessage.value = if (synced > 0) {
                    "Sincronizzati $synced movimenti su Google Sheets."
                } else {
                    "Nessun movimento sincronizzato. Verifica la connessione."
                }
                if (synced > 0) refresh()
            } catch (t: Throwable) {
                _statusMessage.value = t.localizedMessage ?: "Errore sincronizzazione"
            } finally {
                _syncingQueue.value = false
            }
        }
    }
}
