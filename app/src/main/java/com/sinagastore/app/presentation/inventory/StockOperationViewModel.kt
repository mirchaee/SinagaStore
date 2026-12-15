package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.InspectionEntity
import com.sinagastore.app.data.repository.StockOperationProduct
import com.sinagastore.app.data.repository.StockOperationRepository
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

enum class StockOperationFilter(
    val label: String
) {
    ALL("Semua"),
    UNTRACKED("Belum Didata"),
    TRACKED("Sudah Didata")
}

data class StockOperationUiState(
    val products: List<StockOperationProduct> = emptyList(),
    val inspections: List<InspectionEntity> = emptyList(),
    val searchQuery: String = "",
    val filter: StockOperationFilter = StockOperationFilter.ALL,
    val productId: Long? = null,

    val openingQty: String = "",
    val openingCost: String = "",
    val countedQty: String = "",
    val expectedSnapshot: Long? = null,
    val adjustmentReason: String = "",
    val fallbackCost: String = "",

    val showOpeningConfirmation: Boolean = false,
    val showInspectionConfirmation: Boolean = false,
    val showAdjustmentConfirmation: Boolean = false,

    val isLoading: Boolean = true,
    val inspectionsLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadFailed: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val selectedProduct: StockOperationProduct?
        get() = products.firstOrNull {
            it.id == productId
        }

    val filteredProducts: List<StockOperationProduct>
        get() {
            val keyword = searchQuery.trim()

            return products.filter { product ->
                val matchesSearch = keyword.isBlank() ||
                        product.displayName.contains(
                            keyword,
                            ignoreCase = true
                        ) ||
                        product.code.contains(
                            keyword,
                            ignoreCase = true
                        )

                val matchesFilter = when (filter) {
                    StockOperationFilter.ALL -> true

                    StockOperationFilter.UNTRACKED ->
                        !product.isTracked

                    StockOperationFilter.TRACKED ->
                        product.isTracked
                }

                matchesSearch && matchesFilter
            }
        }

    val trackedCount: Int
        get() = products.count { it.isTracked }

    val untrackedCount: Int
        get() = products.count { !it.isTracked }

    val openingValue: Long?
        get() {
            val qty = openingQty.toLongOrNull() ?: return null
            val cost = openingCost.toLongOrNull() ?: return null

            return try {
                Math.multiplyExact(qty, cost)
            } catch (exception: ArithmeticException) {
                null
            }
        }

    val latestInspection: InspectionEntity?
        get() = inspections.maxWithOrNull(
            compareBy<InspectionEntity> { it.atMs }
                .thenBy { it.id }
        )

    val pendingInspection: InspectionEntity?
        get() = latestInspection?.takeIf {
            it.adjustmentId == null &&
                    it.expected != it.counted &&
                    it.expected == selectedProduct?.quantity
        }

    val difference: Long?
        get() {
            val counted = countedQty.toLongOrNull()
                ?: return null

            val expected = expectedSnapshot
                ?: selectedProduct?.quantity
                ?: return null

            return try {
                Math.subtractExact(counted, expected)
            } catch (exception: ArithmeticException) {
                null
            }
        }
}

