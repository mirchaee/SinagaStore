package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.sinagastore.app.data.local.view.RevenueView
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {

    @Query(
        """
        SELECT *
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        ORDER BY day ASC
        """
    )
    fun observeRevenueByPeriod(
        startDay: String,
        endDay: String
    ): Flow<List<RevenueView>>

    @Query(
        """
        SELECT *
        FROM revenue
        WHERE day = :day
        LIMIT 1
        """
    )
    suspend fun getRevenueByDay(
        day: String
    ): RevenueView?

    @Query(
        """
        SELECT *
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        ORDER BY day ASC
        """
    )
    suspend fun getRevenueForExport(
        startDay: String,
        endDay: String
    ): List<RevenueView>

    @Query(
        """
        SELECT COALESCE(SUM(net), 0)
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        """
    )
    fun observeTotalRevenue(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(detailed), 0)
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        """
    )
    fun observeDetailedRevenue(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(unitemized), 0)
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        AND unitemized > 0
        """
    )
    fun observeUnitemizedRevenue(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT *
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        AND unitemized != 0
        ORDER BY day DESC
        """
    )
    fun observeIncompleteRevenueDays(
        startDay: String,
        endDay: String
    ): Flow<List<RevenueView>>

    @Query(
        """
        SELECT
            SUBSTR(day, 1, 7) AS period,
            COALESCE(SUM(net), 0) AS total
        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        GROUP BY SUBSTR(day, 1, 7)
        ORDER BY period ASC
        """
    )
    fun observeMonthlyRevenue(
        startDay: String,
        endDay: String
    ): Flow<List<PeriodTotal>>

    @Query(
        """
        SELECT
            SUBSTR(day, 1, 4) AS period,
            COALESCE(SUM(net), 0) AS total
        FROM revenue
        GROUP BY SUBSTR(day, 1, 4)
        ORDER BY period ASC
        """
    )
    fun observeYearlyRevenue(): Flow<List<PeriodTotal>>

    @Query(
        """
        SELECT COALESCE(SUM(
            CASE
                WHEN kind = 'BUY_RETURN' THEN -amount
                ELSE amount
            END
        ), 0)
        FROM document
        WHERE kind IN ('BUY', 'BUY_RETURN')
        AND day BETWEEN :startDay AND :endDay
        """
    )
    fun observeNetPurchases(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT
            COALESCE(label, 'Lainnya') AS category,
            SUM(amount) AS total
        FROM document
        WHERE kind = 'EXPENSE'
        AND day BETWEEN :startDay AND :endDay
        GROUP BY COALESCE(label, 'Lainnya')
        ORDER BY total DESC
        """
    )
    fun observeExpenseByCategory(
        startDay: String,
        endDay: String
    ): Flow<List<ExpenseCategoryTotal>>

    @Query(
        """
        SELECT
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
            ), 0) AS outflow,

            COALESCE(SUM(delta), 0) AS netCashFlow

        FROM cash_move
        WHERE day BETWEEN :startDay AND :endDay
        """
    )
    fun observeCashFlowReport(
        startDay: String,
        endDay: String
    ): Flow<CashFlowReport>

    @Query(
        """
        SELECT
            COALESCE(SUM(net), 0) AS revenue,

            COALESCE(SUM(
                CASE
                    WHEN unitemized > 0 THEN unitemized
                    ELSE 0
                END
            ), 0) AS unitemized,

            COUNT(
                CASE
                    WHEN unitemized < 0 THEN 1
                END
            ) AS conflictDays,

            (
                SELECT COALESCE(SUM(amount), 0)
                FROM document
                WHERE kind = 'EXPENSE'
                AND day BETWEEN :startDay AND :endDay
            ) AS expenses,

            (
                SELECT
                    CASE
                        WHEN COUNT(*) != COUNT(i.cost_total)
                            THEN NULL
                        ELSE COALESCE(
                            SUM(
                                CASE
                                    WHEN d.kind = 'SALE_RETURN'
                                        THEN -i.cost_total
                                    ELSE i.cost_total
                                END
                            ),
                            0
                        )
                    END
                FROM document AS d
                LEFT JOIN item AS i
                    ON i.doc_id = d.id
                WHERE d.kind IN (
                    'SALE',
                    'RECAP',
                    'SALE_RETURN'
                )
                AND d.day BETWEEN :startDay AND :endDay
            ) AS detailedCost

        FROM revenue
        WHERE day BETWEEN :startDay AND :endDay
        """
    )
    fun observeProfitReport(
        startDay: String,
        endDay: String
    ): Flow<ProfitReport>

    @Query(
        """
        SELECT
            pr.id AS productId,
            pr.name AS productName,
            pr.variant AS variant,
            u.name AS unitName,

            SUM(
                CASE
                    WHEN d.kind = 'SALE_RETURN'
                        THEN -(i.qty * i.factor)
                    ELSE i.qty * i.factor
                END
            ) AS totalQuantity,

            SUM(
                CASE
                    WHEN d.kind = 'SALE_RETURN'
                        THEN -(i.qty * i.actual_price)
                    ELSE i.qty * i.actual_price
                END
            ) AS totalRevenue

        FROM item AS i
        INNER JOIN document AS d
            ON d.id = i.doc_id
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN product AS pr
            ON pr.id = p.product_id
        INNER JOIN unit AS u
            ON u.id = pr.base_unit_id

        WHERE d.kind IN (
            'SALE',
            'RECAP',
            'SALE_RETURN'
        )
        AND d.day BETWEEN :startDay AND :endDay

        GROUP BY
            pr.id,
            pr.name,
            pr.variant,
            u.name

        ORDER BY totalRevenue DESC
        LIMIT :limit
        """
    )
    fun observeTopSellingProducts(
        startDay: String,
        endDay: String,
        limit: Int = 10
    ): Flow<List<ProductSalesReport>>
}

data class PeriodTotal(
    val period: String,
    val total: Long
)

data class ExpenseCategoryTotal(
    val category: String,
    val total: Long
)

data class CashFlowReport(
    val income: Long,
    val outflow: Long,
    val netCashFlow: Long
)

data class ProfitReport(
    val revenue: Long,
    val unitemized: Long,
    val conflictDays: Long,
    val expenses: Long,
    val detailedCost: Long?
) {
    val isComplete: Boolean
        get() = unitemized == 0L &&
                conflictDays == 0L &&
                detailedCost != null

    val grossProfit: Long?
        get() = if (isComplete) {
            detailedCost?.let { revenue - it }
        } else {
            null
        }

    val operatingProfit: Long?
        get() = grossProfit?.minus(expenses)
}

data class ProductSalesReport(
    val productId: Long,
    val productName: String,
    val variant: String?,
    val unitName: String,
    val totalQuantity: Long,
    val totalRevenue: Long
)