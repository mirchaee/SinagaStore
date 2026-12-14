package com.sinagastore.app.data.local.view

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

@DatabaseView(
    viewName = "revenue",
    value = """
        WITH totals AS (
            SELECT
                day,
                SUM(
                    CASE
                        WHEN kind = 'SALE_RETURN' THEN -amount
                        WHEN kind = 'DAILY' THEN 0
                        ELSE amount
                    END
                ) AS detailed,
                MAX(
                    CASE
                        WHEN kind = 'DAILY' THEN amount
                    END
                ) AS confirmed
            FROM document
            WHERE kind IN (
                'SALE',
                'RECAP',
                'SALE_RETURN',
                'DAILY'
            )
            GROUP BY day
        )
        SELECT
            day,
            detailed,
            confirmed,
            COALESCE(confirmed, detailed) - detailed AS unitemized,
            COALESCE(confirmed, detailed) AS net
        FROM totals
    """
)
data class RevenueView(
    @ColumnInfo(name = "day")
    val day: String,

    @ColumnInfo(name = "detailed")
    val detailed: Long,

    @ColumnInfo(name = "confirmed")
    val confirmed: Long?,

    @ColumnInfo(name = "unitemized")
    val unitemized: Long,

    @ColumnInfo(name = "net")
    val net: Long
)