package com.pennywiseai.tracker.worker

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pennywiseai.tracker.R
import com.pennywiseai.tracker.data.database.entity.BudgetGroupType
import com.pennywiseai.tracker.data.preferences.IgnoredAccountsStore
import com.pennywiseai.tracker.data.preferences.NotificationPreferences
import com.pennywiseai.tracker.data.preferences.UserPreferencesRepository
import com.pennywiseai.tracker.data.repository.AccountBalanceRepository
import com.pennywiseai.tracker.data.repository.BudgetSummaryProvider
import com.pennywiseai.tracker.data.repository.TransactionRepository
import com.pennywiseai.tracker.domain.spending.CategoryAverages
import com.pennywiseai.tracker.domain.spending.MoneyAlertRules
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** Compares budgets and manual balances with what the user was already told. */
@Singleton
class MoneyAlertChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val budgetSummaryProvider: BudgetSummaryProvider,
    private val accountBalanceRepository: AccountBalanceRepository,
    private val userPreferencesRepository: NotificationPreferences,
    private val ignoredAccountsStore: IgnoredAccountsStore,
    private val transactionRepository: TransactionRepository,
    private val currencyPreferences: UserPreferencesRepository
) {
    /**
     * Categories spending more than they usually do: told once a month each, plus
     * one recap of the month that closed. Base currency only, never a mix.
     */
    suspend fun checkAverages() {
        val today = LocalDate.now()
        val month = YearMonth.from(today)
        val currency = currencyPreferences.baseCurrency.first()
        val byMonth = CategoryAverages.byMonth(
            transactionRepository
                .getTransactionsWithSplitsFiltered(month.minusMonths(4).atDay(1), today, currency)
                .first()
        )
        val recap = CategoryAverages.exceeded(month.minusMonths(1), byMonth)
        if (userPreferencesRepository.claimAverageAlert("summary", month.toString()) && recap.isNotEmpty()) {
            MoneyAlertNotifications.showAverageAlert(context, R.string.average_alert_recap_title, recap)
        }
        val over = CategoryAverages.exceeded(month, byMonth)
            .filter { userPreferencesRepository.claimAverageAlert(it, month.toString()) }
        if (over.isNotEmpty()) {
            MoneyAlertNotifications.showAverageAlert(context, R.string.average_alert_title, over)
        }
    }

    /**
     * Each LIMIT budget, as the Budgets screen sees it. With [notify] off this
     * only records what is already true, so turning the alerts on doesn't
     * replay a month of old news.
     */
    suspend fun checkBudgets(notify: Boolean) {
        val today = LocalDate.now()
        val summary = budgetSummaryProvider.summary(YearMonth.from(today)).first()
        for (spending in summary.groups) {
            val budget = spending.group.budget
            if (budget.groupType != BudgetGroupType.LIMIT) continue
            val tier = MoneyAlertRules.budgetTier(
                spending.totalActual, spending.totalBudget, spending.windowStart, spending.windowEnd, today,
                hasLimit = spending.hasLimit
            ) ?: continue
            val window = "${spending.windowStart}|${spending.windowEnd}|${budget.limitAmount.stripTrailingZeros().toPlainString()}" +
                // Limited to other accounts, it's news again. An unlimited budget keeps the key it had.
                if (budget.scope.isLimited) "|${budget.scopeProfileId}|${budget.scopeAccounts?.sorted()}" else ""
            if (userPreferencesRepository.claimBudgetAlert(budget.id, window, tier) && notify) {
                MoneyAlertNotifications.showBudgetAlert(context, spending, tier, summary.currency)
            }
        }
    }

    /**
     * Manual and cash accounts: no SMS reports their balance, so there is no
     * crossing to catch in [com.pennywiseai.tracker.data.manager.SmsTransactionProcessor].
     * One alert per dip. [AccountBalanceRepository] rearms it on the balance write
     * itself; the reset here only covers figures that skip it, like a restore.
     */
    // ponytail: an account already under its threshold gets one true alert on its next transaction; seed it if that annoys.
    suspend fun checkManualBalances() {
        // Worker context, never inside a database transaction, so waiting here can't deadlock.
        accountBalanceRepository.awaitLowBalanceRearms()
        val ignored = ignoredAccountsStore.keys()
        for (account in accountBalanceRepository.getAllLatestBalancesOnce()) {
            val threshold = account.lowBalanceThreshold ?: continue
            // Hiding an account keeps its threshold, and un-hiding it should still alert.
            if (IgnoredAccountsStore.isIgnored(ignored, account.bankName, account.accountLast4)) continue
            if (!accountBalanceRepository.isManualAccount(account.bankName, account.accountLast4)) continue
            val isLow = account.balance <= threshold
            if (userPreferencesRepository.claimLowBalanceAlert(account.bankName, account.accountLast4, isLow)) {
                MoneyAlertNotifications.showLowBalance(context, account)
            }
        }
    }
}

/**
 * Runs after a new transaction: live, added by hand or from chat, a bill marked
 * paid, or a recurring one booked. Never after a scan, an edit or a restore:
 * those change the past, they aren't news. A budget they pushed over the limit
 * is reported by the next new transaction, still true. A worker because the
 * unified-currency figures may fetch a rate over the network.
 */
@HiltWorker
class MoneyAlertWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val moneyAlertChecker: MoneyAlertChecker,
    private val userPreferencesRepository: NotificationPreferences
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            if (userPreferencesRepository.budgetAlertsEnabled.first()) {
                runCatching { moneyAlertChecker.checkBudgets(notify = true) }
                    .onFailure { Log.e(TAG, "Budget alert check failed", it) }
                runCatching { moneyAlertChecker.checkAverages() }
                    .onFailure { Log.e(TAG, "Average alert check failed", it) }
            }
            runCatching { moneyAlertChecker.checkManualBalances() }
                .onFailure { Log.e(TAG, "Manual balance check failed", it) }
        }
        // Always success: a failure would fail the appended runs behind it.
        return Result.success()
    }

    companion object {
        private const val TAG = "MoneyAlertWorker"
        private const val WORK_NAME = "money_alert_check"

        /** Appended, not replaced: a burst of SMS must neither cancel a run nor skip the newest charge. */
        fun enqueue(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                OneTimeWorkRequestBuilder<MoneyAlertWorker>().build()
            )
        }
    }
}
