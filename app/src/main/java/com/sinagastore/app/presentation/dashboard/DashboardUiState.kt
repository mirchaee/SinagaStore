package com.sinagastore.app.presentation.dashboard

data class DashboardUiState(
    val storeName: String = "Sinaga Store",
    val greeting: String = "",
    val currentDate: String = "",
    val todayRevenue: Long = 0L,
    val unrecordedRevenue: Long = 0L,
    val cashBalance: Long? = null,
    val todayIncome: Long = 0L,
    val todayExpense: Long = 0L,
    val totalProducts: Int = 0,
    val trackedProducts: Int = 0,
    val untrackedProducts: Int = 0,
    val lowStockProducts: Int = 0,
    val outOfStockProducts: Int = 0,
    val negativeStockProducts: Int = 0,
    val trackedStockValue: Long = 0L,
    val totalReceivables: Long = 0L,
    val totalPayables: Long = 0L,
    val totalTransactions: Int = 0,
    val uninitializedAccounts: Int = 0,
    val unadjustedInspections: Int = 0,
    val overpayments: Int = 0,
    val revenueConflicts: Int = 0,
    val incompleteRevenueDays: Int = 0,
    val recentTransactions: List<DashboardTransaction> = emptyList(),
    val isStoreInitialized: Boolean = false,
    val isReportComplete: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class DashboardTransaction(
    val id: Long,
    val title: String,
    val description: String,
    val amount: Long,
    val time: String,
    val type: DashboardTransactionType
)

enum class DashboardTransactionType {
    SALE,
    PURCHASE,
    EXPENSE,
    INCOME,
    RECEIVABLE_PAYMENT,
    PAYABLE_PAYMENT,
    CAPITAL,
    PERSONAL_WITHDRAWAL,
    SALE_RETURN,
    PURCHASE_RETURN,
    ADJUSTMENT
}

enum class DashboardAction {
    SALE,
    PURCHASE,
    EXPENSE,
    PERSONAL_WITHDRAWAL,
    INVENTORY,
    RECEIVABLE,
    PAYABLE,
    TRANSACTION_HISTORY,
    REPORT
}