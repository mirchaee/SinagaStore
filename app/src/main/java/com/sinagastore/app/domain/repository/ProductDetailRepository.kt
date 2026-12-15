package com.sinagastore.app.data.repository

import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.dao.PackDao
import com.sinagastore.app.data.local.dao.ProductDao
import com.sinagastore.app.data.local.dao.StockMoveDao
import com.sinagastore.app.data.local.dao.UnitDao
import com.sinagastore.app.data.local.entity.PackEntity
import com.sinagastore.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

data class ProductDetail(
    val product: ProductEntity,
    val categoryName: String?,
    val baseUnitName: String,
    val quantity: Long?,
    val stockValue: Long?,
    val basePrice: Long?,
    val packs: List<ProductPackDetail>
)

data class ProductPackDetail(
    val pack: PackEntity,
    val unitName: String,
    val isBaseUnit: Boolean
)

class ProductDetailRepository @Inject constructor(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val unitDao: UnitDao,
    private val packDao: PackDao,
    private val stockMoveDao: StockMoveDao
) {

    suspend fun getProductIdByCode(
        code: String
    ): Long? {
        return productDao.getProductByCode(
            code = code.trim()
        )?.id
    }

    fun observeProductDetail(
        productId: Long
    ): Flow<ProductDetail?> {
        return combine(
            productDao.observeProductById(productId),
            categoryDao.observeAllCategories(),
            unitDao.observeAllUnits(),
            packDao.observePacksByProduct(productId),
            stockMoveDao.observeInventoryByProduct(productId)
        ) { product, categories, units, packs, inventory ->

            if (product == null) {
                return@combine null
            }

            val categoryName = categories.firstOrNull {
                it.id == product.categoryId
            }?.name

            val unitNames = units.associate {
                it.id to it.name
            }

            val baseUnitName =
                unitNames[product.baseUnitId]
                    ?: "Tidak diketahui"

            val basePack = packs.firstOrNull {
                it.unitId == product.baseUnitId &&
                        it.factor == 1L
            }

            val packDetails = packs.map { pack ->
                ProductPackDetail(
                    pack = pack,
                    unitName = unitNames[pack.unitId]
                        ?: "Tidak diketahui",
                    isBaseUnit =
                        pack.unitId == product.baseUnitId &&
                                pack.factor == 1L
                )
            }

            ProductDetail(
                product = product,
                categoryName = categoryName,
                baseUnitName = baseUnitName,
                quantity = inventory?.qty,
                stockValue = inventory?.stockValue,
                basePrice = basePack?.price,
                packs = packDetails
            )
        }
    }
}