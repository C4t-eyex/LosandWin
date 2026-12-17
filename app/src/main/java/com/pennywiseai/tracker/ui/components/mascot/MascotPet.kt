package com.pennywiseai.tracker.ui.components.mascot

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * LosandWin: el animal que dibuja la mascota (el antiguo búho). Cada uno cambia la cara
 * y lo que se recorta de ella (nariz, boca, bigotes...); los ojos y las animaciones son
 * los mismos para todos.
 */
enum class MascotPet(val emoji: String, val label: String) {
    // Las mascotas oficiales de LosandWin; el caballero viene por defecto.
    Knight("🛡️", "Caballero"),
    Angel("👼", "Ángel"),
    Cat("🐱", "Gato"),
    Wolf("🐺", "Lobo"),
    Hamster("🐹", "Hámster"),
    Dachshund("🌭", "Perro salchicha"),
}

/**
 * El animal elegido. Es estado de Compose: al cambiarlo, toda mascota en pantalla se
 * vuelve a dibujar. Se guarda en preferencias simples (no es un dato de la copia de
 * seguridad).
 */
object MascotSkin {
    private const val PREFS = "losandwin_mascot"
    private const val KEY = "pet"

    var pet by mutableStateOf(MascotPet.Knight)
        private set

    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        pet = MascotPet.entries.firstOrNull { it.name == saved } ?: MascotPet.Knight
    }

    fun select(context: Context, value: MascotPet) {
        pet = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value.name).apply()
    }
}
