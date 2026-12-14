package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "account",
    indices = [
        Index(
            value = ["name"],
            unique = true
        )
    ]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "opening")
    val opening: Long? = null,

    @ColumnInfo(name = "opened_ms")
    val openedMs: Long? = null
) {
    init {
        require(name.isNotBlank()) {
            "Nama akun kas tidak boleh kosong."
        }

        require((opening == null) == (openedMs == null)) {
            "Saldo awal dan waktu pencatatan harus diisi bersamaan."
        }
    }
}