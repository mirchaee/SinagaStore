package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sinagastore.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(
        category: CategoryEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialCategories(
        categories: List<CategoryEntity>
    ): List<Long>

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun updateCategory(
        category: CategoryEntity
    ): Int

    @Query(
        """
        SELECT *
        FROM category
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query(
        """
        SELECT *
        FROM category
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query(
        """
        SELECT *
        FROM category
        WHERE id = :categoryId
        LIMIT 1
        """
    )
    suspend fun getCategoryById(
        categoryId: Long
    ): CategoryEntity?

    @Query(
        """
        SELECT *
        FROM category
        WHERE id = :categoryId
        LIMIT 1
        """
    )
    fun observeCategoryById(
        categoryId: Long
    ): Flow<CategoryEntity?>

    @Query(
        """
        SELECT *
        FROM category
        WHERE INSTR(
            LOWER(name),
            LOWER(TRIM(:keyword))
        ) > 0
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun searchCategories(
        keyword: String
    ): Flow<List<CategoryEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM category
            WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    suspend fun isCategoryNameExists(
        name: String,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        SELECT COUNT(*)
        FROM category
        """
    )
    fun observeCategoryCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM product
        WHERE category_id = :categoryId
        """
    )
    suspend fun countProductsByCategory(
        categoryId: Long
    ): Long

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM product
            WHERE category_id = :categoryId
        )
        """
    )
    suspend fun isCategoryUsed(
        categoryId: Long
    ): Boolean

    @Query(
        """
        DELETE FROM category
        WHERE id = :categoryId
        AND NOT EXISTS(
            SELECT 1
            FROM product
            WHERE category_id = :categoryId
        )
        """
    )
    suspend fun deleteCategoryIfUnused(
        categoryId: Long
    ): Int
}