@HiltViewModel
class StockOperationViewModel @Inject constructor(
    private val repository: StockOperationRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Long? =
        savedStateHandle.get<Long>("productId")

    private val _uiState = MutableStateFlow(
        StockOperationUiState(
            productId = productId,
            inspectionsLoading = productId != null
        )
    )

    val uiState: StateFlow<StockOperationUiState> =
        _uiState.asStateFlow()

    private var productJob: Job? = null
    private var inspectionJob: Job? = null

    init {
        loadData()
    }

    fun loadData() {
        productJob?.cancel()
        inspectionJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                inspectionsLoading = productId != null,
                loadFailed = false,
                errorMessage = null
            )
        }

        productJob = viewModelScope.launch {
            repository.observeProducts()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat persediaan."
                        )
                    }
                }
                .collect { products ->
                    _uiState.update { state ->
                        state.copy(
                            products = products,
                            isLoading = false
                        )
                    }
                }
        }

        val id = productId ?: return

        inspectionJob = viewModelScope.launch {
            repository.observeInspections(id)
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            inspectionsLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat hasil pemeriksaan."
                        )
                    }
                }
                .collect { inspections ->
                    _uiState.update { state ->
                        state.copy(
                            inspections = inspections,
                            inspectionsLoading = false
                        )
                    }
                }
        }
    }

    fun onSearchChange(value: String) {
        _uiState.update {
            it.copy(searchQuery = value)
        }
    }

    fun onFilterChange(value: StockOperationFilter) {
        _uiState.update {
            it.copy(filter = value)
        }
    }

    fun onOpeningQtyChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    openingQty = value,
                    errorMessage = null
                )
            }
        }
    }

    fun onOpeningCostChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    openingCost = value,
                    errorMessage = null
                )
            }
        }
    }

    fun onCountedQtyChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    countedQty = value,
                    expectedSnapshot = if (value.isBlank()) {
                        null
                    } else {
                        it.expectedSnapshot
                            ?: it.selectedProduct?.quantity
                    },
                    errorMessage = null
                )
            }
        }
    }

    fun onReasonChange(value: String) {
        _uiState.update {
            it.copy(
                adjustmentReason = value,
                errorMessage = null
            )
        }
    }

    fun onFallbackCostChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    fallbackCost = value,
                    errorMessage = null
                )
            }
        }
    }

    fun resetCount() {
        _uiState.update {
            it.copy(
                countedQty = "",
                expectedSnapshot = null,
                errorMessage = null
            )
        }
    }

    fun openOpeningConfirmation() {
        val state = _uiState.value

        val quantity = state.openingQty.toLongOrNull()
        val cost = state.openingCost.toLongOrNull()

        if (state.isSaving) return

        if (quantity == null || quantity <= 0L) {
            showError("Jumlah stok awal harus lebih dari nol.")
            return
        }

        if (cost == null || cost < 0L) {
            showError("Harga modal tidak valid.")
            return
        }

        if (state.openingValue == null) {
            showError("Nilai persediaan terlalu besar.")
            return
        }

        _uiState.update {
            it.copy(
                showOpeningConfirmation = true,
                errorMessage = null
            )
        }
    }

    fun saveOpeningStock() {
        val state = _uiState.value

        if (!state.showOpeningConfirmation) return

        val id = state.productId ?: return
        val qty = state.openingQty.toLongOrNull() ?: return
        val cost = state.openingCost.toLongOrNull() ?: return

        executeAction(
            successMessage = "Stok awal berhasil dicatat."
        ) {
            repository.saveOpeningStock(
                productId = id,
                quantity = qty,
                unitCost = cost
            )
        }
    }

    fun openInspectionConfirmation() {
        val state = _uiState.value

        if (state.isSaving) return

        val counted = state.countedQty.toLongOrNull()

        if (counted == null || counted < 0L) {
            showError("Masukkan jumlah stok fisik yang valid.")
            return
        }

        if (
            state.expectedSnapshot == null ||
            state.expectedSnapshot != state.selectedProduct?.quantity
        ) {
            showError(
                "Stok sistem berubah. Tekan Hitung Ulang."
            )
            return
        }

        if (state.difference == null) {
            showError("Selisih stok tidak valid.")
            return
        }

        _uiState.update {
            it.copy(
                showInspectionConfirmation = true,
                errorMessage = null
            )
        }
    }

    fun saveInspection() {
        val state = _uiState.value

        if (!state.showInspectionConfirmation) return

        val id = state.productId ?: return
        val expected = state.expectedSnapshot ?: return
        val counted = state.countedQty.toLongOrNull() ?: return

        executeAction(
            successMessage = if (counted == expected) {
                "Pemeriksaan selesai. Stok sudah sesuai."
            } else {
                "Hasil pemeriksaan disimpan. Penyesuaian menunggu persetujuan."
            }
        ) {
            repository.saveInspection(
                productId = id,
                expected = expected,
                counted = counted
            )
        }
    }

    fun openAdjustmentConfirmation() {
        val state = _uiState.value

        if (state.isSaving) return

        val inspection = state.pendingInspection ?: return

        if (state.adjustmentReason.isBlank()) {
            showError("Alasan penyesuaian wajib diisi.")
            return
        }

        if (inspection.expected == 0L) {
            val cost = state.fallbackCost.toLongOrNull()

            if (cost == null || cost < 0L) {
                showError("Masukkan harga modal barang.")
                return
            }
        }

        _uiState.update {
            it.copy(
                showAdjustmentConfirmation = true,
                errorMessage = null
            )
        }
    }

    fun approveAdjustment() {
        val state = _uiState.value

        if (!state.showAdjustmentConfirmation) return

        val inspection = state.pendingInspection ?: run {
            closeConfirmation()
            showError("Data pemeriksaan sudah berubah.")
            return
        }

        executeAction(
            successMessage = "Penyesuaian stok berhasil disimpan."
        ) {
            repository.approveAdjustment(
                inspectionId = inspection.id,
                reason = state.adjustmentReason,
                fallbackUnitCost = state.fallbackCost.toLongOrNull()
            )
        }
    }

    fun closeConfirmation() {
        if (_uiState.value.isSaving) return

        _uiState.update {
            it.copy(
                showOpeningConfirmation = false,
                showInspectionConfirmation = false,
                showAdjustmentConfirmation = false
            )
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                successMessage = null
            )
        }
    }

    private fun showError(message: String) {
        _uiState.update {
            it.copy(
                errorMessage = message,
                successMessage = null
            )
        }
    }

    private fun executeAction(
        successMessage: String,
        action: suspend () -> Unit
    ) {
        if (_uiState.value.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                action()

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        openingQty = "",
                        openingCost = "",
                        countedQty = "",
                        expectedSnapshot = null,
                        adjustmentReason = "",
                        fallbackCost = "",
                        showOpeningConfirmation = false,
                        showInspectionConfirmation = false,
                        showAdjustmentConfirmation = false,
                        successMessage = successMessage,
                        errorMessage = null
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                val message = when (exception) {
                    is ArithmeticException ->
                        "Nilai transaksi terlalu besar."

                    is IllegalArgumentException,
                    is IllegalStateException ->
                        exception.message

                    else -> null
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showOpeningConfirmation = false,
                        showInspectionConfirmation = false,
                        showAdjustmentConfirmation = false,
                        errorMessage = message
                            ?: "Gagal menyimpan data stok."
                    )
                }
            }
        }
    }
}