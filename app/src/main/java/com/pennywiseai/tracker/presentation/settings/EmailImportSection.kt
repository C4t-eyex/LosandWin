package com.pennywiseai.tracker.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.ui.components.cards.ListItemPosition
import com.pennywiseai.tracker.ui.components.cards.SectionHeaderV2
import com.pennywiseai.tracker.utils.AppDates

/**
 * LosandWin "Leer correo": conecta Gmail con una contraseña de aplicación y revisa
 * cada 3 horas las alertas del banco que no llegaron por SMS.
 */
@Composable
internal fun EmailImportSection(viewModel: EmailImportViewModel = hiltViewModel()) {
    val address by viewModel.address.collectAsStateWithLifecycle(initialValue = null)
    val lastCheckAt by viewModel.lastCheckAt.collectAsStateWithLifecycle(initialValue = null)
    val lastAdded by viewModel.lastAdded.collectAsStateWithLifecycle(initialValue = null)
    val checkState by viewModel.checkNowState.collectAsStateWithLifecycle(initialValue = null)
    var showDialog by remember { mutableStateOf(false) }
    val connected = !address.isNullOrBlank()

    SectionHeaderV2(title = stringResource(R.string.email_import_header))
    SettingsGroup {
        SettingsNavItem(
            icon = Icons.Default.Email,
            title = stringResource(R.string.email_import_account_title),
            subtitle = address ?: stringResource(R.string.email_import_account_none),
            onClick = { showDialog = true },
            position = ListItemPosition.Top
        )
        SettingsNavItem(
            icon = Icons.Default.Refresh,
            title = stringResource(R.string.email_import_now_title),
            subtitle = when (checkState) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED ->
                    stringResource(R.string.email_import_now_checking)
                WorkInfo.State.FAILED -> stringResource(R.string.email_import_now_failed)
                else -> lastCheckAt?.let { timestamp ->
                    stringResource(
                        R.string.email_import_now_last,
                        java.time.Instant.ofEpochMilli(timestamp)
                            .atZone(java.time.ZoneId.systemDefault())
                            .format(AppDates.dateTimeFormatter()),
                        lastAdded ?: 0
                    )
                } ?: stringResource(R.string.email_import_now_never)
            },
            onClick = { viewModel.checkNow() },
            position = ListItemPosition.Bottom,
            enabled = connected
        )
    }

    if (showDialog) {
        EmailAccountDialog(
            currentAddress = address,
            onConnect = { mail, password ->
                viewModel.connect(mail, password)
                showDialog = false
            },
            onDisconnect = {
                viewModel.disconnect()
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun EmailAccountDialog(
    currentAddress: String?,
    onConnect: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    var mail by rememberSaveable { mutableStateOf(currentAddress.orEmpty()) }
    // La contraseña no se guarda en el estado restaurable.
    var password by remember { mutableStateOf("") }
    val canSave = mail.contains("@") && password.replace(" ", "").length == APP_PASSWORD_LENGTH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.email_import_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.email_import_dialog_help),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = mail,
                    onValueChange = { mail = it },
                    label = { Text(stringResource(R.string.email_import_dialog_address)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.email_import_dialog_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConnect(mail, password) }, enabled = canSave) {
                Text(stringResource(R.string.email_import_dialog_connect))
            }
        },
        dismissButton = {
            if (currentAddress != null) {
                TextButton(onClick = onDisconnect) {
                    Text(stringResource(R.string.email_import_dialog_disconnect))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.email_import_dialog_cancel))
                }
            }
        }
    )
}

// Las contraseñas de aplicación de Google tienen 16 letras.
private const val APP_PASSWORD_LENGTH = 16
