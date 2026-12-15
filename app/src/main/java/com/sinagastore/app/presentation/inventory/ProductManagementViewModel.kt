package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.data.local.entity.PackEntity
import com.sinagastore.app.data.local.entity.ProductEntity
import com.sinagastore.app.data.local.entity.UnitEntity
import com.sinagastore.app.data.repository.ProductManagementRepository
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

data class ProductManagementUiState(
    val product: ProductEntity? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val units: List<UnitEntity> = emptyList(),
    val packs: List<PackEntity> = emptyList(),

    val code: String = "",
    val name: String = "",
    val variant: String = "",
    val categoryId: Long? = null,
    val minQty: String = "",

    val selectedPack: PackEntity? = null,
    val selectedUnitId: Long? = null,
    val factor: String = "",
    val price: String = "",
    val bulkMin: String = "",
    val bulkPrice: String = "",

    val showEditProduct: Boolean = false,
    val showPackForm: Boolean = false,
    val showArchiveDialog: Boolean = false,
    val packToDelete: PackEntity? = null,

    val isPackUsed: Boolean = false,
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false,
    val isArchived: Boolean = false,

    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val baseUnitName: String
        get() = units.firstOrNull {
            it.id == product?.baseUnitId
        }?.name ?: "-"

    val selectedCategoryName: String
        get() = categories.firstOrNull {
            it.id == categoryId
        }?.name ?: "Tanpa kategori"

    val selectedUnitName: String
        get() = units.firstOrNull {
            it.id == selectedUnitId
        }?.name ?: "Pilih satuan"

    val availableUnits: List<UnitEntity>
        get() = units.filter { unit ->
            unit.id != product?.baseUnitId &&
                    packs.none {
                        it.unitId == unit.id
                    }
        }

    val isBasePack: Boolean
        get() = selectedPack != null &&
                selectedPack.unitId == product?.baseUnitId

    val isEditingPack: Boolean
        get() = selectedPack != null
}

