package com.sinagastore.app.presentation.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.repository.StockOperationProduct
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun StockOperationScreen(
    onBack: () -> Unit,
    onProductSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StockOperationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val products = state.filteredProducts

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
                onClick = onBack
            ) {
                Text("← Kembali")
            }

            Text(
                text = "Stok Barang",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Catat stok awal dan lakukan pemeriksaan fisik barang.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SinagaCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Ringkasan Pendataan",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Sudah Didata",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = state.trackedCount.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Belum Didata",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = state.untrackedCount.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item {
            SinagaTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                label = "Cari Barang",
                placeholder = "Nama atau kode barang",
                type = SinagaFieldType.SEARCH,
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
                StockOperationFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.filter == filter,
                        onClick = {
                            viewModel.onFilterChange(filter)
                        },
                        label = {
                            Text(filter.label)
                        }
                    )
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

            state.loadFailed -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage
                                ?: "Gagal memuat data.",
                            color = MaterialTheme.colorScheme.error
                        )

                        TextButton(
                            onClick = viewModel::loadData
                        ) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }

            products.isEmpty() -> {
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
                            text = "Periksa pencarian atau filter barang.",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        TextButton(
                            onClick = {
                                viewModel.onSearchChange("")
                                viewModel.onFilterChange(
                                    StockOperationFilter.ALL
                                )
                            }
                        ) {
                            Text("Hapus Filter")
                        }
                    }
                }
            }

            else -> {
                item {
                    Text(
                        text = "${products.size} barang",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(
                    items = products,
                    key = { it.id }
                ) { product ->
                    StockOperationItem(
                        product = product,
                        onClick = {
                            onProductSelected(product.id)
                        }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StockOperationItem(
    product: StockOperationProduct,
    onClick: () -> Unit
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Text(
            text = product.displayName,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = product.code,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        if (product.isTracked) {
            Text(
                text = "Stok Sistem",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = product.quantity?.let {
                    "${CurrencyFormatter.formatNumber(it)} ${product.unitName}"
                } ?: "-",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = product.stockValue?.let {
                    CurrencyFormatter.format(it)
                } ?: "-",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Lakukan Stok Opname →",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Text(
                text = "Stok Belum Didata",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.tertiary
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Catat Stok Awal →",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}