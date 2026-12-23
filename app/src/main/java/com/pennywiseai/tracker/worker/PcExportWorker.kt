package com.pennywiseai.tracker.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pennywiseai.tracker.backup.folder.FolderBackupWriter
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
 * LosandWin "Enviar al PC": escribe todos los movimientos en un JSON dentro de la
 * carpeta elegida (Google Drive). El archivo se reemplaza entero en cada envío; el
 * script del PC quita los duplicados, así que reenviar nunca duplica nada.
 */
@HiltWorker
class PcExportWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val transactionRepository: TransactionRepository,
    private val folderWriter: FolderBackupWriter,
    private val preferences: PcExportPreferences,
    private val personalization: PcPersonalizationSource
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val treeUri = preferences.treeUri.first()
        if (treeUri.isNullOrBlank()) {
            Log.w(TAG, "No hay carpeta elegida para Enviar al PC")
            return Result.failure()
        }
        if (!folderWriter.canWriteToFolder(treeUri, FILE_NAME)) {
            Log.w(TAG, "No se puede escribir en la carpeta de Enviar al PC")
            return Result.retry()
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
        val result = try {
            file.writeText(json)
            folderWriter.writeBackup(treeUri, file, FILE_NAME, TEMP_FILE_NAME)
        } finally {
            file.delete()
        }

        return when (result) {
            is FolderBackupWriter.Result.Success -> {
                preferences.recordExport(System.currentTimeMillis(), fingerprint)
                Result.success()
            }
            FolderBackupWriter.Result.NameUnconfirmed -> {
                // Quedó escrito, pero quizá con otro nombre: sin huella, el próximo envío lo repite.
                Log.w(TAG, "Enviar al PC: no se pudo confirmar el nombre del archivo")
                preferences.recordExport(System.currentTimeMillis())
                Result.success()
            }
            is FolderBackupWriter.Result.Failure -> {
                Log.e(TAG, "Enviar al PC falló: ${result.message}")
                Result.retry()
            }
        }
    }

    companion object {
        private const val TAG = "PcExport"
        const val FILE_NAME = "losandwin-movimientos.json"
        const val TEMP_FILE_NAME = "losandwin-movimientos.json.tmp"
        const val KEY_FORCE = "force"
    }
}
