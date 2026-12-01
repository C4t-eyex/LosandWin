package com.pennywiseai.tracker.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** LosandWin "Leer correo": revisión cada 3 horas (con internet) y revisión inmediata. */
@Singleton
class EmailImportScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager get() = WorkManager.getInstance(context)
    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<EmailImportWorker>(3, TimeUnit.HOURS)
            .setConstraints(online)
            // Al conectar ya corre "Revisar ahora": dos lecturas a la vez chocan en Gmail.
            .setInitialDelay(3, TimeUnit.HOURS)
            .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(PERIODIC_WORK)
        workManager.cancelUniqueWork(NOW_WORK)
    }

    fun checkNow() {
        workManager.enqueueUniqueWork(
            NOW_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<EmailImportWorker>().setConstraints(online).build()
        )
    }

    /** Estado del último "Revisar ahora", o null si nunca se pidió. */
    fun checkNowState(): Flow<WorkInfo.State?> =
        workManager.getWorkInfosForUniqueWorkFlow(NOW_WORK).map { infos -> infos.lastOrNull()?.state }

    companion object {
        const val PERIODIC_WORK = "losandwin_email_import"
        const val NOW_WORK = "losandwin_email_import_now"
    }
}
