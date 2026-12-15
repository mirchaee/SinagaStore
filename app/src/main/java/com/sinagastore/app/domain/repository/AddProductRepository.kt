package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.dao.PackDao
import com.sinagastore.app.data.local.dao.ProductDao
import com.sinagastore.app.data.local.dao.UnitDao
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.data.local.entity.PackEntity
import com.sinagastore.app.data.local.entity.ProductEntity
import com.sinagastore.app.data.local.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class AddProductRepository @Inject constructor(
    private val database: SinagaDatabase,
    private val productDao: ProductDao,
    private val packDao: PackDao,
    private val categoryDao: CategoryDao,
    private val unitDao: UnitDao
) {

    fun observeCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.observeAllCategories()
    }

    fun observeUnits(): Flow<List<UnitEntity>> {
        return unitDao.observeAllUnits()
    }

    suspend fun isCodeExists(
        code: String
    ): Boolean {
        return productDao.isProductCodeExists(
            code = code.trim().uppercase()
        )
    }

    suspend fun addProduct(
        code: String,
        name: String,
        variant: String?,
        categoryId: Long?,
        baseUnitId: Long,
        minQty: Long,
        price: Long
    ): Long {
        return database.withTransaction {

            val normalizedCode = code.trim().uppercase()
            val normalizedName = name.trim()

            require(normalizedCode.isNotBlank()) {
                "Kode barang tidak boleh kosong."
            }

            require(normalizedName.isNotBlank()) {
                "Nama barang tidak boleh kosong."
            }

            require(minQty >= 0L) {
                "Stok minimum tidak boleh negatif."
            }

            require(price >= 0L) {
                "Harga jual tidak boleh negatif."
            }

            if (productDao.isProductCodeExists(normalizedCode)) {
                throw DuplicateProductCodeException()
            }

            require(unitDao.getUnitById(baseUnitId) != null) {
                "Satuan barang tidak tersedia."
            }

            if (categoryId != null) {
                require(
                    categoryDao.getCategoryById(categoryId) != null
                ) {
                    "Kategori barang tidak tersedia."
                }
            }

            val product = ProductEntity(
                code = normalizedCode,
                name = normalizedName,
                variant = variant
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() },
                categoryId = categoryId,
                baseUnitId = baseUnitId,
                minQty = minQty,
                archived = false
            )

            val productId = productDao.insertProduct(
                product = product
            )

            val basePack = PackEntity(
                productId = productId,
                unitId = baseUnitId,
                factor = 1L,
                price = price,
                bulkMin = null,
                bulkPrice = null
            )

            packDao.insertPack(
                pack = basePack
            )

            productId
        }
    }
}

class DuplicateProductCodeException :
    IllegalArgumentException(
        "Kode barang sudah digunakan."
    )