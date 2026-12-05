package com.pennywiseai.tracker.data.pcexport

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// DataStore propio: no entra en la copia de seguridad de PennyWise. La carpeta es un
// permiso de este teléfono y no sirve en otro.
private val Context.pcExportSettings by preferencesDataStore(name = "pc_export_settings")

/** LosandWin "Enviar al PC": carpeta elegida, envío diario y última vez enviado. */
@Singleton
class PcExportPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private val treeUriKey = stringPreferencesKey("tree_uri")
    private val dailyKey = booleanPreferencesKey("daily_enabled")
    private val lastExportKey = longPreferencesKey("last_export_at")

    val treeUri: Flow<String?> = context.pcExportSettings.data.map { it[treeUriKey] }
    val dailyEnabled: Flow<Boolean> = context.pcExportSettings.data.map { it[dailyKey] ?: false }
    val lastExportAt: Flow<Long?> = context.pcExportSettings.data.map { it[lastExportKey] }

    suspend fun setTreeUri(uri: String) {
        context.pcExportSettings.edit { it[treeUriKey] = uri }
    }

    suspend fun setDailyEnabled(enabled: Boolean) {
        context.pcExportSettings.edit { it[dailyKey] = enabled }
    }

    // Huella de lo último enviado (ver PcExportFormatter.fingerprint).
    private val lastFingerprintKey = stringPreferencesKey("last_export_fingerprint")
    val lastFingerprint: Flow<String?> = context.pcExportSettings.data.map { it[lastFingerprintKey] }

    suspend fun recordExport(timestamp: Long, fingerprint: String? = null) {
        context.pcExportSettings.edit {
            it[lastExportKey] = timestamp
            if (fingerprint != null) it[lastFingerprintKey] = fingerprint
        }
    }
}
