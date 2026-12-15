package com.sinagastore.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface InventoryRepository {

    fun observeInventory(): Flow<List<InventoryProduct>>

    fun observeCategories(): Flow<List<InventoryCategory>>
}

data class InventoryProduct(
    val id: Long,
    val code: String,
    val name: String,
    val variant: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val unitName: String,
    val quantity: Long?,
    val minimumStock: Long,
    val stockValue: Long?
) {
    val displayName: String
        get() = if (variant.isNullOrBlank()) {
            name
        } else {
            "$name $variant"
        }

    val stockStatus: StockStatus
        get() = when {
            quantity == null -> StockStatus.UNTRACKED
            quantity < 0L -> StockStatus.NEGATIVE
            quantity == 0L -> StockStatus.EMPTY
            quantity <= minimumStock -> StockStatus.LOW
            else -> StockStatus.AVAILABLE
        }
}

data class InventoryCategory(
    val id: Long,
    val name: String
)

enum class StockStatus(
    val label: String
) {
    AVAILABLE("Tersedia"),
    LOW("Menipis"),
    EMPTY("Habis"),
    UNTRACKED("Belum didata"),
    NEGATIVE("Perlu diperiksa")
}