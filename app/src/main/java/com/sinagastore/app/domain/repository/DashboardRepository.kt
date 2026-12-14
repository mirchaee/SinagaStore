package com.sinagastore.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface DashboardRepository {

    fun observeStoreProfile(): Flow<DashboardStoreProfile?>

    fun observeDashboard(
        day: String
    ): Flow<DashboardData>

    fun observeRecentTransactions(
        limit: Int = 5
    ): Flow<List<DashboardTransactionData>>

    fun observeInventorySummary(): Flow<DashboardInventoryData>

    fun observeAlerts(): Flow<DashboardAlertData>

    fun observeReportComplete(
        day: String
    ): Flow<Boolean>
}

data class DashboardStoreProfile(
    val name: String,
    val startDay: String,
    val zone: String
)

data class DashboardData(
    val todayRevenue: Long,
    val unrecordedRevenue: Long,
    val cashBalance: Long?,
    val todayIncome: Long,
    val todayExpense: Long,
    val totalProducts: Int,
    val lowStockProducts: Int,
    val totalReceivables: Long,
    val totalPayables: Long,
    val totalTransactions: Int
)

data class DashboardTransactionData(
    val id: Long,
    val title: String,
    val description: String,
    val amount: Long,
    val timestamp: Long,
    val type: DashboardTransactionKind
)

enum class DashboardTransactionKind {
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

data class DashboardInventoryData(
    val totalProducts: Int,
    val trackedProducts: Int,
    val untrackedProducts: Int,
    val outOfStock: Int,
    val lowStock: Int,
    val negativeStock: Int,
    val trackedStockValue: Long
)

data class DashboardAlertData(
    val uninitializedAccounts: Int,
    val unadjustedInspections: Int,
    val overpayments: Int,
    val revenueConflicts: Int,
    val incompleteRevenueDays: Int
)