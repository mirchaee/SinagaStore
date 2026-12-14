package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "party",
    indices = [
        Index(
            value = ["name"]
        ),
        Index(
            value = ["role"]
        )
    ]
)
data class PartyEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(
        name = "name",
        collate = ColumnInfo.NOCASE
    )
    val name: String,

    @ColumnInfo(name = "role")
    val role: PartyRole,

    @ColumnInfo(name = "phone")
    val phone: String? = null
) {
    init {
        require(name.isNotBlank()) {
            "Nama pelanggan atau pemasok tidak boleh kosong."
        }
    }
}

enum class PartyRole {
    CUSTOMER,
    SUPPLIER,
    BOTH
}