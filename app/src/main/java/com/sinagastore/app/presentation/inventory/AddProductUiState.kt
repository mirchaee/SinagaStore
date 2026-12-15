package com.sinagastore.app.presentation.inventory

import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.data.local.entity.UnitEntity

data class AddProductUiState(
    val code: String = "",
    val name: String = "",
    val variant: String = "",
    val categoryId: Long? = null,
    val baseUnitId: Long? = null,
    val minQty: String = "0",
    val price: String = "",
    val categories: List<CategoryEntity> = emptyList(),
    val units: List<UnitEntity> = emptyList(),
    val codeError: String? = null,
    val nameError: String? = null,
    val unitError: String? = null,
    val minQtyError: String? = null,
    val priceError: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
) {
    val selectedCategory: CategoryEntity?
        get() = categories.firstOrNull {
            it.id == categoryId
        }

    val selectedUnit: UnitEntity?
        get() = units.firstOrNull {
            it.id == baseUnitId
        }

    val canSave: Boolean
        get() = !isLoading &&
                !isSaving &&
                !isSaved &&
                units.isNotEmpty()
}