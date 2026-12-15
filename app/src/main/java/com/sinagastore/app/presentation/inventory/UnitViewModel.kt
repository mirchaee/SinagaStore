package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.UnitEntity
import com.sinagastore.app.data.repository.DuplicateUnitException
import com.sinagastore.app.data.repository.UnitInUseException
import com.sinagastore.app.data.repository.UnitRepository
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
class UnitViewModel @Inject constructor(
    private val repository: UnitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UnitUiState()
    )

    val uiState: StateFlow<UnitUiState> =
        _uiState.asStateFlow()

    private var unitJob: Job? = null

    init {
        loadUnits()
    }

    fun loadUnits() {
        unitJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadFailed = false,
                errorMessage = null
            )
        }

        unitJob = viewModelScope.launch {
            repository.observeUnits()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat data satuan."
                        )
                    }
                }
                .collect { units ->
                    _uiState.update { state ->
                        state.copy(
                            units = units,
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

    fun onUnitNameChange(value: String) {
        _uiState.update {
            it.copy(
                unitName = value,
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun openAddDialog() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedUnit = null,
                unitName = "",
                showFormDialog = true,
                nameError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun openEditDialog(
        unit: UnitEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedUnit = unit,
                unitName = unit.name,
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
                selectedUnit = null,
                unitName = "",
                showFormDialog = false,
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun openDeleteDialog(
        unit: UnitEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                unitToDelete = unit,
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
                unitToDelete = null,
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
                "Nama satuan wajib diisi."

            name.trim().length > 50 ->
                "Nama satuan maksimal 50 karakter."

            else -> null
        }

        _uiState.update {
            it.copy(
                nameError = error
            )
        }

        return error == null
    }

    fun saveUnit() {
        val state = _uiState.value

        if (!state.canSave) return

        if (!state.showFormDialog) return

        val name = state.unitName.trim()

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
                val selectedUnit = state.selectedUnit

                val message = if (selectedUnit == null) {
                    repository.addUnit(
                        name = name
                    )

                    "Satuan berhasil ditambahkan."
                } else {
                    repository.updateUnit(
                        unitId = selectedUnit.id,
                        name = name
                    )

                    "Satuan berhasil diperbarui."
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showFormDialog = false,
                        selectedUnit = null,
                        unitName = "",
                        nameError = null,
                        errorMessage = null,
                        successMessage = message
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: DuplicateUnitException) {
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
                            ?: "Data satuan tidak valid."
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Gagal menyimpan satuan."
                    )
                }
            }
        }
    }

    fun deleteUnit() {
        val state = _uiState.value

        if (state.isProcessing) return

        val unit = state.unitToDelete ?: return

        _uiState.update {
            it.copy(
                isDeleting = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                repository.deleteUnit(
                    unitId = unit.id
                )

                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        unitToDelete = null,
                        errorMessage = null,
                        successMessage =
                            "Satuan berhasil dihapus."
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: UnitInUseException) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        unitToDelete = null,
                        errorMessage = exception.message
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        unitToDelete = null,
                        errorMessage =
                            "Gagal menghapus satuan."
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