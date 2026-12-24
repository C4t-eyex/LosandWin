package com.pennywiseai.tracker.worker

import java.io.File

/**
 * Un sitio al que LosandWin envía el archivo de movimientos. Cada destino vive en su
 * propio archivo y se registra con Hilt `@IntoSet`: quitar uno es borrar ese archivo.
 */
interface PcExportDestination {
    enum class Outcome { SENT, UNCONFIRMED, FAILED }

    suspend fun isConfigured(): Boolean

    suspend fun send(file: File): Outcome
}
