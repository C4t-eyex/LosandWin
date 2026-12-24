package com.pennywiseai.tracker.presentation.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.pennywiseai.tracker.data.pcexport.PcExportPreferences
import com.pennywiseai.tracker.worker.PcExportScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** LosandWin "Enviar al PC" en Ajustes > Datos. */
@HiltViewModel
class PcExportViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: PcExportPreferences,
    private val scheduler: PcExportScheduler
) : ViewModel() {

    val treeUri: Flow<String?> = preferences.treeUri
    val webUrl: Flow<String?> = preferences.webUrl
    val webKey: Flow<String?> = preferences.webKey
    val dailyEnabled: Flow<Boolean> = preferences.dailyEnabled
    val lastExportAt: Flow<Long?> = preferences.lastExportAt
    val sendNowState: Flow<WorkInfo.State?> = scheduler.sendNowState()

    fun onFolderSelected(uri: Uri) {
        viewModelScope.launch {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                preferences.setTreeUri(uri.toString())
                if (preferences.dailyEnabled.first()) scheduler.scheduleDaily()
            } catch (e: SecurityException) {
                Log.e(TAG, "La carpeta no dio permiso persistente", e)
            }
        }
    }

    fun setWeb(url: String, key: String) {
        viewModelScope.launch {
            preferences.setWeb(url, key)
            if (preferences.dailyEnabled.first()) scheduler.scheduleDaily()
        }
    }

    fun setDailyEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDailyEnabled(enabled)
            if (enabled) scheduler.scheduleDaily() else scheduler.cancelDaily()
        }
    }

    fun sendNow() {
        scheduler.sendNow()
    }

    private companion object {
        const val TAG = "PcExportViewModel"
    }
}
