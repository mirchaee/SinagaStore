package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "item",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["doc_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = PackEntity::class,
            parentColumns = ["id"],
            childColumns = ["pack_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["original_item_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["doc_id"]
        ),
        Index(
            value = ["pack_id"]
        ),
        Index(
            value = ["original_item_id"]
        )
    ]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "doc_id")
    val docId: Long,

    @ColumnInfo(name = "pack_id")
    val packId: Long,

    @ColumnInfo(name = "original_item_id")
    val originalItemId: Long? = null,

    @ColumnInfo(name = "qty")
    val qty: Long,

    @ColumnInfo(name = "factor")
    val factor: Long,

    @ColumnInfo(name = "normal_price")
    val normalPrice: Long? = null,

    @ColumnInfo(name = "actual_price")
    val actualPrice: Long,

    @ColumnInfo(name = "cost_total")
    val costTotal: Long? = null,

    @ColumnInfo(
        name = "approved_low",
        defaultValue = "0"
    )
    val approvedLow: Boolean = false
) {
    init {
        require(qty > 0L) {
            "Jumlah barang harus lebih dari nol."
        }

        require(factor > 0L) {
            "Faktor konversi harus lebih dari nol."
        }

        require(normalPrice == null || normalPrice >= 0L) {
            "Harga normal tidak boleh negatif."
        }

        require(actualPrice >= 0L) {
            "Harga aktual tidak boleh negatif."
        }

        require(costTotal == null || costTotal >= 0L) {
            "Total harga pokok tidak boleh negatif."
        }

        require(originalItemId == null || originalItemId != id) {
            "Detail transaksi tidak boleh merujuk dirinya sendiri."
        }
    }
}