package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.data.repository.CategoryInUseException
import com.sinagastore.app.data.repository.CategoryRepository
import com.sinagastore.app.data.repository.DuplicateCategoryException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val repository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CategoryUiState()
    )

    val uiState: StateFlow<CategoryUiState> =
        _uiState.asStateFlow()

    private var categoryJob: Job? = null

    init {
        loadCategories()
    }

    fun loadCategories() {
        categoryJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadFailed = false,
                errorMessage = null
            )
        }

        categoryJob = viewModelScope.launch {
            repository.observeCategories()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat data kategori."
                        )
                    }
                }
                .collect { categories ->
                    _uiState.update { state ->
                        state.copy(
                            categories = categories,
                            isLoading = false,
                            loadFailed = false
                        )
                    }
                }
        }
    }

    fun onSearchChange(value: String) {
        _uiState.update {
            it.copy(
                searchQuery = value
            )
        }
    }

    fun onCategoryNameChange(value: String) {
        _uiState.update {
            it.copy(
                categoryName = value,
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun openAddDialog() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedCategory = null,
                categoryName = "",
                showFormDialog = true,
                nameError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun openEditDialog(
        category: CategoryEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedCategory = category,
                categoryName = category.name,
                showFormDialog = true,
                nameError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeFormDialog() {
        if (_uiState.value.isSaving) return

        _uiState.update {
            it.copy(
                showFormDialog = false,
                selectedCategory = null,
                categoryName = "",
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun openDeleteDialog(
        category: CategoryEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                categoryToDelete = category,
                showDeleteDialog = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeDeleteDialog() {
        if (_uiState.value.isDeleting) return

        _uiState.update {
            it.copy(
                categoryToDelete = null,
                showDeleteDialog = false,
                errorMessage = null
            )
        }
    }

    private fun validateName(
        name: String
    ): Boolean {
        val error = when {
            name.isBlank() ->
                "Nama kategori wajib diisi."

            name.trim().length > 100 ->
                "Nama kategori maksimal 100 karakter."

            else -> null
        }

        _uiState.update {
            it.copy(
                nameError = error
            )
        }

        return error == null
    }

    fun saveCategory() {
        val state = _uiState.value

        if (!state.canSave) return
        if (!state.showFormDialog) return

        val name = state.categoryName.trim()

        if (!validateName(name)) return

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val selectedCategory = state.selectedCategory

                val message = if (selectedCategory == null) {
                    repository.addCategory(
                        name = name
                    )

                    "Kategori berhasil ditambahkan."
                } else {
                    repository.updateCategory(
                        categoryId = selectedCategory.id,
                        name = name
                    )

                    "Kategori berhasil diperbarui."
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showFormDialog = false,
                        selectedCategory = null,
                        categoryName = "",
                        nameError = null,
                        errorMessage = null,
                        successMessage = message
                    )
                }
            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: DuplicateCategoryException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        nameError = exception.message
                    )
                }

            } catch (exception: IllegalArgumentException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = exception.message
                            ?: "Data kategori tidak valid."
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Gagal menyimpan kategori."
                    )
                }
            }
        }
    }

    fun deleteCategory() {
        val state = _uiState.value

        if (state.isProcessing) return

        val category = state.categoryToDelete ?: return

        _uiState.update {
            it.copy(
                isDeleting = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                repository.deleteCategory(
                    categoryId = category.id
                )

                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        categoryToDelete = null,
                        errorMessage = null,
                        successMessage =
                            "Kategori berhasil dihapus."
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: CategoryInUseException) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        categoryToDelete = null,
                        errorMessage = exception.message
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        categoryToDelete = null,
                        errorMessage =
                            "Gagal menghapus kategori."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                successMessage = null,
                errorMessage = null
            )
        }
    }
}