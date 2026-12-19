package com.pennywiseai.tracker.presentation.loans

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pennywiseai.tracker.R

/** LosandWin: cómo se saldó una deuda. [FORGIVE] es el comportamiento anterior (perdonar el saldo). */
internal enum class SettleMethod { CASH, TRANSFER, OTHER, FORGIVE }

/** Opciones de pago y nota que se muestran al saldar un préstamo o al saldar cuentas con una persona. */
@Composable
internal fun SettleOptions(
    method: SettleMethod,
    onMethodChange: (SettleMethod) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.loans_settle_how),
            style = MaterialTheme.typography.labelLarge,
        )
        Column(Modifier.selectableGroup()) {
            SettleMethod.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option == method,
                            onClick = { onMethodChange(option) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = option == method, onClick = null)
                    Text(
                        text = stringResource(option.labelRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                    )
                }
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { onNoteChange(it.take(MAX_NOTE_LENGTH)) },
            label = { Text(stringResource(R.string.loans_settle_note_label)) },
            placeholder = { Text(stringResource(R.string.loans_settle_note_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(
                if (method == SettleMethod.FORGIVE) R.string.loans_settle_forgive_message
                else R.string.loans_settle_payment_message
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Texto del pago que queda en el movimiento: "Pago en efectivo – Juan · nota".
 * Null cuando se perdona el saldo, porque entonces no se registra ningún pago.
 */
@Composable
internal fun settlePaymentDescription(method: SettleMethod, person: String, note: String): String? {
    if (method == SettleMethod.FORGIVE) return null
    val base = stringResource(R.string.loans_settle_payment_description, stringResource(method.labelRes()), person)
    val clean = note.trim()
    return if (clean.isEmpty()) base else "$base · $clean"
}

private fun SettleMethod.labelRes(): Int = when (this) {
    SettleMethod.CASH -> R.string.loans_settle_method_cash
    SettleMethod.TRANSFER -> R.string.loans_settle_method_transfer
    SettleMethod.OTHER -> R.string.loans_settle_method_other
    SettleMethod.FORGIVE -> R.string.loans_settle_method_forgive
}

private const val MAX_NOTE_LENGTH = 200
