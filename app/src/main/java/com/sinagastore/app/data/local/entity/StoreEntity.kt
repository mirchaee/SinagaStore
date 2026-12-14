package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "store")
data class StoreEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Long = 1L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "start_day")
    val startDay: String,

    @ColumnInfo(name = "zone")
    val zone: String
) {
    init {
        require(id == 1L) {
            "Sinaga Store hanya mendukung satu toko."
        }
    }
}