package it.agesci.cassablp.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import it.agesci.cassablp.CassaApplication

class SyncQueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as CassaApplication
        val repository = app.container.repository
        val pendingBefore = app.container.offlineQueue.snapshot().size
        if (pendingBefore == 0) return Result.success()

        repository.syncPendingQueue()
        val pendingAfter = app.container.offlineQueue.snapshot().size
        return if (pendingAfter == 0) Result.success() else Result.retry()
    }

    companion object {
        const val WORK_NAME = "cassa_blp_offline_sync"
    }
}
