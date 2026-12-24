package com.pennywiseai.tracker.worker

import com.pennywiseai.tracker.data.pcexport.PcExportPreferences
import com.pennywiseai.tracker.data.pcexport.UsageRecords
import com.pennywiseai.tracker.data.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * Datos de uso, solo con consentimiento y con la web conectada. Es un extra: si falla no marca el
 * envío como fallido. Cada envío reemplaza el anterior en el servidor.
 */
class UsagePcExportDestination @Inject constructor(
    private val preferences: PcExportPreferences,
    private val transactionRepository: TransactionRepository,
    private val web: WebPcExportDestination
) : PcExportDestination {

    override suspend fun isConfigured(): Boolean =
        preferences.usageSource.first() != null && web.isConfigured()

    override suspend fun send(file: File): PcExportDestination.Outcome {
        val source = preferences.usageSource.first() ?: return PcExportDestination.Outcome.SENT
        post(source, UsageRecords.from(transactionRepository.getAllTransactionsList()))
        return PcExportDestination.Outcome.SENT
    }

    /** Borra del servidor lo que este teléfono había compartido. */
    suspend fun revoke(source: String) = post(source, emptyList())

    private suspend fun post(source: String, rows: List<UsageRecords.Row>) = withContext(Dispatchers.IO) {
        val key = preferences.webKey.first().orEmpty()
        val address = web.address(key)
        if (address == null) {
            exportLog("uso: sin dirección https válida")
            return@withContext
        }
        try {
            val connection = URL("$address/api/usage").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 30_000
                connection.readTimeout = 60_000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $key")
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(UsageRecords.json(source, rows).toByteArray()) }
                exportLog("uso: ${rows.size} registros, respondió ${connection.responseCode}")
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            exportLog("uso: falló ${e.javaClass.simpleName}")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class UsagePcExportModule {
    @Binds
    @IntoSet
    abstract fun bind(destination: UsagePcExportDestination): PcExportDestination
}
