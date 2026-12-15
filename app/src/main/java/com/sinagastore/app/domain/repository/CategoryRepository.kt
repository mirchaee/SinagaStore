package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CategoryRepository @Inject constructor(
    private val database: SinagaDatabase,
    private val categoryDao: CategoryDao
) {

    fun observeCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.observeAllCategories()
    }

    fun searchCategories(
        keyword: String
    ): Flow<List<CategoryEntity>> {
        return categoryDao.searchCategories(
            keyword = keyword.trim()
        )
    }

    suspend fun getCategoryById(
        categoryId: Long
    ): CategoryEntity? {
        return categoryDao.getCategoryById(categoryId)
    }

    suspend fun countProducts(
        categoryId: Long
    ): Long {
        return categoryDao.countProductsByCategory(
            categoryId = categoryId
        )
    }

    suspend fun addCategory(
        name: String
    ): Long {
        return database.withTransaction {
            val normalizedName = name.trim()

            require(normalizedName.isNotBlank()) {
                "Nama kategori wajib diisi."
            }

            require(normalizedName.length <= 100) {
                "Nama kategori maksimal 100 karakter."
            }

            if (
                categoryDao.isCategoryNameExists(
                    name = normalizedName
                )
            ) {
                throw DuplicateCategoryException()
            }

            categoryDao.insertCategory(
                category = CategoryEntity(
                    name = normalizedName
                )
            )
        }
    }

    suspend fun updateCategory(
        categoryId: Long,
        name: String
    ) {
        database.withTransaction {
            val normalizedName = name.trim()

            require(normalizedName.isNotBlank()) {
                "Nama kategori wajib diisi."
            }

            require(normalizedName.length <= 100) {
                "Nama kategori maksimal 100 karakter."
            }

            val existingCategory =
                categoryDao.getCategoryById(categoryId)
                    ?: throw CategoryNotFoundException()

            if (
                categoryDao.isCategoryNameExists(
                    name = normalizedName,
                    excludeId = categoryId
                )
            ) {
                throw DuplicateCategoryException()
            }

            val affectedRows = categoryDao.updateCategory(
                category = existingCategory.copy(
                    name = normalizedName
                )
            )

            if (affectedRows == 0) {
                throw CategoryNotFoundException()
            }
        }
    }

    suspend fun deleteCategory(
        categoryId: Long
    ) {
        database.withTransaction {
            categoryDao.getCategoryById(categoryId)
                ?: throw CategoryNotFoundException()

            val productCount =
                categoryDao.countProductsByCategory(
                    categoryId = categoryId
                )

            if (productCount > 0L) {
                throw CategoryInUseException(productCount)
            }

            val affectedRows =
                categoryDao.deleteCategoryIfUnused(
                    categoryId = categoryId
                )

            if (affectedRows == 0) {
                throw IllegalStateException(
                    "Kategori tidak dapat dihapus."
                )
            }
        }
    }
}

class DuplicateCategoryException :
    IllegalArgumentException(
        "Nama kategori sudah digunakan."
    )

class CategoryNotFoundException :
    IllegalArgumentException(
        "Kategori tidak ditemukan."
    )

class CategoryInUseException(
    val productCount: Long
) : IllegalStateException(
    "Kategori masih digunakan oleh $productCount barang."
)