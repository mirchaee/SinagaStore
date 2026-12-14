package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sinagastore.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProductDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertProduct(
        product: ProductEntity
    ): Long

    @Query(
        """
        UPDATE product
        SET
            code = :code,
            name = :name,
            variant = :variant,
            category_id = :categoryId,
            min_qty = :minQty
        WHERE id = :productId
        """
    )
    abstract suspend fun updateProductInfo(
        productId: Long,
        code: String,
        name: String,
        variant: String?,
        categoryId: Long?,
        minQty: Long
    ): Int

    @Query(
        """
        SELECT *
        FROM product
        WHERE archived = 0
        ORDER BY
            name COLLATE NOCASE ASC,
            variant COLLATE NOCASE ASC,
            id ASC
        """
    )
    abstract fun observeActiveProducts(): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT *
        FROM product
        WHERE archived = 1
        ORDER BY
            name COLLATE NOCASE ASC,
            variant COLLATE NOCASE ASC,
            id ASC
        """
    )
    abstract fun observeArchivedProducts(): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT *
        FROM product
        WHERE id = :productId
        LIMIT 1
        """
    )
    abstract suspend fun getProductById(
        productId: Long
    ): ProductEntity?

    @Query(
        """
        SELECT *
        FROM product
        WHERE id = :productId
        LIMIT 1
        """
    )
    abstract fun observeProductById(
        productId: Long
    ): Flow<ProductEntity?>

    @Query(
        """
        SELECT *
        FROM product
        WHERE code = :code COLLATE NOCASE
        LIMIT 1
        """
    )
    abstract suspend fun getProductByCode(
        code: String
    ): ProductEntity?

    @Query(
        """
        SELECT *
        FROM product
        WHERE archived = :archived
        AND (
            :categoryId IS NULL
            OR category_id = :categoryId
        )
        AND (
            INSTR(
                LOWER(code),
                LOWER(TRIM(:keyword))
            ) > 0
            OR
            INSTR(
                LOWER(
                    name || ' ' || COALESCE(variant, '')
                ),
                LOWER(TRIM(:keyword))
            ) > 0
        )
        ORDER BY
            name COLLATE NOCASE ASC,
            variant COLLATE NOCASE ASC,
            id ASC
        """
    )
    abstract fun searchProducts(
        keyword: String = "",
        categoryId: Long? = null,
        archived: Boolean = false
    ): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT *
        FROM product
        WHERE category_id = :categoryId
        AND archived = 0
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    abstract fun observeProductsByCategory(
        categoryId: Long
    ): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT *
        FROM product
        WHERE category_id IS NULL
        AND archived = 0
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    abstract fun observeUncategorizedProducts(): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM product
            WHERE LOWER(TRIM(code)) = LOWER(TRIM(:code))
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    abstract suspend fun isProductCodeExists(
        code: String,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        SELECT COUNT(*)
        FROM product
        WHERE archived = 0
        """
    )
    abstract fun observeActiveProductCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM product
        WHERE archived = 1
        """
    )
    abstract fun observeArchivedProductCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM product
        WHERE category_id IS NULL
        AND archived = 0
        """
    )
    abstract fun observeUncategorizedProductCount(): Flow<Long>

    @Query(
        """
        UPDATE product
        SET archived = 1
        WHERE id = :productId
        AND archived = 0
        """
    )
    abstract suspend fun archiveProduct(
        productId: Long
    ): Int

    @Query(
        """
        UPDATE product
        SET archived = 0
        WHERE id = :productId
        AND archived = 1
        """
    )
    abstract suspend fun restoreProduct(
        productId: Long
    ): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM item AS i
            INNER JOIN pack AS p
                ON p.id = i.pack_id
            WHERE p.product_id = :productId

            UNION ALL

            SELECT 1
            FROM inspection
            WHERE product_id = :productId
        )
        """
    )
    abstract suspend fun hasProductHistory(
        productId: Long
    ): Boolean

    @Query(
        """
        DELETE FROM pack
        WHERE product_id = :productId
        """
    )
    protected abstract suspend fun deleteProductPacks(
        productId: Long
    ): Int

    @Query(
        """
        DELETE FROM product
        WHERE id = :productId
        """
    )
    protected abstract suspend fun deleteProductRecord(
        productId: Long
    ): Int

    @Transaction
    open suspend fun deleteProductIfUnused(
        productId: Long
    ): Boolean {
        if (hasProductHistory(productId)) {
            return false
        }

        if (getProductById(productId) == null) {
            return false
        }

        deleteProductPacks(productId)

        return deleteProductRecord(productId) > 0
    }
}