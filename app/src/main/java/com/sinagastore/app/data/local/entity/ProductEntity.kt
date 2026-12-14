package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "product",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = UnitEntity::class,
            parentColumns = ["id"],
            childColumns = ["base_unit_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["code"],
            unique = true
        ),
        Index(
            value = ["name"]
        ),
        Index(
            value = ["category_id"]
        ),
        Index(
            value = ["base_unit_id"]
        )
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "code")
    val code: String,

    @ColumnInfo(
        name = "name",
        collate = ColumnInfo.NOCASE
    )
    val name: String,

    @ColumnInfo(name = "variant")
    val variant: String? = null,

    @ColumnInfo(name = "category_id")
    val categoryId: Long? = null,

    @ColumnInfo(name = "base_unit_id")
    val baseUnitId: Long,

    @ColumnInfo(
        name = "min_qty",
        defaultValue = "0"
    )
    val minQty: Long = 0L,

    @ColumnInfo(
        name = "archived",
        defaultValue = "0"
    )
    val archived: Boolean = false
) {
    init {
        require(code.isNotBlank()) {
            "Kode barang tidak boleh kosong."
        }

        require(name.isNotBlank()) {
            "Nama barang tidak boleh kosong."
        }

        require(minQty >= 0L) {
            "Batas minimum stok tidak boleh negatif."
        }
    }
}