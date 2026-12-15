package com.sinagastore.app.presentation.inventory

import com.sinagastore.app.data.local.entity.UnitEntity

data class UnitUiState(
    val units: List<UnitEntity> = emptyList(),
    val searchQuery: String = "",
    val unitName: String = "",
    val selectedUnit: UnitEntity? = null,
    val unitToDelete: UnitEntity? = null,
    val showFormDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val loadFailed: Boolean = false,
    val nameError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isEditing: Boolean
        get() = selectedUnit != null

    val filteredUnits: List<UnitEntity>
        get() {
            val keyword = searchQuery.trim()

            if (keyword.isEmpty()) {
                return units
            }

            return units.filter {
                it.name.contains(
                    other = keyword,
                    ignoreCase = true
                )
            }
        }

    val totalUnits: Int
        get() = units.size

    val canSave: Boolean
        get() = !isSaving && !isDeleting

    val isProcessing: Boolean
        get() = isSaving || isDeleting
}