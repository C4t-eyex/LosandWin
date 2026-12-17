package com.pennywiseai.tracker.presentation.accounts

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.data.database.entity.AccountBalanceEntity
import com.pennywiseai.tracker.domain.usecase.AddTransactionUseCase
import com.pennywiseai.tracker.ui.components.FormSheetButtons
import com.pennywiseai.tracker.ui.components.PennyWiseFormSheet
import com.pennywiseai.tracker.ui.components.RoundedField
import com.pennywiseai.tracker.ui.theme.Spacing
import com.pennywiseai.tracker.utils.CurrencyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDateTime
import javax.inject.Inject

/** Un abono es una transferencia a la tarjeta: baja la deuda y no vuelve a contar como gasto. */
@HiltViewModel
class PayCardViewModel @Inject constructor(
    private val addTransaction: AddTransactionUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    fun pay(card: AccountBalanceEntity, from: AccountBalanceEntity, amount: BigDecimal) {
        viewModelScope.launch {
            val id = runCatching {
                addTransaction.executeTransfer(
                    amount = amount,
                    date = LocalDateTime.now(),
                    currency = card.currency,
                    fromBankName = from.bankName,
                    fromLast4 = from.accountLast4,
                    toBankName = card.bankName,
                    toLast4 = card.accountLast4,
                )
            }.getOrDefault(-1L)
            val message = if (id != -1L) R.string.pay_card_done else R.string.pay_card_failed
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PayCardDialog(
    card: AccountBalanceEntity,
    sources: List<AccountBalanceEntity>,
    onDismiss: () -> Unit,
    viewModel: PayCardViewModel = hiltViewModel(),
) {
    var text by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(sources.maxByOrNull { it.balance }) }
    // En pesos no hay centavos: puntos y comas son separadores de miles.
    val amount = if (card.currency == "COP") {
        text.filter { it.isDigit() }.toBigDecimalOrNull()
    } else {
        text.replace(',', '.').toBigDecimalOrNull()
    }?.takeIf { it.signum() > 0 }

    val symbol = CurrencyFormatter.getCurrencySymbol(card.currency)

    PennyWiseFormSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.pay_card_title),
        subtitle = AccountBalanceEntity.accountLabel(card.bankName, card.accountLast4),
        actions = {
            FormSheetButtons(
                dismissText = stringResource(R.string.pay_card_cancel),
                confirmText = stringResource(R.string.pay_card_confirm),
                onConfirm = {
                    viewModel.pay(card, from!!, amount!!)
                    onDismiss()
                },
                confirmEnabled = amount != null && from != null,
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            TextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.pay_card_amount)) },
                leadingIcon = {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedField.shape,
                colors = RoundedField.colors(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Text(
                text = stringResource(R.string.pay_card_from),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                sources.forEach { account ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = account == from, role = Role.RadioButton, onClick = { from = account })
                            .padding(vertical = Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = account == from, onClick = null)
                        Text(
                            text = AccountBalanceEntity.accountLabel(account.bankName, account.accountLast4),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = CurrencyFormatter.formatCurrency(account.balance, account.currency),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
