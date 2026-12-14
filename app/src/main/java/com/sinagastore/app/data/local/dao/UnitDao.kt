package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sinagastore.app.data.local.entity.UnitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UnitDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUnit(
        unit: UnitEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialUnits(
        units: List<UnitEntity>
    ): List<Long>

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun updateUnit(
        unit: UnitEntity
    ): Int

    @Query(
        """
        SELECT *
        FROM unit
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllUnits(): Flow<List<UnitEntity>>

    @Query(
        """
        SELECT *
        FROM unit
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    suspend fun getAllUnits(): List<UnitEntity>

    @Query(
        """
        SELECT *
        FROM unit
        WHERE id = :unitId
        LIMIT 1
        """
    )
    suspend fun getUnitById(
        unitId: Long
    ): UnitEntity?

    @Query(
        """
        SELECT *
        FROM unit
        WHERE id = :unitId
        LIMIT 1
        """
    )
    fun observeUnitById(
        unitId: Long
    ): Flow<UnitEntity?>

    @Query(
        """
        SELECT *
        FROM unit
        WHERE INSTR(
            LOWER(name),
            LOWER(TRIM(:keyword))
        ) > 0
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun searchUnits(
        keyword: String
    ): Flow<List<UnitEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM unit
            WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    suspend fun isUnitNameExists(
        name: String,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        SELECT COUNT(*)
        FROM unit
        """
    )
    fun observeUnitCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM product
        WHERE base_unit_id = :unitId
        """
    )
    suspend fun countProductsByBaseUnit(
        unitId: Long
    ): Long

    @Query(
        """
        SELECT COUNT(*)
        FROM pack
        WHERE unit_id = :unitId
        """
    )
    suspend fun countPacksByUnit(
        unitId: Long
    ): Long

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM product
            WHERE base_unit_id = :unitId

            UNION ALL

            SELECT 1
            FROM pack
            WHERE unit_id = :unitId
        )
        """
    )
    suspend fun isUnitUsed(
        unitId: Long
    ): Boolean

    @Query(
        """
        DELETE FROM unit
        WHERE id = :unitId
        AND NOT EXISTS(
            SELECT 1
            FROM product
            WHERE base_unit_id = :unitId
        )
        AND NOT EXISTS(
            SELECT 1
            FROM pack
            WHERE unit_id = :unitId
        )
        """
    )
    suspend fun deleteUnitIfUnused(
        unitId: Long
    ): Int
}