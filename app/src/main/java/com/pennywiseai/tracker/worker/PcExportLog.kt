package com.pennywiseai.tracker.worker

import android.util.Log

/**
 * Diagnóstico del envío que sobrevive en release: ProGuard borra Log.d/i/w/e, no Log.println.
 * Nunca pasar aquí la clave, el canal, montos ni movimientos. Se lee con `logcat -s LwEnvio`.
 */
internal fun exportLog(message: String) {
    Log.println(Log.INFO, "LwEnvio", message)
}
