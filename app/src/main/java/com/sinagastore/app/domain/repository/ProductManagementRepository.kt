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

class ProductManagementRepository @Inject constructor(
    private val database: SinagaDatabase,
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val unitDao: UnitDao,
    private val packDao: PackDao
) {

    fun observeProduct(
        productId: Long
    ): Flow<ProductEntity?> {
        return productDao.observeProductById(productId)
    }

    fun observeArchivedProducts(): Flow<List<ProductEntity>> {
        return productDao.observeArchivedProducts()
    }

    fun observeCategories(): Flow<List<CategoryEntity>> {
        return categoryDao.observeAllCategories()
    }

    fun observeUnits(): Flow<List<UnitEntity>> {
        return unitDao.observeAllUnits()
    }

    fun observePacks(
        productId: Long
    ): Flow<List<PackEntity>> {
        return packDao.observePacksByProduct(productId)
    }

    suspend fun isPackUsed(
        packId: Long
    ): Boolean {
        return packDao.isPackUsed(packId)
    }

    suspend fun updateProduct(
        productId: Long,
        code: String,
        name: String,
        variant: String?,
        categoryId: Long?,
        minQty: Long
    ) {
        database.withTransaction {
            val product = productDao.getProductById(productId)
                ?: throw IllegalArgumentException(
                    "Barang tidak ditemukan."
                )

            require(!product.archived) {
                "Pulihkan barang sebelum mengedit."
            }

            val normalizedCode = code.trim().uppercase()
            val normalizedName = name.trim()

            require(normalizedCode.isNotBlank()) {
                "Kode barang wajib diisi."
            }

            require(normalizedName.isNotBlank()) {
                "Nama barang wajib diisi."
            }

            require(minQty >= 0L) {
                "Stok minimum tidak boleh negatif."
            }

            require(
                !productDao.isProductCodeExists(
                    code = normalizedCode,
                    excludeId = productId
                )
            ) {
                "Kode barang sudah digunakan."
            }

            if (categoryId != null) {
                require(
                    categoryDao.getCategoryById(categoryId) != null
                ) {
                    "Kategori tidak tersedia."
                }
            }

            val affectedRows = productDao.updateProductInfo(
                productId = productId,
                code = normalizedCode,
                name = normalizedName,
                variant = variant
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() },
                categoryId = categoryId,
                minQty = minQty
            )

            check(affectedRows == 1) {
                "Barang gagal diperbarui."
            }
        }
    }

    suspend fun archiveProduct(
        productId: Long
    ) {
        database.withTransaction {
            val affectedRows = productDao.archiveProduct(
                productId = productId
            )

            check(affectedRows == 1) {
                "Barang tidak ditemukan atau sudah diarsipkan."
            }
        }
    }

    suspend fun restoreProduct(
        productId: Long
    ) {
        database.withTransaction {
            val affectedRows = productDao.restoreProduct(
                productId = productId
            )

            check(affectedRows == 1) {
                "Barang tidak ditemukan atau sudah aktif."
            }
        }
    }

    suspend fun addPack(
        productId: Long,
        unitId: Long,
        factor: Long,
        price: Long,
        bulkMin: Long?,
        bulkPrice: Long?
    ) {
        database.withTransaction {
            val product = productDao.getProductById(productId)
                ?: throw IllegalArgumentException(
                    "Barang tidak ditemukan."
                )

            require(!product.archived) {
                "Barang sudah diarsipkan."
            }

            require(unitId != product.baseUnitId) {
                "Satuan dasar sudah tersedia."
            }

            require(unitDao.getUnitById(unitId) != null) {
                "Satuan tidak tersedia."
            }

            require(
                !packDao.isPackExists(
                    productId = productId,
                    unitId = unitId
                )
            ) {
                "Kemasan dengan satuan tersebut sudah tersedia."
            }

            validatePack(
                factor = factor,
                price = price,
                bulkMin = bulkMin,
                bulkPrice = bulkPrice
            )

            packDao.insertPack(
                pack = PackEntity(
                    productId = productId,
                    unitId = unitId,
                    factor = factor,
                    price = price,
                    bulkMin = bulkMin,
                    bulkPrice = bulkPrice
                )
            )
        }
    }

    suspend fun updatePack(
        productId: Long,
        packId: Long,
        factor: Long,
        price: Long,
        bulkMin: Long?,
        bulkPrice: Long?
    ) {
        database.withTransaction {
            val product = productDao.getProductById(productId)
                ?: throw IllegalArgumentException(
                    "Barang tidak ditemukan."
                )

            require(!product.archived) {
                "Barang sudah diarsipkan."
            }

            val pack = packDao.getPackById(packId)
                ?: throw IllegalArgumentException(
                    "Kemasan tidak ditemukan."
                )

            require(pack.productId == productId) {
                "Kemasan tidak sesuai dengan barang."
            }

            validatePack(
                factor = factor,
                price = price,
                bulkMin = bulkMin,
                bulkPrice = bulkPrice
            )

            if (pack.unitId == product.baseUnitId) {
                require(factor == 1L) {
                    "Faktor satuan dasar harus bernilai 1."
                }
            }

            if (pack.factor != factor) {
                require(!packDao.isPackUsed(packId)) {
                    "Isi kemasan tidak dapat diubah karena sudah digunakan dalam transaksi."
                }

                val factorResult = packDao.updateFactorIfUnused(
                    packId = packId,
                    factor = factor
                )

                check(factorResult == 1) {
                    "Faktor konversi tidak dapat diperbarui."
                }
            }

            val priceResult = packDao.updatePackPrices(
                packId = packId,
                price = price,
                bulkMin = bulkMin,
                bulkPrice = bulkPrice
            )

            check(priceResult == 1) {
                "Harga kemasan gagal diperbarui."
            }
        }
    }

    suspend fun deletePack(
        productId: Long,
        packId: Long
    ) {
        database.withTransaction {
            val product = productDao.getProductById(productId)
                ?: throw IllegalArgumentException(
                    "Barang tidak ditemukan."
                )

            require(!product.archived) {
                "Barang sudah diarsipkan."
            }

            val pack = packDao.getPackById(packId)
                ?: throw IllegalArgumentException(
                    "Kemasan tidak ditemukan."
                )

            require(pack.productId == productId) {
                "Kemasan tidak sesuai dengan barang."
            }

            require(pack.unitId != product.baseUnitId) {
                "Kemasan dasar tidak dapat dihapus."
            }

            require(!packDao.isPackUsed(packId)) {
                "Kemasan sudah digunakan dalam transaksi."
            }

            val affectedRows = packDao.deletePackIfUnused(
                packId = packId
            )

            check(affectedRows == 1) {
                "Kemasan gagal dihapus."
            }
        }
    }

    private fun validatePack(
        factor: Long,
        price: Long,
        bulkMin: Long?,
        bulkPrice: Long?
    ) {
        require(factor > 0L) {
            "Isi kemasan harus lebih dari nol."
        }

        require(price >= 0L) {
            "Harga jual tidak boleh negatif."
        }

        require((bulkMin == null) == (bulkPrice == null)) {
            "Minimum grosir dan harga grosir harus diisi bersamaan."
        }

        if (bulkMin != null && bulkPrice != null) {
            require(bulkMin > 0L) {
                "Minimum grosir harus lebih dari nol."
            }

            require(bulkPrice >= 0L) {
                "Harga grosir tidak boleh negatif."
            }

            require(bulkPrice <= price) {
                "Harga grosir tidak boleh melebihi harga jual."
            }
        }
    }
}