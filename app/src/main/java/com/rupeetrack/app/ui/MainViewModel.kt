package com.rupeetrack.app.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rupeetrack.app.data.local.AccountEntity
import com.rupeetrack.app.data.local.CustomCategoryEntity
import com.rupeetrack.app.data.local.TransactionCategory
import com.rupeetrack.app.data.local.TransactionEntity
import com.rupeetrack.app.data.local.TransactionType
import com.rupeetrack.app.data.preferences.BudgetPreferences
import com.rupeetrack.app.data.repository.TransactionRepository
import com.rupeetrack.app.sms.SmsParser
import com.rupeetrack.app.ui.theme.color
import com.rupeetrack.app.ui.theme.resolveCategoryColor
import com.rupeetrack.app.util.AccountBalanceCalculator
import com.rupeetrack.app.util.FormatUtils
import com.rupeetrack.app.util.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

enum class TypeFilter(val label: String) {
    ALL("All"),
    CREDIT("Credit"),
    DEBIT("Debit")
}

enum class DateScopeFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    WEEK("7 Days")
}

fun TransactionEntity.categoryGroupKey(): String {
    val custom = customCategoryName?.trim()
    return if (!custom.isNullOrEmpty()) {
        "custom:${custom.lowercase(Locale.ENGLISH)}"
    } else {
        "builtin:${category.name}"
    }
}

data class AccountSummary(
    val accountKey: String,
    val bankName: String,
    val accountLast4: String?,
    val currentBalance: Double?,
    val monthlySpent: Double,
    val monthlyCredit: Double,
    val lastUpdatedTimestamp: Long,
    val lastBalanceTimestamp: Long,
    val isManualBalance: Boolean,
    val deltaTxCount: Int,
    val transactionCount: Int = 0,
    val baseBalance: Double? = null,
    val deltaDebit: Double = 0.0,
    val deltaCredit: Double = 0.0
) {
    val displayTitle: String
        get() = if (!accountLast4.isNullOrBlank()) "$bankName ••$accountLast4" else bankName

    val balanceSourceLabel: String
        get() = when {
            currentBalance == null -> "No SMS balance found yet"
            isManualBalance && deltaTxCount > 0 -> "Manual base • updated by $deltaTxCount new txn${if (deltaTxCount == 1) "" else "s"}"
            isManualBalance -> "Manually calibrated balance"
            deltaTxCount > 0 -> "SMS balance • updated by $deltaTxCount new txn${if (deltaTxCount == 1) "" else "s"}"
            else -> "Live balance synced from SMS"
        }
}

data class CategorySpend(
    val key: String,
    val category: TransactionCategory,
    val customCategoryName: String? = null,
    val displayName: String = category.displayName,
    val colorArgb: Long? = null,
    val amount: Double,
    val percentage: Float,
    val count: Int
) {
    fun resolvedColor(): Color = colorArgb?.let { Color(it.toInt()) } ?: category.color()
}

data class MonthlyCategoryPoint(
    val yearMonth: YearMonth,
    val label: String,
    val amount: Double,
    val isSelected: Boolean
)

data class DailySpendPoint(
    val date: LocalDate,
    val label: String,
    val amount: Double,
    val isToday: Boolean
)

data class DayTransactionGroup(
    val date: LocalDate,
    val transactions: List<TransactionEntity>,
    val totalDebit: Double,
    val totalCredit: Double
)

data class FilterState(
    val searchQuery: String = "",
    val typeFilter: TypeFilter = TypeFilter.ALL,
    val dateScope: DateScopeFilter = DateScopeFilter.ALL,
    val categoryFilter: TransactionCategory? = null,
    val selectedMonth: YearMonth = YearMonth.now()
)

data class CreditCardSummary(
    val accountKey: String,
    val bankName: String,
    val cardLast4: String?,
    val availableLimit: Double?,
    val monthlyDebit: Double,
    val monthlyCredit: Double,
    val totalTxCount: Int,
    val lastUpdatedTimestamp: Long
) {
    val displayTitle: String
        get() = if (!cardLast4.isNullOrBlank()) "$bankName ••$cardLast4" else "$bankName Card"
}

