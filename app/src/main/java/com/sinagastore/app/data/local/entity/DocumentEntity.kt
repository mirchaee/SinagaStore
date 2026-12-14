package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "document",
    foreignKeys = [
        ForeignKey(
            entity = PartyEntity::class,
            parentColumns = ["id"],
            childColumns = ["party_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["origin_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["request_key"],
            unique = true
        ),
        Index(
            value = ["day", "kind"]
        ),
        Index(
            value = ["party_id"]
        ),
        Index(
            value = ["origin_id"]
        ),
        Index(
            value = ["at_ms"]
        )
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "request_key")
    val requestKey: String,

    @ColumnInfo(name = "day")
    val day: String,

    @ColumnInfo(name = "at_ms")
    val atMs: Long,

    @ColumnInfo(name = "kind")
    val kind: DocumentKind,

    @ColumnInfo(name = "party_id")
    val partyId: Long? = null,

    @ColumnInfo(name = "origin_id")
    val originId: Long? = null,

    @ColumnInfo(name = "amount")
    val amount: Long,

    @ColumnInfo(name = "label")
    val label: String? = null,

    @ColumnInfo(name = "note")
    val note: String? = null
) {
    init {
        require(requestKey.isNotBlank()) {
            "Request key tidak boleh kosong."
        }

        require(day.isNotBlank()) {
            "Tanggal transaksi tidak boleh kosong."
        }

        require(amount >= 0L) {
            "Nominal transaksi tidak boleh negatif."
        }

        require(kind != DocumentKind.BUY || partyId != null) {
            "Pembelian wajib memiliki pemasok."
        }

        val isReturn = kind == DocumentKind.SALE_RETURN ||
                kind == DocumentKind.BUY_RETURN

        require(isReturn == (originId != null)) {
            "Hanya transaksi retur yang wajib memiliki transaksi asal."
        }

        require(originId == null || originId != id) {
            "Transaksi tidak boleh merujuk dirinya sendiri."
        }
    }
}

enum class DocumentKind {
    SALE,
    RECAP,
    DAILY,
    BUY,
    SALE_RETURN,
    BUY_RETURN,
    OPEN,
    ADJUST,
    EXPENSE,
    CAPITAL,
    DRAW
}