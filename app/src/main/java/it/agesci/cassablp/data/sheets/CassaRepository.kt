package it.agesci.cassablp.data.sheets

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import it.agesci.cassablp.data.auth.AuthTokenResult
import it.agesci.cassablp.data.auth.GoogleAuthManager
import it.agesci.cassablp.data.sync.SyncQueueWorker
import it.agesci.cassablp.domain.ActivitySlot
import it.agesci.cassablp.domain.DashboardSummary
import it.agesci.cassablp.domain.Destination
import it.agesci.cassablp.domain.MovementDraft
import it.agesci.cassablp.domain.MovementType
import it.agesci.cassablp.domain.MovementValidator
import it.agesci.cassablp.domain.PaymentMethod
import it.agesci.cassablp.domain.QueuedMovement
import it.agesci.cassablp.domain.SubmitOutcome
import it.agesci.cassablp.domain.UsciteCampiTableParser
import it.agesci.cassablp.security.EncryptedOfflineQueue
import it.agesci.cassablp.security.SecurePrefsStore
import java.io.IOException
import java.util.UUID

class ActivityTableFullException(message: String) : IllegalStateException(message)

class CassaRepository(
    private val context: Context,
    private val sheetsApi: SheetsApiService,
    private val authManager: GoogleAuthManager,
    private val securePrefsStore: SecurePrefsStore,
    private val offlineQueue: EncryptedOfflineQueue
) {
    suspend fun fetchDashboardSummary(): Result<DashboardSummary> {
        val token = when (val auth = authManager.authorizeSheets()) {
            is AuthTokenResult.Token -> auth.accessToken
            is AuthTokenResult.NeedsConsent -> return Result.failure(IllegalStateException("Consenso Google richiesto"))
            is AuthTokenResult.Error -> return Result.failure(IllegalStateException(auth.message))
        }

        return try {
            val response = sheetsApi.batchGetValues(
                bearerToken = "Bearer $token",
                spreadsheetId = securePrefsStore.spreadsheetId,
                ranges = listOf(
                    "'RIEPILOGO'!D6",
                    "'RIEPILOGO'!H5:H7",
                    "'RIEPILOGO'!H10:H12",
                    "'RIEPILOGO'!H16"
                )
            )
            if (response.code() == 401) authManager.invalidateToken()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("Errore Sheets HTTP ${response.code()}"))
            }
            val ranges = response.body()?.valueRanges.orEmpty()
            val general = ranges.getOrNull(0)?.values?.firstOrNull()?.firstOrNull() ?: "€ 0,00"
            val cashCol = ranges.getOrNull(1)?.values.orEmpty()
            val cardCol = ranges.getOrNull(2)?.values.orEmpty()
            val bank = ranges.getOrNull(3)?.values?.firstOrNull()?.firstOrNull() ?: "€ 0,00"

            Result.success(
                DashboardSummary(
                    generalBalance = general,
                    cashIn = cashCol.getOrNull(0)?.firstOrNull() ?: "€ 0,00",
                    cashOut = cashCol.getOrNull(1)?.firstOrNull() ?: "€ 0,00",
                    cashBalance = cashCol.getOrNull(2)?.firstOrNull() ?: "€ 0,00",
                    cardIn = cardCol.getOrNull(0)?.firstOrNull() ?: "€ 0,00",
                    cardOut = cardCol.getOrNull(1)?.firstOrNull() ?: "€ 0,00",
                    cardBalance = cardCol.getOrNull(2)?.firstOrNull() ?: "€ 0,00",
                    bankBalance = bank
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchActivities(): Result<List<ActivitySlot>> {
        val token = when (val auth = authManager.authorizeSheets()) {
            is AuthTokenResult.Token -> auth.accessToken
            is AuthTokenResult.NeedsConsent -> return Result.failure(IllegalStateException("Consenso Google richiesto"))
            is AuthTokenResult.Error -> return Result.failure(IllegalStateException(auth.message))
        }
        return try {
            val response = sheetsApi.getValues(
                bearerToken = "Bearer $token",
                spreadsheetId = securePrefsStore.spreadsheetId,
                range = "'Uscite/Campi'!A1:H190"
            )
            if (response.code() == 401) authManager.invalidateToken()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException("Errore lettura Uscite/Campi HTTP ${response.code()}"))
            }
            val rows = response.body()?.values.orEmpty()
            Result.success(UsciteCampiTableParser.parse(rows))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitMovement(
        draft: MovementDraft,
        selectedActivity: ActivitySlot?
    ): Result<SubmitOutcome> {
        val amount = MovementValidator.validate(draft, selectedActivity)
            .getOrElse { return Result.failure(it) }

        val queued = QueuedMovement(
            id = UUID.randomUUID().toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            destination = draft.destination.name,
            activityIndex = draft.activityIndex,
            type = draft.type.name,
            paymentMethod = draft.paymentMethod.name,
            date = draft.date.trim(),
            description = draft.description.trim(),
            amount = amount,
            operatorName = draft.operatorName.trim(),
            notes = draft.notes.trim()
        )

        return try {
            sendToSheets(queued).getOrThrow()
            Result.success(SubmitOutcome.SyncedOnline)
        } catch (e: IOException) {
            offlineQueue.enqueue(queued)
            scheduleBackgroundSync()
            Result.success(SubmitOutcome.QueuedOffline("Connessione assente: movimento salvato in coda cifrata."))
        } catch (e: ActivityTableFullException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendToSheets(item: QueuedMovement): Result<Unit> {
        val token = when (val auth = authManager.authorizeSheets()) {
            is AuthTokenResult.Token -> auth.accessToken
            is AuthTokenResult.NeedsConsent -> return Result.failure(IOException("Consenso Google richiesto"))
            is AuthTokenResult.Error -> return Result.failure(IOException(auth.message))
        }

        val destination = Destination.valueOf(item.destination)
        val type = MovementType.valueOf(item.type)
        val payment = PaymentMethod.valueOf(item.paymentMethod)
        val rowValues = MovementValidator.toSheetRow(
            date = item.date,
            description = item.description,
            operatorName = item.operatorName,
            type = type,
            amount = item.amount,
            paymentMethod = payment,
            notes = item.notes
        )
        val body = ValueRangeBody(values = listOf(rowValues))

        return when (destination) {
            Destination.CASSA -> {
                val res = sheetsApi.appendValues(
                    bearerToken = "Bearer $token",
                    spreadsheetId = securePrefsStore.spreadsheetId,
                    range = "'Cassa'!A:G",
                    body = body
                )
                if (!res.isSuccessful) {
                    return Result.failure(IllegalStateException("Errore scrittura Cassa HTTP ${res.code()}"))
                }
                Result.success(Unit)
            }

            Destination.USCITE_CAMPI -> {
                val targetIndex = item.activityIndex
                    ?: return Result.failure(IllegalArgumentException("Indice attività mancante"))
                val activities = fetchActivities().getOrElse { return Result.failure(it) }
                val target = activities.firstOrNull { it.index == targetIndex }
                    ?: return Result.failure(IllegalStateException("Tabella Attività $targetIndex non trovata"))
                val emptyRow = target.firstEmptyRow
                    ?: return Result.failure(
                        ActivityTableFullException("La tabella ${target.title} ha già tutte le 15 righe piene.")
                    )

                // Scrive SOLO A:G per non sovrascrivere mai la colonna H (SALDO ATTIVITA')
                val res = sheetsApi.updateValues(
                    bearerToken = "Bearer $token",
                    spreadsheetId = securePrefsStore.spreadsheetId,
                    range = "'Uscite/Campi'!A$emptyRow:G$emptyRow",
                    body = body
                )
                if (!res.isSuccessful) {
                    return Result.failure(IllegalStateException("Errore scrittura Uscite/Campi HTTP ${res.code()}"))
                }
                Result.success(Unit)
            }
        }
    }

    suspend fun syncPendingQueue(): Int {
        val items = offlineQueue.snapshot()
        var syncedCount = 0
        for (item in items) {
            val res = sendToSheets(item)
            if (res.isSuccess) {
                offlineQueue.removeById(item.id)
                syncedCount++
            } else {
                break
            }
        }
        return syncedCount
    }

    fun scheduleBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncQueueWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            SyncQueueWorker.WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }
}
