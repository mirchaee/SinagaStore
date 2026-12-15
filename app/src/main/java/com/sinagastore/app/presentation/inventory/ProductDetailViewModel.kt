package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.repository.ProductDetail
import com.sinagastore.app.data.repository.ProductDetailRepository
import com.sinagastore.app.domain.repository.StockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductDetailUiState(
    val detail: ProductDetail? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val stockStatus: StockStatus
        get() {
            val currentDetail = detail
                ?: return StockStatus.UNTRACKED

            val quantity = currentDetail.quantity
                ?: return StockStatus.UNTRACKED

            return when {
                quantity < 0L ->
                    StockStatus.NEGATIVE

                quantity == 0L ->
                    StockStatus.EMPTY

                quantity <= currentDetail.product.minQty ->
                    StockStatus.LOW

                else ->
                    StockStatus.AVAILABLE
            }
        }
}

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val repository: ProductDetailRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProductDetailUiState()
    )

    val uiState: StateFlow<ProductDetailUiState> =
        _uiState.asStateFlow()

    private val productCode: String =
        savedStateHandle.get<String>("productCode").orEmpty()

    private var detailJob: Job? = null

    init {
        loadProductDetail()
    }

    fun loadProductDetail() {
        detailJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        detailJob = viewModelScope.launch {
            try {
                if (productCode.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Kode barang tidak valid."
                        )
                    }

                    return@launch
                }

                val productId =
                    savedStateHandle.get<Long>("productId")
                        ?: repository.getProductIdByCode(
                            code = productCode
                        )

                if (productId == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            detail = null,
                            errorMessage = "Barang tidak ditemukan."
                        )
                    }

                    return@launch
                }

                savedStateHandle["productId"] = productId

                repository.observeProductDetail(
                    productId = productId
                ).collect { detail ->

                    if (detail == null) {
                        _uiState.update {
                            it.copy(
                                detail = null,
                                isLoading = false,
                                errorMessage =
                                    "Barang tidak ditemukan."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                detail = detail,
                                isLoading = false,
                                errorMessage = null
                            )
                        }
                    }
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        detail = null,
                        isLoading = false,
                        errorMessage =
                            "Gagal memuat detail barang."
                    )
                }
            }
        }
    }
}