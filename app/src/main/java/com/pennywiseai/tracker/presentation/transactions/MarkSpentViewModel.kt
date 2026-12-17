package com.pennywiseai.tracker.presentation.transactions

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.data.database.entity.TransactionEntity
import com.pennywiseai.tracker.data.database.entity.TransactionType
import com.pennywiseai.tracker.domain.usecase.AddTransactionUseCase
import com.pennywiseai.tracker.widget.WidgetRefresher
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * "Sí lo gasté": la plata pasada a otra cuenta propia que allá se gastó. La transferencia
 * queda como está y se registra el gasto desde la cuenta destino.
 */
@HiltViewModel
class MarkSpentViewModel @Inject constructor(
    private val addTransaction: AddTransactionUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    fun markAsSpent(transfer: TransactionEntity) {
        viewModelScope.launch {
            // El índice único del hash rechaza un segundo registro de la misma transferencia.
            val id = runCatching {
                addTransaction.execute(
                    amount = transfer.amount,
                    merchant = transfer.category,
                    category = transfer.category,
                    type = TransactionType.EXPENSE,
                    date = transfer.dateTime,
                    bankName = transfer.toBankName,
                    accountLast4 = transfer.toAccount,
                    currency = transfer.currency,
                )
            }.getOrDefault(-1L)
            if (id != -1L) WidgetRefresher.refreshTransactionWidgets(context)
            val message = if (id != -1L) R.string.txn_spent_done else R.string.txn_spent_failed
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}
