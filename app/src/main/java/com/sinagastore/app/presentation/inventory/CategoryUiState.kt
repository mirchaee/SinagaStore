package com.sinagastore.app.presentation.inventory

import com.sinagastore.app.data.local.entity.CategoryEntity

data class CategoryUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val searchQuery: String = "",
    val categoryName: String = "",
    val selectedCategory: CategoryEntity? = null,
    val categoryToDelete: CategoryEntity? = null,
    val showFormDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val nameError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val loadFailed: Boolean = false
) {
    val isEditing: Boolean
        get() = selectedCategory != null

    val filteredCategories: List<CategoryEntity>
        get() {
            val keyword = searchQuery.trim()

            if (keyword.isEmpty()) {
                return categories
            }

            return categories.filter {
                it.name.contains(
                    other = keyword,
                    ignoreCase = true
                )
            }
        }

    val totalCategories: Int
        get() = categories.size

    val canSave: Boolean
        get() = !isSaving && !isDeleting

    val isProcessing: Boolean
        get() = isSaving || isDeleting
}