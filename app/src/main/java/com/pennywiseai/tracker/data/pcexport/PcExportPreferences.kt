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

    private val webUrlKey = stringPreferencesKey("web_url")
    private val webKeyKey = stringPreferencesKey("web_key")
    val webUrl: Flow<String?> = context.pcExportSettings.data.map { it[webUrlKey] }
    val webKey: Flow<String?> = context.pcExportSettings.data.map { it[webKeyKey] }

    // Cambiar un destino borra la huella, para que el próximo envío diario lo llene.
    suspend fun setTreeUri(uri: String) {
        context.pcExportSettings.edit {
            it[treeUriKey] = uri
            it.remove(lastFingerprintKey)
        }
    }

    suspend fun setWeb(url: String, key: String) {
        context.pcExportSettings.edit {
            it[webUrlKey] = url.trim()
            it[webKeyKey] = key.trim()
            it.remove(lastFingerprintKey)
        }
    }

    // Id al azar que solo existe mientras la persona comparte datos de uso: null = no comparte.
    private val usageKey = stringPreferencesKey("usage_source")
    val usageSource: Flow<String?> = context.pcExportSettings.data.map { it[usageKey] }

    suspend fun setUsageSharing(enabled: Boolean) {
        context.pcExportSettings.edit {
            if (enabled) it[usageKey] = java.util.UUID.randomUUID().toString() else it.remove(usageKey)
            it.remove(lastFingerprintKey)
        }
    }

    /** Quita la conexión con la web, incluido el permiso de datos de uso. */
    suspend fun disconnectWeb() {
        context.pcExportSettings.edit {
            it.remove(webUrlKey)
            it.remove(webKeyKey)
            it.remove(usageKey)
        }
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
