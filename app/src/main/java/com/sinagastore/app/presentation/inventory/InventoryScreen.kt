package com.sinagastore.app.presentation.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.local.dao.InventoryCatalogRow
import com.sinagastore.app.domain.repository.StockStatus
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun InventoryScreen(
    onAddProduct: () -> Unit,
    onCategory: () -> Unit,
    onUnit: () -> Unit,
    onStockOpname: () -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InventoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery
        .collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Inventaris",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Kelola barang dan persediaan toko.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!state.isLoading && state.errorMessage == null) {
            item {
                InventorySummaryCard(state)
            }
        }

        item {
            SinagaButton(
                text = "Tambah Barang",
                onClick = onAddProduct,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onCategory) {
                    Text("Kategori")
                }

                TextButton(onClick = onUnit) {
                    Text("Satuan")
                }

                TextButton(onClick = onStockOpname) {
                    Text("Stok Awal dan Opname")
                }
            }
        }

        item {
            SinagaTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                label = "Cari Barang",
                placeholder = "Nama, kode, kategori, atau satuan",
                type = SinagaFieldType.SEARCH,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            InventoryDropdownFilters(
                state = state,
                onCategorySelected = viewModel::onCategorySelected,
                onSortSelected = viewModel::onSortSelected
            )
        }

        item {
            Text(
                text = "Status Stok",
                style = MaterialTheme.typography.labelLarge
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = {
                            viewModel.onFilterSelected(filter)
                        },
                        label = {
                            Text(filter.label)
                        }
                    )
                }
            }
        }

        if (
            searchQuery.isNotBlank() ||
            state.selectedCategoryId != null ||
            state.selectedFilter != InventoryFilter.ALL ||
            state.selectedSort != InventorySort.NAME_ASC
        ) {
            item {
                TextButton(
                    onClick = viewModel::resetFilters
                ) {
                    Text("Reset Pencarian dan Filter")
                }
            }
        }

        when {
            state.isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.errorMessage != null -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage
                                ?: "Gagal memuat inventaris.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            state.totalProducts == 0 -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum Ada Barang",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Tambahkan barang pertama untuk mulai mengelola persediaan."
                        )
                    }
                }
            }

            state.products.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Barang Tidak Ditemukan",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Coba gunakan filter atau kata kunci lain."
                        )

                        TextButton(
                            onClick = viewModel::resetFilters
                        ) {
                            Text("Reset Filter")
                        }
                    }
                }
            }

            else -> {
                item {
                    Text(
                        text = "${state.products.size} dari ${state.totalProducts} barang",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(
                    items = state.products,
                    key = { it.id }
                ) { product ->
                    InventoryProductCard(
                        product = product,
                        onClick = {
                            onProductClick(product.code)
                        }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InventoryDropdownFilters(
    state: InventoryUiState,
    onCategorySelected: (Long?) -> Unit,
    onSortSelected: (InventorySort) -> Unit
) {
    var categoryExpanded by remember {
        mutableStateOf(false)
    }

    var sortExpanded by remember {
        mutableStateOf(false)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.weight(1f)
        ) {
            OutlinedButton(
                onClick = {
                    categoryExpanded = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${state.selectedCategoryName} ▾",
                    maxLines = 2
                )
            }

            DropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = {
                    categoryExpanded = false
                }
            ) {
                DropdownMenuItem(
                    text = {
                        Text("Semua Kategori")
                    },
                    onClick = {
                        onCategorySelected(null)
                        categoryExpanded = false
                    }
                )

                state.categories.forEach { category ->
                    DropdownMenuItem(
                        text = {
                            Text(category.name)
                        },
                        onClick = {
                            onCategorySelected(category.id)
                            categoryExpanded = false
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier.weight(1f)
        ) {
            OutlinedButton(
                onClick = {
                    sortExpanded = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${state.selectedSort.label} ▾",
                    maxLines = 2
                )
            }

            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = {
                    sortExpanded = false
                }
            ) {
                InventorySort.entries.forEach { sort ->
                    DropdownMenuItem(
                        text = {
                            Text(sort.label)
                        },
                        onClick = {
                            onSortSelected(sort)
                            sortExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InventorySummaryCard(
    state: InventoryUiState
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Ringkasan Inventaris",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Total Nilai Persediaan",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = CurrencyFormatter.format(
                state.totalStockValue
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InventorySummaryItem(
                title = "Total Barang",
                value = state.totalProducts,
                modifier = Modifier.weight(1f)
            )

            InventorySummaryItem(
                title = "Tersedia",
                value = state.availableProducts,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InventorySummaryItem(
                title = "Menipis",
                value = state.lowStockProducts,
                modifier = Modifier.weight(1f)
            )

            InventorySummaryItem(
                title = "Habis",
                value = state.emptyProducts,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InventorySummaryItem(
                title = "Belum Didata",
                value = state.untrackedProducts,
                modifier = Modifier.weight(1f)
            )

            InventorySummaryItem(
                title = "Perlu Diperiksa",
                value = state.negativeStockProducts,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InventorySummaryItem(
    title: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun InventoryProductCard(
    product: InventoryCatalogRow,
    onClick: () -> Unit
) {
    val status = product.getStockStatus()

    val statusText = when (status) {
        StockStatus.AVAILABLE -> "Tersedia"
        StockStatus.LOW -> "Stok Menipis"
        StockStatus.EMPTY -> "Stok Habis"
        StockStatus.UNTRACKED -> "Belum Didata"
        StockStatus.NEGATIVE -> "Perlu Diperiksa"
        else -> "Tidak Diketahui"
    }

    val statusColor = when (status) {
        StockStatus.AVAILABLE ->
            MaterialTheme.colorScheme.primary

        StockStatus.LOW ->
            MaterialTheme.colorScheme.tertiary

        StockStatus.EMPTY,
        StockStatus.NEGATIVE ->
            MaterialTheme.colorScheme.error

        else ->
            MaterialTheme.colorScheme.onSurfaceVariant
    }

    SinagaCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = product.displayName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "›",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = "${product.code} · ${product.categoryName ?: "Tanpa kategori"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = product.price?.let {
                "${CurrencyFormatter.format(it)} / ${product.unitName}"
            } ?: "Harga belum diatur",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Stok",
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = product.qty?.let {
                        "${CurrencyFormatter.formatNumber(it)} ${product.unitName}"
                    } ?: "-",
                    style = MaterialTheme.typography.titleMedium,
                    color = statusColor
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Stok Minimum",
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "${CurrencyFormatter.formatNumber(product.minQty)} ${product.unitName}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = statusColor
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Nilai Persediaan",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = product.stockValue?.let {
                CurrencyFormatter.format(it)
            } ?: "Belum didata",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Lihat Detail Barang →",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}