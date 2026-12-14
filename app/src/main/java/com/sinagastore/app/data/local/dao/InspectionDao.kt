package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.InspectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInspection(
        inspection: InspectionEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInspections(
        inspections: List<InspectionEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE id = :inspectionId
        LIMIT 1
        """
    )
    suspend fun getInspectionById(
        inspectionId: Long
    ): InspectionEntity?

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE id = :inspectionId
        LIMIT 1
        """
    )
    fun observeInspectionById(
        inspectionId: Long
    ): Flow<InspectionEntity?>

    @Query(
        """
        SELECT *
        FROM inspection
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeAllInspections(): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE product_id IS NOT NULL
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeStockInspections(): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE account_id IS NOT NULL
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashInspections(): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE product_id = :productId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeInspectionsByProduct(
        productId: Long
    ): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE account_id = :accountId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeInspectionsByAccount(
        accountId: Long
    ): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE at_ms >= :startMs
        AND at_ms < :endMs
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeInspectionsByPeriod(
        startMs: Long,
        endMs: Long
    ): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE product_id = :productId
        ORDER BY at_ms DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestProductInspection(
        productId: Long
    ): InspectionEntity?

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE account_id = :accountId
        ORDER BY at_ms DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestAccountInspection(
        accountId: Long
    ): InspectionEntity?

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE expected != counted
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeDiscrepancies(): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE expected != counted
        AND adjustment_id IS NULL
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeUnadjustedInspections(): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE expected != counted
        AND account_id IS NOT NULL
        AND at_ms >= :startMs
        AND at_ms < :endMs
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashDiscrepancies(
        startMs: Long,
        endMs: Long
    ): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT *
        FROM inspection
        WHERE expected != counted
        AND product_id IS NOT NULL
        AND at_ms >= :startMs
        AND at_ms < :endMs
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeStockDiscrepancies(
        startMs: Long,
        endMs: Long
    ): Flow<List<InspectionEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM inspection
        WHERE expected != counted
        AND adjustment_id IS NULL
        """
    )
    fun observeUnadjustedCount(): Flow<Long>

    @Query(
        """
        SELECT counted - expected
        FROM inspection
        WHERE id = :inspectionId
        LIMIT 1
        """
    )
    suspend fun getInspectionDifference(
        inspectionId: Long
    ): Long?

    @Query(
        """
        UPDATE inspection
        SET
            adjustment_id = :adjustmentId,
            reason = :reason
        WHERE id = :inspectionId
        AND adjustment_id IS NULL
        AND expected != counted
        AND LENGTH(TRIM(:reason)) > 0
        AND EXISTS(
            SELECT 1
            FROM document
            WHERE id = :adjustmentId
            AND kind = 'ADJUST'
        )
        """
    )
    suspend fun attachAdjustment(
        inspectionId: Long,
        adjustmentId: Long,
        reason: String
    ): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM inspection
            WHERE adjustment_id = :adjustmentId
        )
        """
    )
    suspend fun isAdjustmentUsed(
        adjustmentId: Long
    ): Boolean

    @Query(
        """
        SELECT *
        FROM inspection
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentInspections(
        limit: Int = 10
    ): Flow<List<InspectionEntity>>
}