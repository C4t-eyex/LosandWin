package com.pennywiseai.tracker.worker

import android.util.Log
import com.pennywiseai.tracker.backup.folder.FolderBackupWriter
import com.pennywiseai.tracker.data.pcexport.PcExportPreferences
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject

/** Escribe el archivo en la carpeta elegida (Google Drive). */
class DrivePcExportDestination @Inject constructor(
    private val folderWriter: FolderBackupWriter,
    private val preferences: PcExportPreferences
) : PcExportDestination {

    override suspend fun isConfigured(): Boolean = !preferences.treeUri.first().isNullOrBlank()

    override suspend fun send(file: File): PcExportDestination.Outcome {
        val treeUri = preferences.treeUri.first().orEmpty()
        exportLog("drive: comprobando carpeta")
        if (!folderWriter.canWriteToFolder(treeUri, PcExportWorker.FILE_NAME)) {
            exportLog("drive: no se puede escribir en la carpeta")
            return PcExportDestination.Outcome.FAILED
        }
        val result = folderWriter.writeBackup(
            treeUri,
            file,
            PcExportWorker.FILE_NAME,
            PcExportWorker.TEMP_FILE_NAME
        )
        exportLog("drive: resultado ${result.javaClass.simpleName}")
        return when (result) {
            is FolderBackupWriter.Result.Success -> PcExportDestination.Outcome.SENT
            // Quedó escrito, pero quizá con otro nombre.
            FolderBackupWriter.Result.NameUnconfirmed -> PcExportDestination.Outcome.UNCONFIRMED
            is FolderBackupWriter.Result.Failure -> {
                Log.e(TAG, "La carpeta falló: ${result.message}")
                PcExportDestination.Outcome.FAILED
            }
        }
    }

    private companion object {
        const val TAG = "PcExportDrive"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DrivePcExportModule {
    @Binds
    @IntoSet
    abstract fun destination(drive: DrivePcExportDestination): PcExportDestination
}
