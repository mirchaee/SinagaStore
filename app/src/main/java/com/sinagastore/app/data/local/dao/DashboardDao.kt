package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.sinagastore.app.data.local.entity.DocumentEntity
import com.sinagastore.app.data.local.view.RevenueView
import kotlinx.coroutines.flow.Flow

@Dao
interface DashboardDao {

    @Query(
        """
        SELECT *
        FROM revenue
        WHERE day = :day
        LIMIT 1
        """
    )
    fun observeTodayRevenue(
        day: String
    ): Flow<RevenueView?>

    @Query(
        """
        SELECT
            (
                SELECT net
                FROM revenue
                WHERE day = :day
            ) AS revenue,

            (
                SELECT unitemized
                FROM revenue
                WHERE day = :day
            ) AS unitemized,

            (
                SELECT
                    CASE
                        WHEN COUNT(*) = COUNT(balance)
                            THEN SUM(balance)
                        ELSE NULL
                    END
                FROM balances
            ) AS cashBalance,

            (
                SELECT COUNT(*)
                FROM document
                WHERE day = :day
                AND kind IN ('SALE', 'RECAP')
            ) AS salesCount,

            (
                SELECT COUNT(*)
                FROM product
                WHERE archived = 0
            ) AS products,

            (
                SELECT COUNT(*)
                FROM inventory AS v
                INNER JOIN product AS p
                    ON p.id = v.id
                WHERE p.archived = 0
                AND v.qty > 0
                AND v.qty <= p.min_qty
            ) AS lowStock,

            (
                SELECT COALESCE(SUM(remaining), 0)
                FROM outstanding
                WHERE kind IN ('SALE', 'RECAP')
                AND remaining > 0
            ) AS receivables,

            (
                SELECT COALESCE(SUM(remaining), 0)
                FROM outstanding
                WHERE kind = 'BUY'
                AND remaining > 0
            ) AS payables,

            COALESCE(SUM(
                CASE
                    WHEN delta > 0 THEN delta
                    ELSE 0
                END
            ), 0) AS income,

            COALESCE(SUM(
                CASE
                    WHEN delta < 0 THEN -delta
                    ELSE 0
                END
            ), 0) AS outflow

        FROM cash_move
        WHERE day = :day
        """
    )
    fun observeDashboardSummary(
        day: String
    ): Flow<DashboardSummary>

    @Query(
        """
        SELECT *
        FROM document
        WHERE kind NOT IN ('OPEN', 'ADJUST')
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentTransactions(
        limit: Int = 5
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE day = :day
        AND kind NOT IN ('OPEN', 'ADJUST')
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeTodayTransactions(
        day: String,
        limit: Int = 5
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT
            COUNT(*) AS totalProducts,

            COUNT(
                CASE
                    WHEN v.started_ms IS NOT NULL
                        THEN 1
                END
            ) AS trackedProducts,

            COUNT(
                CASE
                    WHEN v.started_ms IS NULL
                        THEN 1
                END
            ) AS untrackedProducts,

            COUNT(
                CASE
                    WHEN v.qty = 0
                        THEN 1
                END
            ) AS outOfStock,

            COUNT(
                CASE
                    WHEN v.qty > 0
                    AND v.qty <= p.min_qty
                        THEN 1
                END
            ) AS lowStock,

            COUNT(
                CASE
                    WHEN v.qty < 0
                        THEN 1
                END
            ) AS negativeStock,

            COALESCE(
                SUM(v.stock_value),
                0
            ) AS trackedStockValue

        FROM product AS p
        LEFT JOIN inventory AS v
            ON v.id = p.id
        WHERE p.archived = 0
        """
    )
    fun observeInventorySummary(): Flow<InventorySummary>

    @Query(
        """
        SELECT
            (
                SELECT COUNT(*)
                FROM account
                WHERE opening IS NULL
            ) AS uninitializedAccounts,

            (
                SELECT COUNT(*)
                FROM inspection
                WHERE expected != counted
                AND adjustment_id IS NULL
            ) AS unadjustedInspections,

            (
                SELECT COUNT(*)
                FROM outstanding
                WHERE remaining < 0
            ) AS overpayments,

            (
                SELECT COUNT(*)
                FROM revenue
                WHERE unitemized < 0
            ) AS revenueConflicts,

            (
                SELECT COUNT(*)
                FROM revenue
                WHERE unitemized > 0
            ) AS incompleteRevenueDays
        """
    )
    fun observeDashboardAlerts(): Flow<DashboardAlerts>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day = :day
        AND kind = 'EXPENSE'
        """
    )
    fun observeTodayOperationalExpenses(
        day: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day = :day
        AND kind = 'DRAW'
        """
    )
    fun observeTodayPersonalWithdrawals(
        day: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day = :day
        AND kind = 'CAPITAL'
        """
    )
    fun observeTodayCapital(
        day: String
    ): Flow<Long>
}

data class DashboardSummary(
    val revenue: Long?,
    val unitemized: Long?,
    val cashBalance: Long?,
    val salesCount: Long,
    val products: Long,
    val lowStock: Long,
    val receivables: Long,
    val payables: Long,
    val income: Long,
    val outflow: Long
)

data class InventorySummary(
    val totalProducts: Long,
    val trackedProducts: Long,
    val untrackedProducts: Long,
    val outOfStock: Long,
    val lowStock: Long,
    val negativeStock: Long,
    val trackedStockValue: Long
)

data class DashboardAlerts(
    val uninitializedAccounts: Long,
    val unadjustedInspections: Long,
    val overpayments: Long,
    val revenueConflicts: Long,
    val incompleteRevenueDays: Long
)