data class MainUiState(
    val allTransactions: List<TransactionEntity> = emptyList(),
    val customCategories: List<CustomCategoryEntity> = emptyList(),
    val accountSummaries: List<AccountSummary> = emptyList(),
    val totalAccountBalance: Double? = null,
    val creditCards: List<CreditCardSummary> = emptyList(),
    val creditCardTransactions: List<TransactionEntity> = emptyList(),
    val creditCardMonthlyDebit: Double = 0.0,
    val creditCardMonthlyCredit: Double = 0.0,
    val creditCardTotalAvlLimit: Double? = null,
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val groupedDayTransactions: List<DayTransactionGroup> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: TypeFilter = TypeFilter.ALL,
    val dateScope: DateScopeFilter = DateScopeFilter.ALL,
    val categoryFilter: TransactionCategory? = null,
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthlyBudgetLimit: Double = BudgetPreferences.DEFAULT_MONTHLY_BUDGET,
    val monthlySpent: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExcludedCount: Int = 0,
    val monthlyExcludedAmount: Double = 0.0,
    val todaySpent: Double = 0.0,
    val todayIncome: Double = 0.0,
    val todayCount: Int = 0,
    val yesterdaySpent: Double = 0.0,
    val safeDailyBudgetLeft: Double = 0.0,
    val dailySpendLast7Days: List<DailySpendPoint> = emptyList(),
    val categoryBreakdown: List<CategorySpend> = emptyList(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
) {
    val budgetProgress: Float
        get() = if (monthlyBudgetLimit <= 0.0) 0f else (monthlySpent / monthlyBudgetLimit).toFloat()

    val isBudgetWarning: Boolean
        get() = budgetProgress >= 0.8f && budgetProgress < 1.0f

    val isBudgetExceeded: Boolean
        get() = budgetProgress >= 1.0f && monthlyBudgetLimit > 0.0

    val monthlyNet: Double
        get() = monthlyIncome - monthlySpent
}

private data class DataBundle(
    val transactions: List<TransactionEntity>,
    val customCategories: List<CustomCategoryEntity>,
    val accounts: List<AccountEntity>,
    val hiddenAccountKeys: Set<String>
)

private data class ControlsBundle(
    val budgetLimit: Double,
    val filter: FilterState,
    val syncPair: Pair<Boolean, String?>
)

class MainViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val syncState = MutableStateFlow(false to (null as String?))

    private val dataFlow = combine(
        repository.transactions,
        repository.customCategories,
        repository.accounts,
        repository.hiddenAccountKeys
    ) { transactions, customCategories, accounts, hiddenKeys ->
        DataBundle(transactions, customCategories, accounts, hiddenKeys)
    }

    private val controlsFlow = combine(
        repository.monthlyBudgetLimit,
        filterState,
        syncState
    ) { budgetLimit, filter, syncPair ->
        ControlsBundle(budgetLimit, filter, syncPair)
    }

    val uiState: StateFlow<MainUiState> = combine(
        dataFlow,
        controlsFlow
    ) { data, controls ->
        val transactions = data.transactions
        val customCategories = data.customCategories
        val storedAccounts = data.accounts
        val hiddenAccountKeys = data.hiddenAccountKeys
        val budgetLimit = controls.budgetLimit
        val filter = controls.filter
        val (isSyncing, statusMsg) = controls.syncPair

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val weekStart = today.minusDays(6)

        val sortedAll = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id }
        )

        val query = filter.searchQuery.trim().lowercase()
        val cleanNumericQuery = query.replace(",", "").replace("₹", "").trim()

        val filtered = sortedAll.filter { tx ->
            val txDate = FormatUtils.toLocalDate(tx.timestamp)
            val matchesDate = when (filter.dateScope) {
                DateScopeFilter.ALL -> true
                DateScopeFilter.TODAY -> txDate == today
                DateScopeFilter.WEEK -> !txDate.isBefore(weekStart)
            }
            val matchesType = when (filter.typeFilter) {
                TypeFilter.ALL -> true
                TypeFilter.CREDIT -> tx.type == TransactionType.CREDIT
                TypeFilter.DEBIT -> tx.type == TransactionType.DEBIT
            }
            val matchesCategory = filter.categoryFilter == null || tx.category == filter.categoryFilter
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                tx.merchant.lowercase().contains(query) ||
                    tx.bankName.lowercase().contains(query) ||
                    tx.accountBadge.lowercase().contains(query) ||
                    tx.note.lowercase().contains(query) ||
                    tx.displayCategoryName.lowercase().contains(query) ||
                    (cleanNumericQuery.isNotEmpty() && tx.amount.toString().contains(cleanNumericQuery)) ||
                    (cleanNumericQuery.isNotEmpty() && tx.amount.toInt().toString().contains(cleanNumericQuery))
            }
            matchesDate && matchesType && matchesCategory && matchesQuery
        }

        val groupedDays = filtered
            .groupBy { FormatUtils.toLocalDate(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (date, list) ->
                val activeDay = list.filterNot { it.isExcludedFromSpend }
                DayTransactionGroup(
                    date = date,
                    transactions = list.sortedWith(
                        compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id }
                    ),
                    totalDebit = activeDay.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
                    totalCredit = activeDay.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
                )
            }

        val todayTxs = sortedAll.filter { FormatUtils.toLocalDate(it.timestamp) == today }
        val activeToday = todayTxs.filterNot { it.isExcludedFromSpend }
        val todaySpent = activeToday.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
        val todayIncome = activeToday.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
        val yesterdaySpent = sortedAll
            .filter { FormatUtils.toLocalDate(it.timestamp) == yesterday && !it.isExcludedFromSpend && it.type == TransactionType.DEBIT }
            .sumOf { it.amount }

        val debitByDate = sortedAll
            .filter { !it.isExcludedFromSpend && it.type == TransactionType.DEBIT }
            .groupBy { FormatUtils.toLocalDate(it.timestamp) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val dailySpendLast7Days = (6 downTo 0).map { daysAgo ->
            val d = today.minusDays(daysAgo.toLong())
            val label = if (d == today) {
                "Today"
            } else {
                d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(3)
            }
            DailySpendPoint(
                date = d,
                label = label,
                amount = debitByDate[d] ?: 0.0,
                isToday = d == today
            )
        }

        val (monthStart, monthEnd) = FormatUtils.monthRangeMillis(filter.selectedMonth)
        val monthTxs = sortedAll.filter { it.timestamp in monthStart until monthEnd }
        val activeMonthTxs = monthTxs.filterNot { it.isExcludedFromSpend }
        val excludedMonthTxs = monthTxs.filter { it.isExcludedFromSpend }

        val monthlySpent = activeMonthTxs
            .filter { it.type == TransactionType.DEBIT }
            .sumOf { it.amount }
        val monthlyIncome = activeMonthTxs
            .filter { it.type == TransactionType.CREDIT }
            .sumOf { it.amount }

        val currentYearMonth = YearMonth.now()
        val remainingDaysInMonth = if (filter.selectedMonth == currentYearMonth) {
            (filter.selectedMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
        } else {
            filter.selectedMonth.lengthOfMonth().coerceAtLeast(1)
        }
        val safeDailyBudgetLeft = ((budgetLimit - monthlySpent).coerceAtLeast(0.0)) / remainingDaysInMonth

        // Build real-time accurate account summaries using exact paise arithmetic
        val numberedKeysByBankLower = (sortedAll.map { it.accountKey } + storedAccounts.map { it.accountKey })
            .map { key ->
                val parts = key.split(":", limit = 2)
                parts.getOrNull(0)?.trim()?.lowercase().orEmpty() to parts.getOrNull(1)?.trim().orEmpty()
            }
            .filter { (bank, last4) -> bank.isNotEmpty() && last4.isNotEmpty() }
            .distinct()
            .groupBy({ it.first }, { "${it.first}:${it.second}" })

        val txByAccount = sortedAll.groupBy {
            AccountBalanceCalculator.canonicalizeKey(it.accountKey, numberedKeysByBankLower)
        }
        val accountMap = storedAccounts
            .groupBy { AccountBalanceCalculator.canonicalizeKey(it.accountKey, numberedKeysByBankLower) }
            .mapValues { (_, list) -> list.maxByOrNull { it.balanceTimestamp }!! }
        val hiddenKeysLower = hiddenAccountKeys.map {
            AccountBalanceCalculator.canonicalizeKey(it, numberedKeysByBankLower)
        }.toSet()

        // Detect Credit Card keys from SMS wording/senders so credit limits never mix with bank cash balances
        val creditCardKeys = txByAccount.entries
            .filter { (_, txs) -> txs.any { SmsParser.isCreditCardSms(it.rawSms, it.sender) } }
            .map { it.key }
            .toSet()

        val allAccountKeys = (txByAccount.keys + accountMap.keys)
            .filter { it.isNotBlank() && it != ":" && it !in hiddenKeysLower && it !in creditCardKeys }

        val accountSummaries = allAccountKeys.map { canonicalKey ->
            val accTxs = txByAccount[canonicalKey].orEmpty()
            val stored = accountMap[canonicalKey]
            val bankName = stored?.bankName ?: accTxs.firstOrNull()?.bankName ?: "Bank"
            val last4 = stored?.accountLast4 ?: accTxs.firstOrNull()?.accountLast4
            val resolvedKey = stored?.accountKey ?: accTxs.firstOrNull()?.accountKey ?: canonicalKey

            val calc = AccountBalanceCalculator.compute(storedAccount = stored, accountTransactions = accTxs)

            val accMonthTxs = accTxs.filter { it.timestamp in monthStart until monthEnd && !it.isExcludedFromSpend }
            val accMonthSpent = accMonthTxs.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
            val accMonthCredit = accMonthTxs.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
            val lastUpdated = maxOf(accTxs.maxOfOrNull { it.timestamp } ?: 0L, calc.baseTimestamp)

            AccountSummary(
                accountKey = resolvedKey,
                bankName = bankName,
                accountLast4 = last4,
                currentBalance = calc.liveBalance,
                monthlySpent = accMonthSpent,
                monthlyCredit = accMonthCredit,
                lastUpdatedTimestamp = lastUpdated,
                lastBalanceTimestamp = calc.baseTimestamp,
                isManualBalance = calc.isManualBase,
                deltaTxCount = calc.deltaTxCount,
                transactionCount = accTxs.size,
                baseBalance = calc.baseBalance,
                deltaDebit = calc.deltaDebit,
                deltaCredit = calc.deltaCredit
            )
        }.sortedWith(
            compareByDescending<AccountSummary> { it.monthlySpent }
                .thenByDescending { it.lastUpdatedTimestamp }
        )

        val knownBalances = accountSummaries.mapNotNull { it.currentBalance }
        val totalAccountBalance = if (knownBalances.isNotEmpty()) knownBalances.sum() else null

        val creditCards = creditCardKeys
            .filter { it.isNotBlank() && it != ":" && it !in hiddenKeysLower }
            .map { canonicalKey ->
                val cardTxs = txByAccount[canonicalKey].orEmpty()
                val stored = accountMap[canonicalKey]
                val bankName = stored?.bankName ?: cardTxs.firstOrNull()?.bankName ?: "Card"
                val last4 = stored?.accountLast4 ?: cardTxs.firstOrNull()?.accountLast4
                val resolvedKey = stored?.accountKey ?: cardTxs.firstOrNull()?.accountKey ?: canonicalKey

                val calc = AccountBalanceCalculator.compute(storedAccount = stored, accountTransactions = cardTxs)
                val cardMonthTxs = cardTxs.filter { it.timestamp in monthStart until monthEnd && !it.isExcludedFromSpend }
                val cardMonthDebit = cardMonthTxs.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
                val cardMonthCredit = cardMonthTxs.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
                val lastUpdated = maxOf(cardTxs.maxOfOrNull { it.timestamp } ?: 0L, calc.baseTimestamp)

                CreditCardSummary(
                    accountKey = resolvedKey,
                    bankName = bankName,
                    cardLast4 = last4,
                    availableLimit = calc.liveBalance,
                    monthlyDebit = cardMonthDebit,
                    monthlyCredit = cardMonthCredit,
                    totalTxCount = cardTxs.size,
                    lastUpdatedTimestamp = lastUpdated
                )
            }
            .sortedWith(
                compareByDescending<CreditCardSummary> { it.monthlyDebit }
                    .thenByDescending { it.lastUpdatedTimestamp }
            )

        val creditCardTransactions = creditCardKeys
            .filter { it !in hiddenKeysLower }
            .flatMap { txByAccount[it].orEmpty() }
            .sortedWith(compareByDescending<TransactionEntity> { it.timestamp }.thenByDescending { it.id })

        val cardMonthActive = creditCardTransactions.filter {
            it.timestamp in monthStart until monthEnd && !it.isExcludedFromSpend
        }
        val creditCardMonthlyDebit = cardMonthActive.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
        val creditCardMonthlyCredit = cardMonthActive.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
        val knownLimits = creditCards.mapNotNull { it.availableLimit }
        val creditCardTotalAvlLimit = if (knownLimits.isNotEmpty()) knownLimits.sum() else null

        val categoryBreakdown = if (monthlySpent > 0.0) {
            activeMonthTxs
                .filter { it.type == TransactionType.DEBIT }
                .groupBy { it.categoryGroupKey() }
                .map { (key, list) ->
                    val sample = list.first()
                    val sum = list.sumOf { it.amount }
                    val customName = sample.customCategoryName?.takeIf { it.isNotBlank() }
                    val resolvedColor = resolveCategoryColor(sample.category, customName, customCategories)
                    CategorySpend(
                        key = key,
                        category = sample.category,
                        customCategoryName = customName,
                        displayName = customName ?: sample.category.displayName,
                        colorArgb = if (customName != null) resolvedColor.toArgb().toLong() else null,
                        amount = sum,
                        percentage = ((sum / monthlySpent) * 100.0).toFloat(),
                        count = list.size
                    )
                }
                .sortedByDescending { it.amount }
        } else {
            emptyList()
        }

        MainUiState(
            allTransactions = sortedAll,
            customCategories = customCategories,
            accountSummaries = accountSummaries,
            totalAccountBalance = totalAccountBalance,
            creditCards = creditCards,
            creditCardTransactions = creditCardTransactions,
            creditCardMonthlyDebit = creditCardMonthlyDebit,
            creditCardMonthlyCredit = creditCardMonthlyCredit,
            creditCardTotalAvlLimit = creditCardTotalAvlLimit,
            recentTransactions = sortedAll.take(6),
            filteredTransactions = filtered,
            groupedDayTransactions = groupedDays,
            searchQuery = filter.searchQuery,
            typeFilter = filter.typeFilter,
            dateScope = filter.dateScope,
            categoryFilter = filter.categoryFilter,
            selectedMonth = filter.selectedMonth,
            monthlyBudgetLimit = budgetLimit,
            monthlySpent = monthlySpent,
            monthlyIncome = monthlyIncome,
            monthlyExcludedCount = excludedMonthTxs.size,
            monthlyExcludedAmount = excludedMonthTxs.sumOf { it.amount },
            todaySpent = todaySpent,
            todayIncome = todayIncome,
            todayCount = todayTxs.size,
            yesterdaySpent = yesterdaySpent,
            safeDailyBudgetLeft = safeDailyBudgetLeft,
            dailySpendLast7Days = dailySpendLast7Days,
            categoryBreakdown = categoryBreakdown,
            isSyncing = isSyncing,
            statusMessage = statusMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.removeLegacySampleData()
            repository.cleanupNonBankReceiptTransactions()
            repository.reconcileSmsTransactions()
        }
    }

    fun onSearchQueryChange(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun onTypeFilterChange(typeFilter: TypeFilter) {
        filterState.update { it.copy(typeFilter = typeFilter) }
    }

    fun onDateScopeChange(dateScope: DateScopeFilter) {
        filterState.update { it.copy(dateScope = dateScope) }
    }

    fun onCategoryFilterToggle(category: TransactionCategory) {
        filterState.update {
            it.copy(categoryFilter = if (it.categoryFilter == category) null else category)
        }
    }

    fun clearFilters() {
        filterState.update {
            it.copy(
                searchQuery = "",
                typeFilter = TypeFilter.ALL,
                dateScope = DateScopeFilter.ALL,
                categoryFilter = null
            )
        }
    }

    fun shiftMonth(offset: Long) {
        filterState.update { it.copy(selectedMonth = it.selectedMonth.plusMonths(offset)) }
    }

    fun setMonthlyBudget(limit: Double) {
        viewModelScope.launch {
            repository.setMonthlyBudgetLimit(limit)
            syncState.update { it.first to "Monthly budget updated to ${FormatUtils.formatCurrency(limit, false)}" }
        }
    }

    fun setManualAccountBalance(bankName: String, accountLast4: String?, newBalance: Double) {
        viewModelScope.launch {
            repository.updateAccountBalance(bankName, accountLast4, newBalance)
            val label = if (!accountLast4.isNullOrBlank()) "$bankName ••$accountLast4" else bankName
            syncState.update { it.first to "Updated $label balance to ${FormatUtils.formatCurrency(newBalance, false)}" }
        }
    }

    fun addAccount(bankName: String, accountLast4: String?, initialBalance: Double?) {
        viewModelScope.launch {
            val cleanBank = bankName.trim()
            if (cleanBank.isEmpty()) return@launch
            val cleanLast4 = accountLast4?.trim()?.takeIf { it.isNotEmpty() }
            repository.addOrUpdateAccount(
                bankName = cleanBank,
                accountLast4 = cleanLast4,
                initialBalance = initialBalance
            )
            val label = if (!cleanLast4.isNullOrBlank()) "$cleanBank ••$cleanLast4" else cleanBank
            syncState.update { it.first to "Added account $label" }
        }
    }

    fun deleteAccount(account: AccountSummary, deleteTransactions: Boolean) {
        viewModelScope.launch {
            repository.deleteAccount(
                accountKey = account.accountKey,
                bankName = account.bankName,
                accountLast4 = account.accountLast4,
                deleteTransactions = deleteTransactions
            )
            val msg = if (deleteTransactions && account.transactionCount > 0) {
                "Deleted ${account.displayTitle} & its transactions"
            } else {
                "Removed account ${account.displayTitle}"
            }
            syncState.update { it.first to msg }
        }
    }

    fun addCustomCategory(name: String, colorHex: Long) {
        viewModelScope.launch {
            val id = repository.addCustomCategory(name, colorHex)
            if (id > 0L) {
                syncState.update { it.first to "Added category \"$name\"" }
            }
        }
    }

    fun deleteCustomCategory(category: CustomCategoryEntity) {
        viewModelScope.launch {
            repository.deleteCustomCategory(category)
            syncState.update { it.first to "Removed category \"${category.name}\"" }
        }
    }

    fun addCashTransaction(
        amount: Double,
        type: TransactionType,
        merchant: String,
        category: TransactionCategory,
        customCategoryName: String?,
        note: String,
        context: Context? = null
    ) {
        val appContext = context?.applicationContext
        viewModelScope.launch {
            val entity = TransactionEntity(
                amount = amount,
                type = type,
                merchant = merchant.trim().ifBlank { if (type == TransactionType.CREDIT) "Cash Received" else "Cash Expense" },
                bankName = "Cash",
                accountLast4 = null,
                category = category,
                customCategoryName = customCategoryName,
                timestamp = System.currentTimeMillis(),
                rawSms = null,
                sender = null,
                note = note.trim(),
                isExcludedFromSpend = false,
                smsHash = null,
                isManual = true
            )
            val newId = repository.insert(entity)
            if (newId > 0L && appContext != null) {
                NotificationHelper.showTransactionNotification(
                    context = appContext,
                    transaction = entity.copy(id = newId),
                    liveBalance = null
                )
            }
            syncState.update { it.first to "Added Cash transaction" }
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.update(transaction)
            syncState.update { it.first to "Transaction updated" }
        }
    }

    fun bulkUpdateCategory(
        ids: List<Long>,
        category: TransactionCategory,
        customCategoryName: String?,
        displayCategoryName: String
    ) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val updatedCount = repository.bulkUpdateCategory(
                ids = ids,
                category = category,
                customCategoryName = customCategoryName
            )
            if (updatedCount > 0) {
                val noun = if (updatedCount == 1) "transaction" else "transactions"
                syncState.update { it.first to "Updated $updatedCount $noun to $displayCategoryName" }
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.delete(transaction)
            syncState.update { it.first to "Transaction deleted" }
        }
    }

    fun syncSmsInbox(context: Context, silentIfNoNew: Boolean = false) {
        if (syncState.value.first) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            syncState.update { true to null }
            val imported = repository.syncFromSmsInbox(appContext)
            if (imported > 0 && !silentIfNoNew) {
                NotificationHelper.showSyncSummaryNotification(appContext, imported)
            }
            val msg = when {
                imported > 0 -> "Imported $imported new transaction${if (imported == 1) "" else "s"} from SMS"
                !silentIfNoNew -> "Accounts & SMS synced"
                else -> null
            }
            syncState.update { false to msg }
        }
    }

    fun consumeStatusMessage() {
        syncState.update { it.first to null }
    }

    class Factory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
