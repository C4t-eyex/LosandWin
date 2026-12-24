package com.pennywiseai.tracker.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pennywiseai.tracker.data.pcexport.PcExportFormatter
import com.pennywiseai.tracker.data.pcexport.PcExportPreferences
import com.pennywiseai.tracker.data.pcexport.PcPersonalizationSource
import com.pennywiseai.tracker.data.repository.TransactionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDateTime

/**
 * LosandWin "Enviar al PC": arma un JSON con todos los movimientos y lo entrega a
 * cada [PcExportDestination] configurado. El archivo se reemplaza entero en cada envío; el
 * script del PC quita los duplicados, así que reenviar nunca duplica nada.
 */
@HiltWorker
class PcExportWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val transactionRepository: TransactionRepository,
    private val destinations: Set<@JvmSuppressWildcards PcExportDestination>,
    private val preferences: PcExportPreferences,
    private val personalization: PcPersonalizationSource
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val targets = destinations.filter { it.isConfigured() }
        exportLog("inicio: intento=$runAttemptCount destinos=${targets.map { it.javaClass.simpleName }}")
        if (targets.isEmpty()) {
            Log.w(TAG, "No hay a dónde enviar")
            return Result.failure()
        }

        val transactions = transactionRepository.getAllTransactionsList()
        // El envío diario no reescribe el archivo si nada cambió; "Enviar ahora" siempre envía.
        val extra = personalization.read(transactions.map { it.merchantName })
        val fingerprint = PcExportFormatter.fingerprint(transactions, extra)
        val forced = inputData.getBoolean(KEY_FORCE, false)
        if (!forced && fingerprint == preferences.lastFingerprint.first()) {
            Log.d(TAG, "Sin cambios desde el último envío; no se reescribe")
            return Result.success()
        }

        val json = PcExportFormatter.format(transactions, LocalDateTime.now(), extra)
        val file = File(applicationContext.cacheDir, FILE_NAME)
        val outcomes = try {
            file.writeText(json)
            targets.map { it.send(file) }
        } finally {
            file.delete()
        }

        exportLog("fin: $outcomes")
        // Cada destino se intenta aunque otro falle; el reintento repite el archivo entero.
        // "Enviar ahora" no reintenta: la pantalla muestra el fallo en vez de quedar en "Enviando…".
        if (PcExportDestination.Outcome.FAILED in outcomes) {
            return if (forced) Result.failure() else Result.retry()
        }
        // Sin nombre confirmado no se guarda la huella: el próximo envío lo repite.
        val confirmed = PcExportDestination.Outcome.UNCONFIRMED !in outcomes
        preferences.recordExport(System.currentTimeMillis(), fingerprint.takeIf { confirmed })
        return Result.success()
    }

    companion object {
        private const val TAG = "PcExport"
        const val FILE_NAME = "losandwin-movimientos.json"
        const val TEMP_FILE_NAME = "losandwin-movimientos.json.tmp"
        const val KEY_FORCE = "force"
    }
}
