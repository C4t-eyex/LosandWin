package com.pennywiseai.tracker.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.pennywiseai.tracker.data.email.EmailImportPreferences
import com.pennywiseai.tracker.worker.EmailImportScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** LosandWin "Leer correo" en Ajustes > Datos. */
@HiltViewModel
class EmailImportViewModel @Inject constructor(
    private val preferences: EmailImportPreferences,
    private val scheduler: EmailImportScheduler
) : ViewModel() {

    val address: Flow<String?> = preferences.address
    val lastCheckAt: Flow<Long?> = preferences.lastCheckAt
    val lastAdded: Flow<Int?> = preferences.lastAdded
    val checkNowState: Flow<WorkInfo.State?> = scheduler.checkNowState()

    /** Guarda la cuenta, programa la revisión cada 3 horas y revisa ya. */
    fun connect(address: String, appPassword: String) {
        viewModelScope.launch {
            // Google muestra la contraseña de aplicación en grupos de 4 con espacios.
            preferences.saveAccount(address.trim(), appPassword.replace(" ", ""))
            scheduler.schedulePeriodic()
            scheduler.checkNow()
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            scheduler.cancel()
            preferences.clear()
        }
    }

    fun checkNow() {
        scheduler.checkNow()
    }
}
