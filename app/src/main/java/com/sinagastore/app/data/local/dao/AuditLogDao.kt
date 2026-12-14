package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.AuditLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditLogDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLog(
        auditLog: AuditLogEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAuditLogs(
        auditLogs: List<AuditLogEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE id = :auditId
        LIMIT 1
        """
    )
    suspend fun getAuditLogById(
        auditId: Long
    ): AuditLogEntity?

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE id = :auditId
        LIMIT 1
        """
    )
    fun observeAuditLogById(
        auditId: Long
    ): Flow<AuditLogEntity?>

    @Query(
        """
        SELECT *
        FROM audit_log
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentAuditLogs(
        limit: Int = 20
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE target = :target
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeAuditLogsByTarget(
        target: String
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE target = :target
        AND target_id = :targetId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeAuditLogsByRecord(
        target: String,
        targetId: Long
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE target = :target
        AND target_id = :targetId
        ORDER BY at_ms DESC, id DESC
        """
    )
    suspend fun getAuditLogsByRecord(
        target: String,
        targetId: Long
    ): List<AuditLogEntity>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE at_ms >= :startMs
        AND at_ms < :endMs
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeAuditLogsByPeriod(
        startMs: Long,
        endMs: Long
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE at_ms >= :startMs
        AND at_ms < :endMs
        AND (
            :target IS NULL
            OR target = :target
        )
        AND (
            :targetId IS NULL
            OR target_id = :targetId
        )
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeFilteredAuditLogs(
        startMs: Long,
        endMs: Long,
        target: String? = null,
        targetId: Long? = null
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE INSTR(
            LOWER(reason),
            LOWER(TRIM(:keyword))
        ) > 0
        OR INSTR(
            LOWER(target),
            LOWER(TRIM(:keyword))
        ) > 0
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun searchAuditLogs(
        keyword: String
    ): Flow<List<AuditLogEntity>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE target = :target
        AND target_id = :targetId
        ORDER BY at_ms DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestAuditLog(
        target: String,
        targetId: Long
    ): AuditLogEntity?

    @Query(
        """
        SELECT COUNT(*)
        FROM audit_log
        """
    )
    fun observeAuditLogCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM audit_log
        WHERE at_ms >= :startMs
        AND at_ms < :endMs
        """
    )
    fun observeAuditLogCountByPeriod(
        startMs: Long,
        endMs: Long
    ): Flow<Long>

    @Query(
        """
        SELECT DISTINCT target
        FROM audit_log
        ORDER BY target COLLATE NOCASE ASC
        """
    )
    fun observeAuditTargets(): Flow<List<String>>

    @Query(
        """
        SELECT *
        FROM audit_log
        WHERE at_ms >= :startMs
        AND at_ms < :endMs
        ORDER BY at_ms ASC, id ASC
        """
    )
    suspend fun getAuditLogsForExport(
        startMs: Long,
        endMs: Long
    ): List<AuditLogEntity>
}