package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "period_lock",
    indices = [
        Index(
            value = ["first_day", "last_day"]
        ),
        Index(
            value = ["reopened_ms"]
        )
    ]
)
data class PeriodLockEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "first_day")
    val firstDay: String,

    @ColumnInfo(name = "last_day")
    val lastDay: String,

    @ColumnInfo(name = "closed_ms")
    val closedMs: Long,

    @ColumnInfo(name = "reopened_ms")
    val reopenedMs: Long? = null,

    @ColumnInfo(name = "reason")
    val reason: String? = null
) {
    init {
        val startDate = LocalDate.parse(firstDay)
        val endDate = LocalDate.parse(lastDay)

        require(!startDate.isAfter(endDate)) {
            "Tanggal awal tidak boleh melebihi tanggal akhir."
        }

        require(reopenedMs == null || reopenedMs >= closedMs) {
            "Waktu pembukaan kembali tidak valid."
        }

        require(reopenedMs == null || !reason.isNullOrBlank()) {
            "Pembukaan kembali periode wajib disertai alasan."
        }
    }
}