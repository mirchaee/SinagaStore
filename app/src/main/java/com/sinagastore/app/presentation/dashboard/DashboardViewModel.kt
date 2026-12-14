package com.sinagastore.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.domain.repository.DashboardTransactionData
import com.sinagastore.app.domain.repository.DashboardTransactionKind
import com.sinagastore.app.domain.usecase.DashboardResult
import com.sinagastore.app.domain.usecase.GetDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getDashboardUseCase: GetDashboardUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(isLoading = true)
    )

    val uiState: StateFlow<DashboardUiState> =
        _uiState.asStateFlow()

    private val locale = Locale.forLanguageTag("id-ID")

    private val dateFormatter = DateTimeFormatter.ofPattern(
        "EEEE, d MMMM yyyy",
        locale
    )

    private val timeFormatter = DateTimeFormatter.ofPattern(
        "HH.mm",
        locale
    )

    private val transactionDateFormatter =
        DateTimeFormatter.ofPattern(
            "d MMM, HH.mm",
            locale
        )

    private var dashboardJob: Job? = null

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        dashboardJob?.cancel()

        dashboardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            combine(
                getDashboardUseCase(),
                observeClock()
            ) { result, instant ->
                mapDashboardState(
                    result = result,
                    instant = instant
                )
            }
                .distinctUntilChanged()
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = exception.message
                                ?: "Gagal memuat data dashboard."
                        )
                    }
                }
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    private fun observeClock() = flow {
        while (true) {
            emit(Instant.now())
            delay(60_000L)
        }
    }

    private fun mapDashboardState(
        result: DashboardResult,
        instant: Instant
    ): DashboardUiState {

        val dashboard = result.dashboard
        val inventory = result.inventory
        val alerts = result.alerts

        val currentTime = instant
            .atZone(result.zone)
            .toLocalTime()

        return DashboardUiState(
            storeName = result.profile?.name ?: "Sinaga Store",

            greeting = getGreeting(currentTime),

            currentDate = result.date.format(dateFormatter),

            todayRevenue = dashboard.todayRevenue,

            unrecordedRevenue = dashboard.unrecordedRevenue,

            cashBalance = dashboard.cashBalance,

            todayIncome = dashboard.todayIncome,

            todayExpense = dashboard.todayExpense,

            totalProducts = inventory.totalProducts,

            trackedProducts = inventory.trackedProducts,

            untrackedProducts = inventory.untrackedProducts,

            lowStockProducts = inventory.lowStock,

            outOfStockProducts = inventory.outOfStock,

            negativeStockProducts = inventory.negativeStock,

            trackedStockValue = inventory.trackedStockValue,

            totalReceivables = dashboard.totalReceivables,

            totalPayables = dashboard.totalPayables,

            totalTransactions = dashboard.totalTransactions,

            uninitializedAccounts = alerts.uninitializedAccounts,

            unadjustedInspections = alerts.unadjustedInspections,

            overpayments = alerts.overpayments,

            revenueConflicts = alerts.revenueConflicts,

            incompleteRevenueDays = alerts.incompleteRevenueDays,

            recentTransactions = result.transactions.map {
                mapTransaction(
                    transaction = it,
                    zone = result.zone,
                    currentDate = result.date
                )
            },

            isStoreInitialized = result.profile != null,

            isReportComplete = result.reportComplete &&
                    result.profile != null,

            isLoading = false,

            errorMessage = null
        )
    }

    private fun getGreeting(
        time: LocalTime
    ): String {
        return when (time.hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    private fun mapTransaction(
        transaction: DashboardTransactionData,
        zone: ZoneId,
        currentDate: LocalDate
    ): DashboardTransaction {

        val transactionTime = Instant
            .ofEpochMilli(transaction.timestamp)
            .atZone(zone)

        val formattedTime = if (
            transactionTime.toLocalDate() == currentDate
        ) {
            transactionTime.format(timeFormatter)
        } else {
            transactionTime.format(transactionDateFormatter)
        }

        val type = when (transaction.type) {
            DashboardTransactionKind.SALE ->
                DashboardTransactionType.SALE

            DashboardTransactionKind.PURCHASE ->
                DashboardTransactionType.PURCHASE

            DashboardTransactionKind.EXPENSE ->
                DashboardTransactionType.EXPENSE

            DashboardTransactionKind.INCOME ->
                DashboardTransactionType.INCOME

            DashboardTransactionKind.RECEIVABLE_PAYMENT ->
                DashboardTransactionType.RECEIVABLE_PAYMENT

            DashboardTransactionKind.PAYABLE_PAYMENT ->
                DashboardTransactionType.PAYABLE_PAYMENT

            DashboardTransactionKind.CAPITAL ->
                DashboardTransactionType.CAPITAL

            DashboardTransactionKind.PERSONAL_WITHDRAWAL ->
                DashboardTransactionType.PERSONAL_WITHDRAWAL

            DashboardTransactionKind.SALE_RETURN ->
                DashboardTransactionType.SALE_RETURN

            DashboardTransactionKind.PURCHASE_RETURN ->
                DashboardTransactionType.PURCHASE_RETURN

            DashboardTransactionKind.ADJUSTMENT ->
                DashboardTransactionType.ADJUSTMENT
        }

        val incomeTypes = setOf(
            DashboardTransactionType.SALE,
            DashboardTransactionType.INCOME,
            DashboardTransactionType.RECEIVABLE_PAYMENT,
            DashboardTransactionType.CAPITAL
        )

        val displayType = when {
            transaction.amount > 0L && type !in incomeTypes ->
                DashboardTransactionType.INCOME

            transaction.amount < 0L && type in incomeTypes ->
                DashboardTransactionType.EXPENSE

            else -> type
        }

        return DashboardTransaction(
            id = transaction.id,
            title = transaction.title,
            description = transaction.description,
            amount = abs(transaction.amount),
            time = formattedTime,
            type = displayType
        )
    }
}