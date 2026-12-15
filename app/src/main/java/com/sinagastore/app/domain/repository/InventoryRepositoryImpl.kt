package com.sinagastore.app.data.repository

import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.dao.ProductDao
import com.sinagastore.app.data.local.dao.StockMoveDao
import com.sinagastore.app.data.local.dao.UnitDao
import com.sinagastore.app.domain.repository.InventoryCategory
import com.sinagastore.app.domain.repository.InventoryProduct
import com.sinagastore.app.domain.repository.InventoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InventoryRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val unitDao: UnitDao,
    private val stockMoveDao: StockMoveDao
) : InventoryRepository {

    override fun observeInventory(): Flow<List<InventoryProduct>> {
        return combine(
            productDao.observeActiveProducts(),
            categoryDao.observeAllCategories(),
            unitDao.observeAllUnits(),
            stockMoveDao.observeAllInventory()
        ) { products, categories, units, inventory ->

            val categoryMap = categories.associateBy {
                it.id
            }

            val unitMap = units.associateBy {
                it.id
            }

            val inventoryMap = inventory.associateBy {
                it.id
            }

            products.map { product ->

                val stock = inventoryMap[product.id]

                InventoryProduct(
                    id = product.id,
                    code = product.code,
                    name = product.name,
                    variant = product.variant,
                    categoryId = product.categoryId,
                    categoryName = product.categoryId?.let {
                        categoryMap[it]?.name
                    },
                    unitName = unitMap[product.baseUnitId]?.name
                        ?: "-",
                    quantity = stock?.qty,
                    minimumStock = product.minQty,
                    stockValue = stock?.stockValue
                )
            }
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
    }

    override fun observeCategories(): Flow<List<InventoryCategory>> {
        return categoryDao.observeAllCategories()
            .map { categories ->
                categories.map { category ->
                    InventoryCategory(
                        id = category.id,
                        name = category.name
                    )
                }
            }
            .distinctUntilChanged()
    }
}