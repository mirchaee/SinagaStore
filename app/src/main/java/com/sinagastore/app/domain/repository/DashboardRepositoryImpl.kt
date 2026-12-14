package com.sinagastore.app.data.repository

import com.sinagastore.app.data.local.dao.CashMoveDao
import com.sinagastore.app.data.local.dao.DashboardDao
import com.sinagastore.app.data.local.dao.DocumentDao
import com.sinagastore.app.data.local.dao.ReportDao
import com.sinagastore.app.data.local.dao.StoreDao
import com.sinagastore.app.data.local.entity.CashMoveEntity
import com.sinagastore.app.data.local.entity.DocumentEntity
import com.sinagastore.app.data.local.entity.DocumentKind
import com.sinagastore.app.domain.repository.DashboardAlertData
import com.sinagastore.app.domain.repository.DashboardData
import com.sinagastore.app.domain.repository.DashboardInventoryData
import com.sinagastore.app.domain.repository.DashboardRepository
import com.sinagastore.app.domain.repository.DashboardStoreProfile
import com.sinagastore.app.domain.repository.DashboardTransactionData
import com.sinagastore.app.domain.repository.DashboardTransactionKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DashboardRepositoryImpl @Inject constructor(
    private val dashboardDao: DashboardDao,
    private val storeDao: StoreDao,
    private val documentDao: DocumentDao,
    private val cashMoveDao: CashMoveDao,
    private val reportDao: ReportDao
) : DashboardRepository {

    override fun observeStoreProfile(): Flow<DashboardStoreProfile?> {
        return storeDao.observeStore()
            .map { store ->
                store?.let {
                    DashboardStoreProfile(
                        name = it.name,
                        startDay = it.startDay,
                        zone = it.zone
                    )
                }
            }
            .distinctUntilChanged()
    }

    override fun observeDashboard(
        day: String
    ): Flow<DashboardData> {
        return dashboardDao.observeDashboardSummary(day)
            .map { summary ->
                DashboardData(
                    todayRevenue = summary.revenue ?: 0L,
                    unrecordedRevenue = summary.unitemized ?: 0L,
                    cashBalance = summary.cashBalance,
                    todayIncome = summary.income,
                    todayExpense = summary.outflow,
                    totalProducts = summary.products.toInt(),
                    lowStockProducts = summary.lowStock.toInt(),
                    totalReceivables = summary.receivables,
                    totalPayables = summary.payables,
                    totalTransactions = summary.salesCount.toInt()
                )
            }
            .distinctUntilChanged()
    }

    override fun observeRecentTransactions(
        limit: Int
    ): Flow<List<DashboardTransactionData>> {
        require(limit > 0)

        return cashMoveDao.observeRecentCashMoves(limit)
            .map { movements ->
                movements.map { movement ->
                    val document = documentDao.getDocumentById(
                        movement.docId
                    )

                    mapTransaction(
                        movement = movement,
                        document = document
                    )
                }
            }
            .distinctUntilChanged()
    }

    override fun observeInventorySummary(): Flow<DashboardInventoryData> {
        return dashboardDao.observeInventorySummary()
            .map { inventory ->
                DashboardInventoryData(
                    totalProducts = inventory.totalProducts.toInt(),
                    trackedProducts = inventory.trackedProducts.toInt(),
                    untrackedProducts = inventory.untrackedProducts.toInt(),
                    outOfStock = inventory.outOfStock.toInt(),
                    lowStock = inventory.lowStock.toInt(),
                    negativeStock = inventory.negativeStock.toInt(),
                    trackedStockValue = inventory.trackedStockValue
                )
            }
            .distinctUntilChanged()
    }

    override fun observeAlerts(): Flow<DashboardAlertData> {
        return dashboardDao.observeDashboardAlerts()
            .map { alerts ->
                DashboardAlertData(
                    uninitializedAccounts =
                        alerts.uninitializedAccounts.toInt(),
                    unadjustedInspections =
                        alerts.unadjustedInspections.toInt(),
                    overpayments =
                        alerts.overpayments.toInt(),
                    revenueConflicts =
                        alerts.revenueConflicts.toInt(),
                    incompleteRevenueDays =
                        alerts.incompleteRevenueDays.toInt()
                )
            }
            .distinctUntilChanged()
    }

    override fun observeReportComplete(
        day: String
    ): Flow<Boolean> {
        return combine(
            reportDao.observeProfitReport(day, day),
            dashboardDao.observeInventorySummary(),
            dashboardDao.observeDashboardSummary(day)
        ) { report, inventory, summary ->
            report.isComplete &&
                    inventory.untrackedProducts == 0L &&
                    inventory.negativeStock == 0L &&
                    summary.revenue != null
        }.distinctUntilChanged()
    }

    private fun mapTransaction(
        movement: CashMoveEntity,
        document: DocumentEntity?
    ): DashboardTransactionData {

        val type = when (document?.kind) {
            DocumentKind.SALE,
            DocumentKind.RECAP -> {
                if (movement.atMs > document.atMs &&
                    movement.day != document.day
                ) {
                    DashboardTransactionKind.RECEIVABLE_PAYMENT
                } else {
                    DashboardTransactionKind.SALE
                }
            }

            DocumentKind.DAILY ->
                DashboardTransactionKind.SALE

            DocumentKind.BUY -> {
                if (movement.atMs > document.atMs &&
                    movement.day != document.day
                ) {
                    DashboardTransactionKind.PAYABLE_PAYMENT
                } else {
                    DashboardTransactionKind.PURCHASE
                }
            }

            DocumentKind.EXPENSE ->
                DashboardTransactionKind.EXPENSE

            DocumentKind.CAPITAL ->
                DashboardTransactionKind.CAPITAL

            DocumentKind.DRAW ->
                DashboardTransactionKind.PERSONAL_WITHDRAWAL

            DocumentKind.SALE_RETURN ->
                DashboardTransactionKind.SALE_RETURN

            DocumentKind.BUY_RETURN ->
                DashboardTransactionKind.PURCHASE_RETURN

            DocumentKind.ADJUST ->
                DashboardTransactionKind.ADJUSTMENT

            DocumentKind.OPEN,
            null -> {
                if (movement.delta > 0L) {
                    DashboardTransactionKind.INCOME
                } else {
                    DashboardTransactionKind.EXPENSE
                }
            }
        }

        val title = when (type) {
            DashboardTransactionKind.SALE ->
                "Penjualan"

            DashboardTransactionKind.PURCHASE ->
                "Pembelian Barang"

            DashboardTransactionKind.EXPENSE ->
                "Pengeluaran"

            DashboardTransactionKind.INCOME ->
                "Pemasukan"

            DashboardTransactionKind.RECEIVABLE_PAYMENT ->
                "Pembayaran Piutang"

            DashboardTransactionKind.PAYABLE_PAYMENT ->
                "Pembayaran Utang"

            DashboardTransactionKind.CAPITAL ->
                "Setoran Modal"

            DashboardTransactionKind.PERSONAL_WITHDRAWAL ->
                "Pengambilan Pribadi"

            DashboardTransactionKind.SALE_RETURN ->
                "Retur Penjualan"

            DashboardTransactionKind.PURCHASE_RETURN ->
                "Retur Pembelian"

            DashboardTransactionKind.ADJUSTMENT ->
                "Penyesuaian Kas"
        }

        val description = movement.note
            ?.takeIf { it.isNotBlank() }
            ?: document?.label?.takeIf { it.isNotBlank() }
            ?: document?.note?.takeIf { it.isNotBlank() }
            ?: "Transaksi #${movement.docId}"

        return DashboardTransactionData(
            id = movement.id,
            title = title,
            description = description,
            amount = movement.delta,
            timestamp = movement.atMs,
            type = type
        )
    }
}