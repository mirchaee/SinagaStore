package com.sinagastore.app.presentation.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.ProductEntity
import com.sinagastore.app.data.repository.ProductManagementRepository
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField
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

data class ArchivedProductUiState(
    val products: List<ProductEntity> = emptyList(),
    val query: String = "",
    val selectedProduct: ProductEntity? = null,
    val isLoading: Boolean = true,
    val isRestoring: Boolean = false,
    val loadFailed: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val filteredProducts: List<ProductEntity>
        get() {
            val keyword = query.trim()

            if (keyword.isBlank()) return products

            return products.filter {
                it.name.contains(
                    keyword,
                    ignoreCase = true
                ) ||
                        it.code.contains(
                            keyword,
                            ignoreCase = true
                        ) ||
                        it.variant?.contains(
                            keyword,
                            ignoreCase = true
                        ) == true
            }
        }
}

@HiltViewModel
class ArchivedProductViewModel @Inject constructor(
    private val repository: ProductManagementRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArchivedProductUiState()
    )

    val uiState: StateFlow<ArchivedProductUiState> =
        _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadProducts()
    }

    fun loadProducts() {
        loadJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadFailed = false,
                errorMessage = null
            )
        }

        loadJob = viewModelScope.launch {
            repository.observeArchivedProducts()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat arsip barang."
                        )
                    }
                }
                .collect { products ->
                    _uiState.update { state ->
                        state.copy(
                            products = products,
                            isLoading = false,
                            loadFailed = false
                        )
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update {
            it.copy(query = value)
        }
    }

    fun openRestoreDialog(
        product: ProductEntity
    ) {
        if (_uiState.value.isRestoring) return

        _uiState.update {
            it.copy(
                selectedProduct = product,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeRestoreDialog() {
        if (_uiState.value.isRestoring) return

        _uiState.update {
            it.copy(selectedProduct = null)
        }
    }

    fun restoreProduct() {
        val state = _uiState.value

        if (state.isRestoring) return

        val product = state.selectedProduct ?: return

        _uiState.update {
            it.copy(
                isRestoring = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                repository.restoreProduct(
                    productId = product.id
                )

                _uiState.update {
                    it.copy(
                        selectedProduct = null,
                        isRestoring = false,
                        successMessage =
                            "${product.name} berhasil dipulihkan."
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        selectedProduct = null,
                        isRestoring = false,
                        errorMessage =
                            "Barang gagal dipulihkan."
                    )
                }
            }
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
}

@Composable
fun ArchivedProductScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArchivedProductViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val products = state.filteredProducts

    BackHandler(enabled = state.isRestoring) {
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(
                onClick = onBack,
                enabled = !state.isRestoring
            ) {
                Text("← Kembali")
            }

            Text(
                text = "Arsip Barang",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Pulihkan barang agar dapat digunakan kembali.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SinagaTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = "Cari Barang",
                placeholder = "Nama, kode, atau varian",
                type = SinagaFieldType.SEARCH,
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.successMessage?.let { message ->
            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor =
                        MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    TextButton(
                        onClick = viewModel::clearMessages
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }

        state.errorMessage?.let { message ->
            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor =
                        MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )

                    TextButton(
                        onClick = {
                            if (state.loadFailed) {
                                viewModel.loadProducts()
                            } else {
                                viewModel.clearMessages()
                            }
                        }
                    ) {
                        Text(
                            if (state.loadFailed) {
                                "Coba Lagi"
                            } else {
                                "Tutup"
                            }
                        )
                    }
                }
            }
        }

        when {
            state.isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.loadFailed -> Unit

            state.products.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Arsip Kosong",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Belum ada barang yang diarsipkan.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            products.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Barang tidak ditemukan.")

                        TextButton(
                            onClick = {
                                viewModel.onQueryChange("")
                            }
                        ) {
                            Text("Hapus Pencarian")
                        }
                    }
                }
            }

            else -> {
                item {
                    Text(
                        text = "${products.size} barang dalam arsip",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                items(
                    items = products,
                    key = { it.id }
                ) { product ->
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = product.code,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        product.variant?.let { variant ->
                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = variant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "Diarsipkan",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )

                        TextButton(
                            onClick = {
                                viewModel.openRestoreDialog(product)
                            },
                            enabled = !state.isRestoring
                        ) {
                            Text("Pulihkan Barang")
                        }
                    }
                }
            }
        }
    }

    state.selectedProduct?.let { product ->
        AlertDialog(
            onDismissRequest = viewModel::closeRestoreDialog,
            title = {
                Text("Pulihkan Barang")
            },
            text = {
                Text(
                    text = "Aktifkan kembali barang \"${product.name}\"?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::restoreProduct,
                    enabled = !state.isRestoring
                ) {
                    Text(
                        if (state.isRestoring) {
                            "Memulihkan..."
                        } else {
                            "Pulihkan"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::closeRestoreDialog,
                    enabled = !state.isRestoring
                ) {
                    Text("Batal")
                }
            }
        )
    }
}