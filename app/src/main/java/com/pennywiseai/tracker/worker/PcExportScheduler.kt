package com.pennywiseai.tracker.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** LosandWin "Enviar al PC": envío diario (2 a. m.) y envío inmediato desde Ajustes. */
@Singleton
class PcExportScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager get() = WorkManager.getInstance(context)

    fun scheduleDaily() {
        val request = PeriodicWorkRequestBuilder<PcExportWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(ScheduledFolderBackupScheduler.computeInitialDelayMs(), TimeUnit.MILLISECONDS)
            // Envío diario sin urgencia: espera si la batería está baja.
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        workManager.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancelDaily() {
        workManager.cancelUniqueWork(DAILY_WORK)
    }

    fun sendNow() {
        workManager.enqueueUniqueWork(
            NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<PcExportWorker>()
                .setInputData(workDataOf(PcExportWorker.KEY_FORCE to true))
                .build()
        )
    }

    /** Estado del último "Enviar ahora", o null si nunca se pidió. */
    fun sendNowState(): Flow<WorkInfo.State?> =
        workManager.getWorkInfosForUniqueWorkFlow(NOW_WORK).map { infos -> infos.lastOrNull()?.state }

    companion object {
        const val DAILY_WORK = "losandwin_pc_export_daily"
        const val NOW_WORK = "losandwin_pc_export_now"
    }
}
