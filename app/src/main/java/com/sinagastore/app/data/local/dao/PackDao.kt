package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.PackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PackDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPack(
        pack: PackEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPacks(
        packs: List<PackEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM pack
        WHERE product_id = :productId
        ORDER BY factor ASC, id ASC
        """
    )
    fun observePacksByProduct(
        productId: Long
    ): Flow<List<PackEntity>>

    @Query(
        """
        SELECT *
        FROM pack
        WHERE product_id = :productId
        ORDER BY factor ASC, id ASC
        """
    )
    suspend fun getPacksByProduct(
        productId: Long
    ): List<PackEntity>

    @Query(
        """
        SELECT *
        FROM pack
        WHERE id = :packId
        LIMIT 1
        """
    )
    suspend fun getPackById(
        packId: Long
    ): PackEntity?

    @Query(
        """
        SELECT *
        FROM pack
        WHERE id = :packId
        LIMIT 1
        """
    )
    fun observePackById(
        packId: Long
    ): Flow<PackEntity?>

    @Query(
        """
        SELECT *
        FROM pack
        WHERE product_id = :productId
        AND unit_id = :unitId
        LIMIT 1
        """
    )
    suspend fun getPackByProductAndUnit(
        productId: Long,
        unitId: Long
    ): PackEntity?

    @Query(
        """
        SELECT p.*
        FROM pack AS p
        INNER JOIN product AS pr
            ON pr.id = p.product_id
        WHERE p.product_id = :productId
        AND p.unit_id = pr.base_unit_id
        AND p.factor = 1
        LIMIT 1
        """
    )
    suspend fun getBasePack(
        productId: Long
    ): PackEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM pack
            WHERE product_id = :productId
            AND unit_id = :unitId
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    suspend fun isPackExists(
        productId: Long,
        unitId: Long,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        UPDATE pack
        SET
            price = :price,
            bulk_min = :bulkMin,
            bulk_price = :bulkPrice
        WHERE id = :packId
        AND :price >= 0
        AND (
            (
                :bulkMin IS NULL
                AND :bulkPrice IS NULL
            )
            OR
            (
                :bulkMin IS NOT NULL
                AND :bulkMin > 0
                AND :bulkPrice IS NOT NULL
                AND :bulkPrice >= 0
            )
        )
        """
    )
    suspend fun updatePackPrices(
        packId: Long,
        price: Long,
        bulkMin: Long?,
        bulkPrice: Long?
    ): Int

    @Query(
        """
        UPDATE pack
        SET factor = :factor
        WHERE id = :packId
        AND :factor > 0
        AND unit_id != (
            SELECT base_unit_id
            FROM product
            WHERE product.id = pack.product_id
        )
        AND NOT EXISTS(
            SELECT 1
            FROM item
            WHERE pack_id = :packId
        )
        """
    )
    suspend fun updateFactorIfUnused(
        packId: Long,
        factor: Long
    ): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM item
            WHERE pack_id = :packId
        )
        """
    )
    suspend fun isPackUsed(
        packId: Long
    ): Boolean

    @Query(
        """
        SELECT COUNT(*)
        FROM pack
        WHERE product_id = :productId
        """
    )
    suspend fun countPacksByProduct(
        productId: Long
    ): Long

    @Query(
        """
        SELECT *
        FROM pack
        WHERE product_id = :productId
        AND bulk_min IS NOT NULL
        AND bulk_price IS NOT NULL
        ORDER BY factor ASC
        """
    )
    fun observeWholesalePacks(
        productId: Long
    ): Flow<List<PackEntity>>

    @Query(
        """
        DELETE FROM pack
        WHERE id = :packId
        AND NOT EXISTS(
            SELECT 1
            FROM item
            WHERE pack_id = :packId
        )
        AND unit_id != (
            SELECT base_unit_id
            FROM product
            WHERE product.id = pack.product_id
        )
        """
    )
    suspend fun deletePackIfUnused(
        packId: Long
    ): Int
}