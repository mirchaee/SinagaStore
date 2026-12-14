package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sinagastore.app.data.local.entity.PeriodLockEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PeriodLockDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertPeriodLock(
        periodLock: PeriodLockEntity
    ): Long

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE id = :periodId
        LIMIT 1
        """
    )
    abstract suspend fun getPeriodLockById(
        periodId: Long
    ): PeriodLockEntity?

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE id = :periodId
        LIMIT 1
        """
    )
    abstract fun observePeriodLockById(
        periodId: Long
    ): Flow<PeriodLockEntity?>

    @Query(
        """
        SELECT *
        FROM period_lock
        ORDER BY closed_ms DESC, id DESC
        """
    )
    abstract fun observeAllPeriods(): Flow<List<PeriodLockEntity>>

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE reopened_ms IS NULL
        ORDER BY first_day DESC, id DESC
        """
    )
    abstract fun observeLockedPeriods(): Flow<List<PeriodLockEntity>>

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE reopened_ms IS NOT NULL
        ORDER BY reopened_ms DESC, id DESC
        """
    )
    abstract fun observeReopenedPeriods(): Flow<List<PeriodLockEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM period_lock
            WHERE :day BETWEEN first_day AND last_day
            AND reopened_ms IS NULL
        )
        """
    )
    abstract suspend fun isDayLocked(
        day: String
    ): Boolean

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM period_lock
            WHERE :day BETWEEN first_day AND last_day
            AND reopened_ms IS NULL
        )
        """
    )
    abstract fun observeDayLocked(
        day: String
    ): Flow<Boolean>

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE :day BETWEEN first_day AND last_day
        AND reopened_ms IS NULL
        ORDER BY closed_ms DESC, id DESC
        LIMIT 1
        """
    )
    abstract suspend fun getActiveLockForDay(
        day: String
    ): PeriodLockEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM period_lock
            WHERE reopened_ms IS NULL
            AND first_day <= :endDay
            AND last_day >= :startDay
        )
        """
    )
    abstract suspend fun hasOverlappingLock(
        startDay: String,
        endDay: String
    ): Boolean

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE first_day <= :endDay
        AND last_day >= :startDay
        ORDER BY closed_ms DESC, id DESC
        """
    )
    abstract fun observePeriodsByRange(
        startDay: String,
        endDay: String
    ): Flow<List<PeriodLockEntity>>

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE reopened_ms IS NULL
        ORDER BY last_day DESC, id DESC
        LIMIT 1
        """
    )
    abstract suspend fun getLatestLockedPeriod(): PeriodLockEntity?

    @Query(
        """
        SELECT *
        FROM period_lock
        WHERE reopened_ms IS NULL
        ORDER BY last_day DESC, id DESC
        LIMIT 1
        """
    )
    abstract fun observeLatestLockedPeriod(): Flow<PeriodLockEntity?>

    @Query(
        """
        SELECT COUNT(*)
        FROM period_lock
        WHERE reopened_ms IS NULL
        """
    )
    abstract fun observeLockedPeriodCount(): Flow<Long>

    @Query(
        """
        UPDATE period_lock
        SET
            reopened_ms = :reopenedMs,
            reason = :reason
        WHERE id = :periodId
        AND reopened_ms IS NULL
        AND :reopenedMs >= closed_ms
        AND LENGTH(TRIM(:reason)) > 0
        """
    )
    protected abstract suspend fun updateReopenedPeriod(
        periodId: Long,
        reopenedMs: Long,
        reason: String
    ): Int

    @Transaction
    open suspend fun closePeriod(
        periodLock: PeriodLockEntity
    ): Long {
        require(periodLock.reopenedMs == null) {
            "Periode baru tidak boleh memiliki waktu pembukaan kembali."
        }

        require(
            !hasOverlappingLock(
                startDay = periodLock.firstDay,
                endDay = periodLock.lastDay
            )
        ) {
            "Periode bertumpang tindih dengan periode yang sudah dikunci."
        }

        return insertPeriodLock(periodLock)
    }

    @Transaction
    open suspend fun reopenPeriod(
        periodId: Long,
        reopenedMs: Long,
        reason: String
    ): Boolean {
        require(reason.isNotBlank()) {
            "Alasan pembukaan kembali wajib diisi."
        }

        return updateReopenedPeriod(
            periodId = periodId,
            reopenedMs = reopenedMs,
            reason = reason.trim()
        ) > 0
    }
}