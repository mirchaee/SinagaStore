package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.repository.AddProductRepository
import com.sinagastore.app.data.repository.DuplicateProductCodeException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddProductViewModel @Inject constructor(
    private val repository: AddProductRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddProductUiState()
    )

    val uiState: StateFlow<AddProductUiState> =
        _uiState.asStateFlow()

    private var referenceJob: Job? = null

    init {
        loadReferenceData()
    }

    fun loadReferenceData() {
        referenceJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        referenceJob = viewModelScope.launch {
            combine(
                repository.observeCategories(),
                repository.observeUnits()
            ) { categories, units ->
                categories to units
            }.catch {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage =
                            "Gagal memuat kategori dan satuan."
                    )
                }
            }.collect { (categories, units) ->
                _uiState.update { state ->
                    state.copy(
                        categories = categories,
                        units = units,
                        categoryId = state.categoryId?.takeIf { id ->
                            categories.any { it.id == id }
                        },
                        baseUnitId = state.baseUnitId?.takeIf { id ->
                            units.any { it.id == id }
                        },
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onCodeChange(value: String) {
        _uiState.update {
            it.copy(
                code = value.uppercase(),
                codeError = null,
                errorMessage = null
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun onVariantChange(value: String) {
        _uiState.update {
            it.copy(
                variant = value,
                errorMessage = null
            )
        }
    }

    fun onCategoryChange(categoryId: Long?) {
        _uiState.update {
            it.copy(
                categoryId = categoryId,
                errorMessage = null
            )
        }
    }

    fun onUnitChange(unitId: Long) {
        _uiState.update {
            it.copy(
                baseUnitId = unitId,
                unitError = null,
                errorMessage = null
            )
        }
    }

    fun onMinQtyChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    minQty = value,
                    minQtyError = null,
                    errorMessage = null
                )
            }
        }
    }

    fun onPriceChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    price = value,
                    priceError = null,
                    errorMessage = null
                )
            }
        }
    }

    private fun validate(
        state: AddProductUiState
    ): Boolean {
        val codeError = when {
            state.code.isBlank() ->
                "Kode barang wajib diisi."

            else -> null
        }

        val nameError = when {
            state.name.isBlank() ->
                "Nama barang wajib diisi."

            else -> null
        }

        val unitError = when {
            state.selectedUnit == null ->
                "Pilih satuan dasar barang."

            else -> null
        }

        val minQty = state.minQty.toLongOrNull()

        val minQtyError = when {
            state.minQty.isBlank() ->
                "Stok minimum wajib diisi."

            minQty == null || minQty < 0L ->
                "Stok minimum tidak valid."

            else -> null
        }

        val price = state.price.toLongOrNull()

        val priceError = when {
            state.price.isBlank() ->
                "Harga jual wajib diisi."

            price == null || price < 0L ->
                "Harga jual tidak valid."

            else -> null
        }

        _uiState.update {
            it.copy(
                codeError = codeError,
                nameError = nameError,
                unitError = unitError,
                minQtyError = minQtyError,
                priceError = priceError
            )
        }

        return codeError == null &&
                nameError == null &&
                unitError == null &&
                minQtyError == null &&
                priceError == null
    }

    fun saveProduct() {
        val state = _uiState.value

        if (!state.canSave) return

        if (!validate(state)) return

        val unitId = state.baseUnitId ?: return
        val minQty = state.minQty.toLongOrNull() ?: return
        val price = state.price.toLongOrNull() ?: return

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                repository.addProduct(
                    code = state.code,
                    name = state.name,
                    variant = state.variant,
                    categoryId = state.categoryId,
                    baseUnitId = unitId,
                    minQty = minQty,
                    price = price
                )

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isSaved = true
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: DuplicateProductCodeException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        codeError = "Kode barang sudah digunakan."
                    )
                }
            } catch (exception: IllegalArgumentException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = exception.message
                            ?: "Data barang tidak valid."
                    )
                }
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Gagal menyimpan barang. Silakan coba lagi."
                    )
                }
            }
        }
    }
}