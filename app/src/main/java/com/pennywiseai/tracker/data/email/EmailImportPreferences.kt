package com.pennywiseai.tracker.data.email

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

// DataStore propio: no entra en la copia de seguridad. La contraseña va cifrada con
// una llave del Android Keystore que no sale del teléfono.
private val Context.emailImportSettings by preferencesDataStore(name = "email_import_settings")

/** LosandWin "Leer correo": cuenta de Gmail, contraseña de aplicación cifrada y última revisión. */
@Singleton
class EmailImportPreferences @Inject constructor(@ApplicationContext private val context: Context) {
    private val addressKey = stringPreferencesKey("address")
    private val passwordKey = stringPreferencesKey("sealed_app_password")
    private val lastCheckKey = longPreferencesKey("last_check_at_4") // _4: repasa los correos que el filtro anterior no veía
    private val lastAddedKey = intPreferencesKey("last_added")

    val address: Flow<String?> = context.emailImportSettings.data.map { it[addressKey] }
    val lastCheckAt: Flow<Long?> = context.emailImportSettings.data.map { it[lastCheckKey] }
    val lastAdded: Flow<Int?> = context.emailImportSettings.data.map { it[lastAddedKey] }

    suspend fun saveAccount(address: String, appPassword: String) {
        val sealed = seal(appPassword)
        context.emailImportSettings.edit {
            it[addressKey] = address
            it[passwordKey] = sealed
        }
    }

    /** Correo y contraseña en claro, o null si no hay cuenta. */
    suspend fun account(): Pair<String, String>? {
        val prefs = context.emailImportSettings.data.first()
        val address = prefs[addressKey] ?: return null
        val sealed = prefs[passwordKey] ?: return null
        return address to open(sealed)
    }

    suspend fun clear() {
        context.emailImportSettings.edit { it.clear() }
    }

    suspend fun recordCheck(timestamp: Long, added: Int) {
        context.emailImportSettings.edit {
            it[lastCheckKey] = timestamp
            it[lastAddedKey] = added
        }
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
        }.generateKey()
    }

    // base64(iv) + "." + base64(texto cifrado)
    private fun seal(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val out = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + "." + Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun open(sealed: String): String {
        val (iv, data) = sealed.split(".", limit = 2).map { Base64.decode(it, Base64.NO_WRAP) }
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }
        return String(cipher.doFinal(data), Charsets.UTF_8)
    }

    private companion object {
        const val ALIAS = "losandwin_email_import"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
