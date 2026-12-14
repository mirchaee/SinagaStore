package com.sinagastore.app.data.local.view

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

@DatabaseView(
    viewName = "inventory",
    value = """
        WITH moves AS (
            SELECT
                p.product_id AS product_id,
                d.at_ms AS at_ms,
                d.kind AS kind,
                m.delta_qty AS delta_qty,
                m.delta_value AS delta_value
            FROM stock_move AS m
            INNER JOIN item AS i
                ON i.id = m.item_id
            INNER JOIN pack AS p
                ON p.id = i.pack_id
            INNER JOIN document AS d
                ON d.id = i.doc_id
        ),
        opening AS (
            SELECT
                product_id,
                MAX(at_ms) AS started_ms
            FROM moves
            WHERE kind = 'OPEN'
            GROUP BY product_id
        )
        SELECT
            p.id AS id,
            p.name AS name,
            o.started_ms AS started_ms,
            SUM(m.delta_qty) AS qty,
            SUM(m.delta_value) AS stock_value
        FROM product AS p
        LEFT JOIN opening AS o
            ON o.product_id = p.id
        LEFT JOIN moves AS m
            ON m.product_id = p.id
            AND (
                m.at_ms > o.started_ms
                OR (
                    m.at_ms = o.started_ms
                    AND m.kind = 'OPEN'
                )
            )
        GROUP BY
            p.id,
            p.name,
            o.started_ms
    """
)
data class InventoryView(
    @ColumnInfo(name = "id")
    val id: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "started_ms")
    val startedMs: Long?,

    @ColumnInfo(name = "qty")
    val qty: Long?,

    @ColumnInfo(name = "stock_value")
    val stockValue: Long?
)