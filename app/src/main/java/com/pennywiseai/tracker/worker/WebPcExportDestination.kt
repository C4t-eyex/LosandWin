package com.pennywiseai.tracker.worker

import com.pennywiseai.tracker.data.pcexport.PcExportPreferences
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
import java.security.MessageDigest
import javax.inject.Inject

/** Envía el archivo a LosandWin Web por HTTPS, con una clave que solo sirve para importar. */
class WebPcExportDestination @Inject constructor(
    private val preferences: PcExportPreferences
) : PcExportDestination {

    override suspend fun isConfigured(): Boolean = !preferences.webKey.first().isNullOrBlank()

    /** Sin dirección fija, la busca en el canal donde la publica el servidor. */
    private fun discover(key: String): String? = try {
        val connection = URL(WebAddress.channelUrl(key) + "/raw?poll=1").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 30_000
            connection.readTimeout = 30_000
            val lines = connection.inputStream.bufferedReader().readLines()
            exportLog("web: canal respondió ${connection.responseCode}, ${lines.size} líneas")
            WebAddress.latest(lines, key)
        } finally {
            connection.disconnect()
        }
    } catch (e: IOException) {
        exportLog("web: no se pudo buscar la dirección: ${e.javaClass.simpleName}")
        null
    }

    /** Dirección https de la web (la fija o la publicada); null si no hay. */
    internal suspend fun address(key: String): String? {
        val fixed = preferences.webUrl.first().orEmpty()
        return withContext(Dispatchers.IO) {
            // La clave y los movimientos nunca viajan sin cifrar.
            fixed.ifBlank { discover(key).orEmpty() }.trimEnd('/').takeIf { it.startsWith("https://") }
        }
    }

    override suspend fun send(file: File): PcExportDestination.Outcome {
        val fixed = preferences.webUrl.first().orEmpty()
        val key = preferences.webKey.first().orEmpty()
        // Huella corta de la clave: permite compararla con la del servidor sin mostrarla.
        val print = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .take(4).joinToString("") { "%02x".format(it) }
        exportLog("web: clave largo=${key.length} huella=$print direcciónFija=${fixed.isNotBlank()}")
        val address = address(key)
        return withContext(Dispatchers.IO) {
            if (address == null) {
                exportLog("web: sin dirección https válida")
                return@withContext PcExportDestination.Outcome.FAILED
            }
            exportLog("web: enviando ${file.length()} bytes")
            try {
                val connection = URL("$address/api/sync").openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "POST"
                    connection.instanceFollowRedirects = false
                    connection.connectTimeout = 30_000
                    connection.readTimeout = 120_000
                    connection.doOutput = true
                    connection.setRequestProperty("Authorization", "Bearer $key")
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.setFixedLengthStreamingMode(file.length())
                    connection.outputStream.use { out -> file.inputStream().use { it.copyTo(out) } }
                    val code = connection.responseCode
                    exportLog("web: respondió $code")
                    if (code == HttpURLConnection.HTTP_CREATED) {
                        PcExportDestination.Outcome.SENT
                    } else {
                        PcExportDestination.Outcome.FAILED
                    }
                } finally {
                    connection.disconnect()
                }
            } catch (e: IOException) {
                exportLog("web: no se pudo conectar: ${e.javaClass.simpleName}")
                PcExportDestination.Outcome.FAILED
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class WebPcExportModule {
    @Binds
    @IntoSet
    abstract fun destination(web: WebPcExportDestination): PcExportDestination
}
