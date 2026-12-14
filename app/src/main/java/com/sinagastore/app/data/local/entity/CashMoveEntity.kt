package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cash_move",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["doc_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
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
            value = ["doc_id"]
        ),
        Index(
            value = ["account_id"]
        ),
        Index(
            value = ["day", "account_id"]
        ),
        Index(
            value = ["at_ms"]
        )
    ]
)
data class CashMoveEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "request_key")
    val requestKey: String,

    @ColumnInfo(name = "doc_id")
    val docId: Long,

    @ColumnInfo(name = "account_id")
    val accountId: Long,

    @ColumnInfo(name = "day")
    val day: String,

    @ColumnInfo(name = "at_ms")
    val atMs: Long,

    @ColumnInfo(name = "delta")
    val delta: Long,

    @ColumnInfo(name = "note")
    val note: String? = null
) {
    init {
        require(requestKey.isNotBlank()) {
            "Request key mutasi kas tidak boleh kosong."
        }

        require(day.isNotBlank()) {
            "Tanggal mutasi kas tidak boleh kosong."
        }

        require(delta != 0L) {
            "Nominal mutasi kas tidak boleh nol."
        }
    }
}