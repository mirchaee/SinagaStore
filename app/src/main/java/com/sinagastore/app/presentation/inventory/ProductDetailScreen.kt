package com.sinagastore.app.presentation.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.repository.ProductDetail
import com.sinagastore.app.data.repository.ProductPackDetail
import com.sinagastore.app.domain.repository.StockStatus
import com.sinagastore.app.ui.component.SinagaCard

@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val detail = state.detail

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TextButton(
                onClick = onBack
            ) {
                Text(text = "← Kembali")
            }

            Text(
                text = "Detail Barang",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Informasi barang dan kondisi persediaan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when {
            state.isLoading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.errorMessage != null || detail == null -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Detail Barang Tidak Tersedia",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = state.errorMessage
                                ?: "Barang tidak ditemukan.",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        TextButton(
                            onClick = viewModel::loadProductDetail
                        ) {
                            Text(text = "Coba Lagi")
                        }
                    }
                }
            }

            else -> {
                item {
                    ProductIdentityCard(
                        detail = detail
                    )
                }

                item {
                    ProductStockCard(
                        detail = detail,
                        stockStatus = state.stockStatus
                    )
                }

                item {
                    ProductPriceCard(
                        detail = detail
                    )
                }

                item {
                    Column {
                        Text(
                            text = "Kemasan dan Harga",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${detail.packs.size} kemasan tersedia",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (detail.packs.isEmpty()) {
                    item {
                        SinagaCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada data kemasan.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(
                        items = detail.packs,
                        key = { it.pack.id }
                    ) { pack ->
                        ProductPackCard(
                            detail = pack,
                            baseUnitName = detail.baseUnitName
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProductIdentityCard(
    detail: ProductDetail
) {
    val product = detail.product

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = product.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        product.variant?.takeIf {
            it.isNotBlank()
        }?.let { variant ->
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = variant,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        ProductDetailRow(
            label = "Kode Barang",
            value = product.code
        )

        ProductDetailRow(
            label = "Kategori",
            value = detail.categoryName ?: "Tanpa kategori"
        )

        ProductDetailRow(
            label = "Satuan Dasar",
            value = detail.baseUnitName
        )

        ProductDetailRow(
            label = "Status Barang",
            value = if (product.archived) {
                "Diarsipkan"
            } else {
                "Aktif"
            }
        )
    }
}

@Composable
private fun ProductStockCard(
    detail: ProductDetail,
    stockStatus: StockStatus
) {
    val statusText = when (stockStatus) {
        StockStatus.AVAILABLE -> "Tersedia"
        StockStatus.LOW -> "Stok Menipis"
        StockStatus.EMPTY -> "Stok Habis"
        StockStatus.UNTRACKED -> "Belum Didata"
        StockStatus.NEGATIVE -> "Perlu Diperiksa"
        else -> "Tidak Diketahui"
    }

    val statusColor = when (stockStatus) {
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
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Persediaan",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Stok Saat Ini",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = detail.quantity?.let {
                "${CurrencyFormatter.formatNumber(it)} ${detail.baseUnitName}"
            } ?: "Belum didata",
            style = MaterialTheme.typography.headlineSmall,
            color = statusColor
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = statusColor
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        ProductDetailRow(
            label = "Stok Minimum",
            value = "${CurrencyFormatter.formatNumber(detail.product.minQty)} ${detail.baseUnitName}"
        )

        ProductDetailRow(
            label = "Nilai Persediaan",
            value = detail.stockValue?.let {
                CurrencyFormatter.format(it)
            } ?: "Belum didata"
        )
    }
}

@Composable
private fun ProductPriceCard(
    detail: ProductDetail
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Harga Jual Dasar",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = detail.basePrice?.let {
                CurrencyFormatter.format(it)
            } ?: "Belum diatur",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Per ${detail.baseUnitName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProductPackCard(
    detail: ProductPackDetail,
    baseUnitName: String
) {
    val pack = detail.pack

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = detail.unitName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = if (detail.isBaseUnit) {
                "Satuan dasar"
            } else {
                "Kemasan tambahan"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        ProductDetailRow(
            label = "Isi Kemasan",
            value = "${CurrencyFormatter.formatNumber(pack.factor)} $baseUnitName"
        )

        ProductDetailRow(
            label = "Harga Jual",
            value = CurrencyFormatter.format(pack.price)
        )

        val bulkMin = pack.bulkMin
        val bulkPrice = pack.bulkPrice

        if (bulkMin != null && bulkPrice != null) {
            ProductDetailRow(
                label = "Minimum Grosir",
                value = "${CurrencyFormatter.formatNumber(bulkMin)} ${detail.unitName}"
            )

            ProductDetailRow(
                label = "Harga Grosir",
                value = CurrencyFormatter.format(bulkPrice)
            )
        } else {
            ProductDetailRow(
                label = "Harga Grosir",
                value = "Belum diatur"
            )
        }
    }
}

@Composable
private fun ProductDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}