package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pack",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = UnitEntity::class,
            parentColumns = ["id"],
            childColumns = ["unit_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["product_id", "unit_id"],
            unique = true
        ),
        Index(
            value = ["unit_id"]
        )
    ]
)
data class PackEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "product_id")
    val productId: Long,

    @ColumnInfo(name = "unit_id")
    val unitId: Long,

    @ColumnInfo(name = "factor")
    val factor: Long,

    @ColumnInfo(name = "price")
    val price: Long,

    @ColumnInfo(name = "bulk_min")
    val bulkMin: Long? = null,

    @ColumnInfo(name = "bulk_price")
    val bulkPrice: Long? = null
) {
    init {
        require(factor > 0L) {
            "Faktor konversi harus lebih dari nol."
        }

        require(price >= 0L) {
            "Harga jual tidak boleh negatif."
        }

        require((bulkMin == null) == (bulkPrice == null)) {
            "Minimum pembelian dan harga grosir harus diisi bersamaan."
        }

        require(bulkMin == null || bulkMin > 0L) {
            "Minimum pembelian grosir harus lebih dari nol."
        }

        require(bulkPrice == null || bulkPrice >= 0L) {
            "Harga grosir tidak boleh negatif."
        }
    }
}