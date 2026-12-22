package com.pennywiseai.tracker.presentation.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.domain.spending.CardBillStatus
import com.pennywiseai.tracker.domain.spending.CardBills
import com.pennywiseai.tracker.ui.components.FormSheetButtons
import com.pennywiseai.tracker.ui.components.PennyWiseFormSheet
import com.pennywiseai.tracker.ui.components.RoundedField
import com.pennywiseai.tracker.ui.components.cards.IconTile
import com.pennywiseai.tracker.ui.components.cards.PennyWiseCardV2
import com.pennywiseai.tracker.ui.components.cards.SHORT_DATE
import com.pennywiseai.tracker.ui.components.orSupporting
import com.pennywiseai.tracker.ui.components.rememberAmountEntry
import com.pennywiseai.tracker.ui.text.withCommittedText
import com.pennywiseai.tracker.ui.theme.Dimensions
import com.pennywiseai.tracker.ui.theme.PennyWiseText
import com.pennywiseai.tracker.ui.theme.Spacing
import com.pennywiseai.tracker.utils.CurrencyFormatter
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * A credit card's "Bill" row: what's left to pay and when, or what to add so Safe
 * to spend can set it aside. A tap edits the due day and statement amount.
 */
@Composable
fun CardBillCard(
    status: CardBillStatus,
    onSave: (statementDay: Int?, dueDay: Int?, amount: BigDecimal?) -> Unit,
    onClear: () -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val card = status.card
    val bill = status.bill
    val today = LocalDate.now()

    val overdue = bill?.isOverdue(today) == true
    PennyWiseCardV2(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        contentPadding = Spacing.md,
        onClick = { editing = true }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // An overdue bill says so in colour before the words are read.
            IconTile(
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                containerColor = if (overdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = if (overdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    text = stringResource(R.string.card_bill_title),
                    style = PennyWiseText.rowTitle,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val entered = card.cardBillAmount != null && card.cardDueDay != null
                Text(
                    text = when {
                        bill == null && entered && status.needsBill -> stringResource(R.string.card_bill_new_statement)
                        bill == null && entered -> stringResource(R.string.card_bill_paid)
                        bill == null -> stringResource(R.string.card_bill_add)
                        overdue -> stringResource(
                            R.string.card_bill_overdue,
                            CurrencyFormatter.formatCurrency(bill.remaining, bill.currency),
                            bill.dueDate.format(SHORT_DATE)
                        )
                        else -> stringResource(
                            R.string.card_bill_due,
                            CurrencyFormatter.formatCurrency(bill.remaining, bill.currency),
                            bill.dueDate.format(SHORT_DATE)
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (bill != null && bill.paid.signum() > 0) {
                    Text(
                        text = stringResource(
                            R.string.card_bill_paid_part,
                            CurrencyFormatter.formatCurrency(bill.paid, bill.currency),
                            CurrencyFormatter.formatCurrency(bill.amount, bill.currency)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (bill != null && status.needsBill) {
                    Text(
                        text = stringResource(R.string.card_bill_new_statement),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(R.string.card_bill_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimensions.Icon.inline)
            )
        }
    }

    if (editing) {
        CardBillDialog(
            statementDay = card.statementDay,
            dueDay = card.cardDueDay,
            // Fechas a mostrar: las de la factura, o las del próximo corte con los días guardados.
            statementDate = bill?.statementDate ?: card.statementDay?.let { CardBills.statementDate(it, today.plusMonths(1)) },
            dueDate = bill?.dueDate,
            // A paid or older bill's amount isn't offered: saved unchanged, it would
            // quietly become the new statement's. Left blank, that bill stays as it was.
            amount = card.cardBillAmount.takeUnless { status.awaitsNewStatement },
            forNewStatement = status.awaitsNewStatement,
            currency = card.currency,
            onDismiss = { editing = false },
            onSave = { cut, day, amount ->
                onSave(cut, day, amount)
                editing = false
            },
            onClear = {
                onClear()
                editing = false
            }
        )
    }
}

/** Un botón con la fecha elegida (día y mes) que abre el calendario. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillDateField(label: String, date: LocalDate?, onPick: (LocalDate) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { picking = true },
        modifier = Modifier.fillMaxWidth(),
        shapes = ButtonDefaults.shapes()
    ) {
        Text("$label: ${date?.format(SHORT_DATE) ?: "—"}")
    }
    if (picking) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                        picking = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(R.string.accounts_action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.accounts_action_cancel))
                }
            },
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardBillDialog(
    statementDay: Int?,
    dueDay: Int?,
    statementDate: LocalDate?,
    dueDate: LocalDate?,
    amount: BigDecimal?,
    forNewStatement: Boolean,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Int?, Int?, BigDecimal?) -> Unit,
    onClear: () -> Unit
) {
    // Sin fecha hasta que el usuario elija una: un día inventado podría marcar la factura vencida.
    var cut by rememberSaveable { mutableStateOf(statementDate) }
    var pay by rememberSaveable {
        mutableStateOf(dueDate ?: statementDate?.let { s -> dueDay?.let { CardBills.dueDate(s, it) } })
    }
    // Se guarda el día; uno ya guardado no se pierde si el mes corto lo recorta.
    val cutDay = cut?.let { if (it == statementDate) statementDay else it.dayOfMonth } ?: statementDay
    val payDay = pay?.let { if (it == dueDate) dueDay else it.dayOfMonth } ?: dueDay
    // Saveable like the dates, so a rotation keeps them together.
    var text by rememberSaveable { mutableStateOf(amount?.toPlainString().orEmpty()) }
    val parsed = text.trim().toBigDecimalOrNull()
    val amountEntry = rememberAmountEntry(text, { text = it }, currency)
    val amountSum = amountEntry.sumHint
    // A sum that can't be an amount ("5÷0") isn't a blank one: Save would clear the bill.
    val valid = (text.isBlank() || (parsed != null && parsed.signum() >= 0)) && amountSum?.isError != true
    var confirmClear by remember { mutableStateOf(false) }

    PennyWiseFormSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.card_bill_title),
        actions = {
            FormSheetButtons(
                dismissText = stringResource(R.string.accounts_action_cancel),
                confirmText = stringResource(R.string.accounts_action_save),
                // Read the fields now, not as last drawn: a Save in the same frame as an edit gets the edit.
                onConfirm = withCommittedText { onSave(cutDay, payDay, text.trim().toBigDecimalOrNull()) },
                confirmEnabled = valid
            )
            if (dueDay != null || amount != null) {
                TextButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.fillMaxWidth(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.manage_accounts_action_clear))
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            BillDateField(stringResource(R.string.card_bill_cut_date), cut) { cut = it }
            BillDateField(stringResource(R.string.card_bill_pay_date), pay) { pay = it }
            OutlinedTextField(
                state = amountEntry.state,
                inputTransformation = amountEntry.inputTransformation,
                label = { Text(stringResource(R.string.card_bill_amount_label, currency)) },
                supportingText = amountSum.orSupporting {
                    Text(stringResource(if (forNewStatement) R.string.card_bill_amount_new_hint else R.string.card_bill_amount_hint))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                lineLimits = TextFieldLineLimits.SingleLine,
                isError = amountSum?.isError ?: !valid,
                modifier = Modifier.fillMaxWidth().then(amountEntry.modifier),
                shape = RoundedField.shape
            )
        }
    }

    if (confirmClear) {
        // Clearing drops the bill from Safe to spend, so ask first. Cancel returns
        // to the edit sheet with what was typed still there.
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.card_bill_clear_title)) },
            text = { Text(stringResource(R.string.card_bill_clear_message)) },
            confirmButton = {
                TextButton(
                    onClick = onClear,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shapes = ButtonDefaults.shapes()
                ) { Text(stringResource(R.string.manage_accounts_action_clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.accounts_action_cancel))
                }
            }
        )
    }
}
