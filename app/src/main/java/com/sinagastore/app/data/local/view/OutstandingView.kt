package com.sinagastore.app.data.local.view

import androidx.room.ColumnInfo
import androidx.room.DatabaseView
import com.sinagastore.app.data.local.entity.DocumentKind

@DatabaseView(
    viewName = "outstanding",
    value = """
        WITH events AS (
            SELECT
                id AS root,
                id,
                amount AS bill
            FROM document
            WHERE kind IN (
                'SALE',
                'RECAP',
                'BUY'
            )

            UNION ALL

            SELECT
                origin_id AS root,
                id,
                -amount AS bill
            FROM document
            WHERE kind IN (
                'SALE_RETURN',
                'BUY_RETURN'
            )
        ),
        paid AS (
            SELECT
                doc_id,
                SUM(delta) AS delta
            FROM cash_move
            GROUP BY doc_id
        )
        SELECT
            d.id AS id,
            d.kind AS kind,
            d.party_id AS party_id,
            SUM(e.bill) -
            (
                CASE
                    WHEN d.kind = 'BUY' THEN -1
                    ELSE 1
                END
            ) * SUM(
                COALESCE(p.delta, 0)
            ) AS remaining
        FROM events AS e
        INNER JOIN document AS d
            ON d.id = e.root
        LEFT JOIN paid AS p
            ON p.doc_id = e.id
        GROUP BY
            d.id,
            d.kind,
            d.party_id
    """
)
data class OutstandingView(
    @ColumnInfo(name = "id")
    val id: Long,

    @ColumnInfo(name = "kind")
    val kind: DocumentKind,

    @ColumnInfo(name = "party_id")
    val partyId: Long?,

    @ColumnInfo(name = "remaining")
    val remaining: Long
)