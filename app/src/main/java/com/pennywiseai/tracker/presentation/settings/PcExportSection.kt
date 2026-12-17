package com.pennywiseai.tracker.presentation.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.pennywiseai.tracker.R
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
    val hasFolder = !treeUri.isNullOrBlank()

    SectionHeaderV2(title = stringResource(R.string.pc_export_header))
    SettingsGroup {
        SettingsNavItem(
            icon = Icons.Default.FolderOpen,
            title = stringResource(R.string.pc_export_folder_title),
            subtitle = treeUri?.let { folderName(it) } ?: stringResource(R.string.pc_export_folder_none),
            onClick = { folderLauncher.launch(null) },
            position = ListItemPosition.Top
        )
        SettingsSwitchRow(
            icon = Icons.Default.Schedule,
            title = stringResource(R.string.pc_export_daily_title),
            subtitle = stringResource(R.string.pc_export_daily_subtitle),
            checked = dailyEnabled,
            onCheckedChange = { viewModel.setDailyEnabled(it) },
            position = ListItemPosition.Middle,
            enabled = hasFolder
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
            enabled = hasFolder
        )
    }
    Text(
        text = stringResource(R.string.pc_export_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Último tramo legible de la carpeta elegida (p. ej. "My Drive/LosandWin"). */
private fun folderName(treeUri: String): String =
    Uri.decode(treeUri).substringAfterLast(':').ifBlank { Uri.decode(treeUri) }
