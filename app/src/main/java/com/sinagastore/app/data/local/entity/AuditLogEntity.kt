package com.sinagastore.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audit_log",
    indices = [
        Index(
            value = ["at_ms"]
        ),
        Index(
            value = ["target", "target_id"]
        )
    ]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "at_ms")
    val atMs: Long,

    @ColumnInfo(name = "target")
    val target: String,

    @ColumnInfo(name = "target_id")
    val targetId: Long,

    @ColumnInfo(name = "old_json")
    val oldJson: String? = null,

    @ColumnInfo(name = "new_json")
    val newJson: String? = null,

    @ColumnInfo(name = "reason")
    val reason: String
) {
    init {
        require(target.isNotBlank()) {
            "Target audit tidak boleh kosong."
        }

        require(targetId > 0L) {
            "ID target audit tidak valid."
        }

        require(reason.isNotBlank()) {
            "Alasan perubahan wajib diisi."
        }

        require(oldJson != null || newJson != null) {
            "Data audit harus memiliki nilai lama atau nilai baru."
        }
    }
}