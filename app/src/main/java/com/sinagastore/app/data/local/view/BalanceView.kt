package com.sinagastore.app.data.local.view

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

@DatabaseView(
    viewName = "balances",
    value = """
        SELECT
            a.id AS id,
            a.name AS name,
            a.opening + COALESCE(
                SUM(c.delta),
                0
            ) AS balance
        FROM account AS a
        LEFT JOIN cash_move AS c
            ON c.account_id = a.id
            AND c.at_ms > a.opened_ms
        GROUP BY a.id, a.name, a.opening
    """
)
data class BalanceView(
    @ColumnInfo(name = "id")
    val id: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "balance")
    val balance: Long?
)