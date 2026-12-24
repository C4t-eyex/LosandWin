package com.pennywiseai.tracker.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.data.pcexport.UsageRecords
import com.pennywiseai.tracker.ui.components.cards.ListItemPosition
import com.pennywiseai.tracker.ui.components.cards.SectionHeaderV2
import com.pennywiseai.tracker.utils.AppDates

/**
 * LosandWin "Enviar al PC": carpeta de Google Drive, envío diario y botón "Enviar ahora".
 * Función propia: no usa la copia programada ni el webhook de PennyWise Pro.
 */
@Composable
internal fun PcExportSection(viewModel: PcExportViewModel = hiltViewModel()) {
    val treeUri by viewModel.treeUri.collectAsStateWithLifecycle(initialValue = null)
    val dailyEnabled by viewModel.dailyEnabled.collectAsStateWithLifecycle(initialValue = false)
    val lastExportAt by viewModel.lastExportAt.collectAsStateWithLifecycle(initialValue = null)
    val sendState by viewModel.sendNowState.collectAsStateWithLifecycle(initialValue = null)

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri -> uri?.let { viewModel.onFolderSelected(it) } }
    )
    val webUrl by viewModel.webUrl.collectAsStateWithLifecycle(initialValue = null)
    val webKey by viewModel.webKey.collectAsStateWithLifecycle(initialValue = null)
    var editingWeb by remember { mutableStateOf(false) }
    val usageSharing by viewModel.usageSharing.collectAsStateWithLifecycle(initialValue = false)
    var askingUsage by remember { mutableStateOf(false) }
    val hasFolder = !treeUri.isNullOrBlank()
    val hasWeb = !webKey.isNullOrBlank()
    val hasDestination = hasFolder || hasWeb
    val context = LocalContext.current

    SectionHeaderV2(title = stringResource(R.string.pc_export_header))
    SettingsGroup {
        SettingsNavItem(
            icon = Icons.Default.FolderOpen,
            title = stringResource(R.string.pc_export_folder_title),
            subtitle = treeUri?.let { uri -> remember(uri) { folderName(context, uri) } } ?: stringResource(R.string.pc_export_folder_none),
            onClick = { folderLauncher.launch(null) },
            position = ListItemPosition.Top
        )
        SettingsNavItem(
            icon = Icons.Default.Language,
            title = stringResource(R.string.pc_export_web_title),
            subtitle = when {
                !hasWeb -> stringResource(R.string.pc_export_web_none)
                webUrl.isNullOrBlank() -> stringResource(R.string.pc_export_web_auto)
                else -> webUrl.orEmpty()
            },
            onClick = { editingWeb = true },
            position = ListItemPosition.Middle
        )
        SettingsSwitchRow(
            icon = Icons.Default.Insights,
            title = stringResource(R.string.pc_export_usage_title),
            subtitle = stringResource(R.string.pc_export_usage_subtitle),
            checked = usageSharing,
            onCheckedChange = { if (it) askingUsage = true else viewModel.setUsageSharing(false) },
            position = ListItemPosition.Middle,
            enabled = hasWeb
        )
        SettingsSwitchRow(
            icon = Icons.Default.Schedule,
            title = stringResource(R.string.pc_export_daily_title),
            subtitle = stringResource(R.string.pc_export_daily_subtitle),
            checked = dailyEnabled,
            onCheckedChange = { viewModel.setDailyEnabled(it) },
            position = ListItemPosition.Middle,
            enabled = hasDestination
        )
        SettingsNavItem(
            icon = Icons.Default.CloudUpload,
            title = stringResource(R.string.pc_export_now_title),
            subtitle = when (sendState) {
                WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED ->
                    stringResource(R.string.pc_export_now_sending)
                WorkInfo.State.FAILED -> stringResource(R.string.pc_export_now_failed)
                else -> lastExportAt?.let { timestamp ->
                    stringResource(
                        R.string.pc_export_now_last,
                        java.time.Instant.ofEpochMilli(timestamp)
                            .atZone(java.time.ZoneId.systemDefault())
                            .format(AppDates.dateTimeFormatter())
                    )
                } ?: stringResource(R.string.pc_export_now_never)
            },
            onClick = { viewModel.sendNow() },
            position = ListItemPosition.Bottom,
            enabled = hasDestination
        )
    }
    Text(
        text = stringResource(R.string.pc_export_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (askingUsage) {
        UsageConsentDialog(
            preview = viewModel::usagePreview,
            onDismiss = { askingUsage = false },
            onAccept = {
                viewModel.setUsageSharing(true)
                askingUsage = false
            }
        )
    }

    if (editingWeb) {
        WebDestinationDialog(
            initialUrl = webUrl.orEmpty(),
            initialKey = webKey.orEmpty(),
            onDismiss = { editingWeb = false },
            onSave = { url, key ->
                viewModel.setWeb(url, key)
                editingWeb = false
            }
        )
    }
}

@Composable
private fun WebDestinationDialog(
    initialUrl: String,
    initialKey: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var key by remember { mutableStateOf(initialKey) }
    val valid = url.isBlank() || url.trim().startsWith("https://")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pc_export_web_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.pc_export_web_url)) },
                    isError = !valid,
                    singleLine = true
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(stringResource(R.string.pc_export_web_key)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(url, key) }) {
                Text(stringResource(R.string.pc_export_web_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pc_export_web_cancel)) }
        }
    )
}

/** Consentimiento: dice qué se envía y muestra los registros antes de aceptar. */
@Composable
private fun UsageConsentDialog(
    preview: suspend () -> List<UsageRecords.Row>,
    onDismiss: () -> Unit,
    onAccept: () -> Unit
) {
    var rows by remember { mutableStateOf<List<UsageRecords.Row>?>(null) }
    LaunchedEffect(Unit) { rows = preview() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pc_export_usage_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.pc_export_usage_consent))
                rows?.let { list ->
                    Text(
                        stringResource(R.string.pc_export_usage_preview, list.size),
                        style = MaterialTheme.typography.titleSmall
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        items(list) {
                            Text(
                                listOf(it.merchant, it.category, it.bank).filter(String::isNotBlank)
                                    .joinToString(" · ") + " ×" + it.count,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        // Solo se puede aceptar cuando ya se ve lo que se va a enviar.
        confirmButton = {
            TextButton(enabled = rows != null, onClick = onAccept) {
                Text(stringResource(R.string.pc_export_usage_accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pc_export_web_cancel)) }
        }
    )
}

/** Último tramo legible de la carpeta elegida (p. ej. "My Drive/LosandWin"). */
// Drive entrega un identificador opaco en la URI: el nombre visible lo da DocumentFile.
private fun folderName(context: Context, treeUri: String): String =
    DocumentFile.fromTreeUri(context, Uri.parse(treeUri))?.name
        ?: Uri.decode(treeUri).substringAfterLast(':').ifBlank { Uri.decode(treeUri) }