@HiltViewModel
class ProductManagementViewModel @Inject constructor(
    private val repository: ProductManagementRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Long =
        savedStateHandle.get<Long>("productId") ?: 0L

    private val _uiState = MutableStateFlow(
        ProductManagementUiState()
    )

    val uiState: StateFlow<ProductManagementUiState> =
        _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadProduct()
    }

    fun loadProduct() {
        loadJob?.cancel()

        if (productId <= 0L) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "ID barang tidak valid."
                )
            }

            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        loadJob = viewModelScope.launch {
            combine(
                repository.observeProduct(productId),
                repository.observeCategories(),
                repository.observeUnits(),
                repository.observePacks(productId)
            ) { product, categories, units, packs ->
                ProductManagementUiState(
                    product = product,
                    categories = categories,
                    units = units,
                    packs = packs,
                    isLoading = false
                )
            }.catch {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage =
                            "Gagal memuat informasi barang."
                    )
                }
            }.collect { result ->
                _uiState.update { state ->
                    state.copy(
                        product = result.product,
                        categories = result.categories,
                        units = result.units,
                        packs = result.packs,
                        isLoading = false,
                        errorMessage = if (result.product == null) {
                            "Barang tidak ditemukan."
                        } else {
                            state.errorMessage
                        }
                    )
                }
            }
        }
    }

    fun openEditProduct() {
        val state = _uiState.value
        val product = state.product ?: return

        if (state.isProcessing) return

        _uiState.update {
            it.copy(
                code = product.code,
                name = product.name,
                variant = product.variant.orEmpty(),
                categoryId = product.categoryId,
                minQty = product.minQty.toString(),
                showEditProduct = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeEditProduct() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                showEditProduct = false,
                errorMessage = null
            )
        }
    }

    fun onCodeChange(value: String) {
        _uiState.update {
            it.copy(
                code = value.uppercase(),
                errorMessage = null
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                name = value,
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

    fun onCategoryChange(value: Long?) {
        _uiState.update {
            it.copy(
                categoryId = value,
                errorMessage = null
            )
        }
    }

    fun onMinQtyChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    minQty = value,
                    errorMessage = null
                )
            }
        }
    }

    fun saveProduct() {
        val state = _uiState.value

        if (state.isProcessing || !state.showEditProduct) return

        val minQty = state.minQty.toLongOrNull()

        if (state.code.isBlank()) {
            showError("Kode barang wajib diisi.")
            return
        }

        if (state.name.isBlank()) {
            showError("Nama barang wajib diisi.")
            return
        }

        if (minQty == null || minQty < 0L) {
            showError("Stok minimum tidak valid.")
            return
        }

        executeAction(
            successMessage = "Barang berhasil diperbarui."
        ) {
            repository.updateProduct(
                productId = productId,
                code = state.code,
                name = state.name,
                variant = state.variant,
                categoryId = state.categoryId,
                minQty = minQty
            )
        }
    }

    fun openAddPack() {
        val state = _uiState.value

        if (state.isProcessing) return

        if (state.availableUnits.isEmpty()) {
            showError(
                "Tidak ada satuan tambahan yang tersedia. Tambahkan satuan baru terlebih dahulu."
            )
            return
        }

        _uiState.update {
            it.copy(
                selectedPack = null,
                selectedUnitId = null,
                factor = "",
                price = "",
                bulkMin = "",
                bulkPrice = "",
                isPackUsed = false,
                showPackForm = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun openEditPack(pack: PackEntity) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                isProcessing = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val used = repository.isPackUsed(pack.id)

                _uiState.update {
                    it.copy(
                        selectedPack = pack,
                        selectedUnitId = pack.unitId,
                        factor = pack.factor.toString(),
                        price = pack.price.toString(),
                        bulkMin = pack.bulkMin?.toString().orEmpty(),
                        bulkPrice = pack.bulkPrice?.toString().orEmpty(),
                        isPackUsed = used,
                        showPackForm = true,
                        isProcessing = false
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        errorMessage =
                            "Gagal memuat informasi kemasan."
                    )
                }
            }
        }
    }

    fun closePackForm() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                showPackForm = false,
                selectedPack = null,
                selectedUnitId = null,
                errorMessage = null
            )
        }
    }

    fun onPackUnitChange(value: Long) {
        _uiState.update {
            it.copy(
                selectedUnitId = value,
                errorMessage = null
            )
        }
    }

    fun onFactorChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    factor = value,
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
                    errorMessage = null
                )
            }
        }
    }

    fun onBulkMinChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    bulkMin = value,
                    errorMessage = null
                )
            }
        }
    }

    fun onBulkPriceChange(value: String) {
        if (value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(
                    bulkPrice = value,
                    errorMessage = null
                )
            }
        }
    }

    fun clearWholesale() {
        _uiState.update {
            it.copy(
                bulkMin = "",
                bulkPrice = "",
                errorMessage = null
            )
        }
    }

    fun savePack() {
        val state = _uiState.value

        if (state.isProcessing || !state.showPackForm) return

        val unitId = state.selectedUnitId
        val factor = state.factor.toLongOrNull()
        val price = state.price.toLongOrNull()

        if (unitId == null) {
            showError("Pilih satuan kemasan.")
            return
        }

        if (factor == null || factor <= 0L) {
            showError("Isi kemasan harus lebih dari nol.")
            return
        }

        if (price == null || price < 0L) {
            showError("Harga jual tidak valid.")
            return
        }

        val bulkMin = state.bulkMin.toLongOrNull()
        val bulkPrice = state.bulkPrice.toLongOrNull()

        if (
            state.bulkMin.isNotBlank() ||
            state.bulkPrice.isNotBlank()
        ) {
            if (bulkMin == null || bulkMin <= 0L) {
                showError("Minimum pembelian grosir tidak valid.")
                return
            }

            if (bulkPrice == null || bulkPrice < 0L) {
                showError("Harga grosir tidak valid.")
                return
            }

            if (bulkPrice > price) {
                showError(
                    "Harga grosir tidak boleh melebihi harga jual."
                )
                return
            }
        }

        val selectedPack = state.selectedPack

        executeAction(
            successMessage = if (selectedPack == null) {
                "Kemasan berhasil ditambahkan."
            } else {
                "Kemasan berhasil diperbarui."
            }
        ) {
            if (selectedPack == null) {
                repository.addPack(
                    productId = productId,
                    unitId = unitId,
                    factor = factor,
                    price = price,
                    bulkMin = bulkMin,
                    bulkPrice = bulkPrice
                )
            } else {
                repository.updatePack(
                    productId = productId,
                    packId = selectedPack.id,
                    factor = factor,
                    price = price,
                    bulkMin = bulkMin,
                    bulkPrice = bulkPrice
                )
            }
        }
    }

    fun openDeletePack(pack: PackEntity) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                packToDelete = pack,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeDeletePack() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                packToDelete = null,
                errorMessage = null
            )
        }
    }

    fun deletePack() {
        val pack = _uiState.value.packToDelete ?: return

        executeAction(
            successMessage = "Kemasan berhasil dihapus."
        ) {
            repository.deletePack(
                productId = productId,
                packId = pack.id
            )
        }
    }

    fun openArchiveDialog() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                showArchiveDialog = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeArchiveDialog() {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                showArchiveDialog = false,
                errorMessage = null
            )
        }
    }

    fun archiveProduct() {
        if (!_uiState.value.showArchiveDialog) return

        executeAction(
            successMessage = "Barang berhasil diarsipkan.",
            archived = true
        ) {
            repository.archiveProduct(productId)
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
        archived: Boolean = false,
        action: suspend () -> Unit
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                isProcessing = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                action()

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        showEditProduct = false,
                        showPackForm = false,
                        showArchiveDialog = false,
                        selectedPack = null,
                        packToDelete = null,
                        isArchived = archived,
                        successMessage = successMessage,
                        errorMessage = null
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                val message = when (exception) {
                    is IllegalArgumentException,
                    is IllegalStateException ->
                        exception.message

                    else -> null
                }

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        showArchiveDialog = false,
                        packToDelete = null,
                        errorMessage = message
                            ?: "Operasi gagal. Silakan coba lagi."
                    )
                }
            }
        }
    }
}