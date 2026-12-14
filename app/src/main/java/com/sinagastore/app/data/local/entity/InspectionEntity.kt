package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "inspection",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["product_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["adjustment_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(
            value = ["product_id"]
        ),
        Index(
            value = ["account_id"]
        ),
        Index(
            value = ["adjustment_id"],
            unique = true
        ),
        Index(
            value = ["at_ms"]
        )
    ]
)
data class InspectionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "at_ms")
    val atMs: Long,

    @ColumnInfo(name = "product_id")
    val productId: Long? = null,

    @ColumnInfo(name = "account_id")
    val accountId: Long? = null,

    @ColumnInfo(name = "expected")
    val expected: Long,

    @ColumnInfo(name = "counted")
    val counted: Long,

    @ColumnInfo(name = "adjustment_id")
    val adjustmentId: Long? = null,

    @ColumnInfo(name = "reason")
    val reason: String? = null
) {
    init {
        require((productId != null) xor (accountId != null)) {
            "Pemeriksaan harus memilih satu barang atau satu akun kas."
        }

        require(adjustmentId == null || !reason.isNullOrBlank()) {
            "Penyesuaian wajib memiliki alasan."
        }

        require(productId == null || counted >= 0L) {
            "Jumlah stok fisik tidak boleh negatif."
        }
    }
}