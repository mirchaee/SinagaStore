package com.sinagastore.app.presentation.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.local.entity.InspectionEntity
import com.sinagastore.app.data.repository.StockOperationProduct
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun StockFormScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StockOperationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val product = state.selectedProduct

    val pending = state.pendingInspection

    BackHandler(enabled = state.isSaving) {
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TextButton(
                onClick = onBack,
                enabled = !state.isSaving
            ) {
                Text("← Kembali")
            }

            Text(
                text = when {
                    product == null -> "Persediaan Barang"
                    product.isTracked -> "Stok Opname"
                    else -> "Stok Awal"
                },
                style = MaterialTheme.typography.headlineMedium
            )
        }

        when {
            state.isLoading || state.inspectionsLoading -> {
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

            state.loadFailed || product == null -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage
                                ?: "Barang tidak tersedia.",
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

            else -> {
                item {
                    StockProductInformation(
                        product = product
                    )
                }

                state.successMessage?.let { message ->
                    item {
                        StockMessageCard(
                            message = message,
                            isError = false,
                            onDismiss = viewModel::clearMessages
                        )
                    }
                }

                state.errorMessage?.let { message ->
                    item {
                        StockMessageCard(
                            message = message,
                            isError = true,
                            onDismiss = viewModel::clearMessages
                        )
                    }
                }

                if (!product.isTracked) {
                    item {
                        OpeningStockForm(
                            product = product,
                            state = state,
                            viewModel = viewModel
                        )
                    }
                } else {
                    item {
                        CurrentStockInformation(
                            product = product
                        )
                    }

                    if (pending != null) {
                        item {
                            StockAdjustmentForm(
                                inspection = pending,
                                product = product,
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    } else {
                        item {
                            StockInspectionForm(
                                product = product,
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }

                    state.latestInspection?.let { inspection ->
                        item {
                            LatestInspectionCard(
                                inspection = inspection,
                                unitName = product.unitName
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }

    if (state.showOpeningConfirmation && product != null) {
        StockConfirmationDialog(
            title = "Konfirmasi Stok Awal",
            message = "Catat stok awal sebanyak " +
                    "${state.openingQty} ${product.unitName} " +
                    "dengan nilai persediaan " +
                    "${CurrencyFormatter.format(state.openingValue ?: 0L)}? " +
                    "Stok awal hanya dapat dicatat satu kali.",
            confirmText = "Simpan",
            isSaving = state.isSaving,
            onConfirm = viewModel::saveOpeningStock,
            onDismiss = viewModel::closeConfirmation
        )
    }

    if (state.showInspectionConfirmation && product != null) {
        StockConfirmationDialog(
            title = "Konfirmasi Pemeriksaan",
            message = "Stok sistem ${state.expectedSnapshot} " +
                    "${product.unitName}, stok fisik " +
                    "${state.countedQty} ${product.unitName}. " +
                    "Simpan hasil pemeriksaan?",
            confirmText = "Simpan",
            isSaving = state.isSaving,
            onConfirm = viewModel::saveInspection,
            onDismiss = viewModel::closeConfirmation
        )
    }

    if (
        state.showAdjustmentConfirmation &&
        pending != null &&
        product != null
    ) {
        StockConfirmationDialog(
            title = "Setujui Penyesuaian",
            message = "Ubah stok dari ${pending.expected} " +
                    "menjadi ${pending.counted} " +
                    "${product.unitName}?\n\n" +
                    "Alasan penyesuaian\n${state.adjustmentReason}",
            confirmText = "Setujui",
            isSaving = state.isSaving,
            onConfirm = viewModel::approveAdjustment,
            onDismiss = viewModel::closeConfirmation
        )
    }
}

@Composable
private fun StockProductInformation(
    product: StockOperationProduct
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = product.displayName,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = product.code,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Satuan dasar ${product.unitName}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun OpeningStockForm(
    product: StockOperationProduct,
    state: StockOperationUiState,
    viewModel: StockOperationViewModel
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Pencatatan Stok Awal",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Masukkan jumlah barang yang tersedia dan harga modal per satuan dasar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        SinagaTextField(
            value = state.openingQty,
            onValueChange = viewModel::onOpeningQtyChange,
            label = "Jumlah Stok Awal",
            placeholder = "Contoh 40",
            type = SinagaFieldType.NUMBER,
            enabled = !state.isSaving,
            supportingText = "Dalam satuan ${product.unitName}.",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        SinagaTextField(
            value = state.openingCost,
            onValueChange = viewModel::onOpeningCostChange,
            label = "Harga Modal per Satuan",
            placeholder = "Contoh 2500",
            type = SinagaFieldType.CURRENCY,
            enabled = !state.isSaving,
            supportingText = "Harga modal per ${product.unitName}.",
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp)
        )

        Text(
            text = "Total Nilai Persediaan",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = state.openingValue?.let {
                CurrencyFormatter.format(it)
            } ?: "-",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Pencatatan stok awal tidak mengurangi kas toko.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        SinagaButton(
            text = "Simpan Stok Awal",
            onClick = viewModel::openOpeningConfirmation,
            enabled = !state.isSaving,
            isLoading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CurrentStockInformation(
    product: StockOperationProduct
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Persediaan Saat Ini",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = product.quantity?.let {
                "${CurrencyFormatter.formatNumber(it)} ${product.unitName}"
            } ?: "-",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Modal Rata-rata",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = product.averageCost?.let {
                CurrencyFormatter.format(it)
            } ?: "Belum tersedia",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Nilai Persediaan",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = product.stockValue?.let {
                CurrencyFormatter.format(it)
            } ?: "-",
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun StockInspectionForm(
    product: StockOperationProduct,
    state: StockOperationUiState,
    viewModel: StockOperationViewModel
) {
    val difference = state.difference

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Pemeriksaan Stok Fisik",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        SinagaTextField(
            value = state.countedQty,
            onValueChange = viewModel::onCountedQtyChange,
            label = "Jumlah Stok Fisik",
            placeholder = "Masukkan hasil perhitungan",
            type = SinagaFieldType.NUMBER,
            enabled = !state.isSaving,
            supportingText =
                "Jumlah aktual dalam ${product.unitName}.",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Selisih Stok",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = when {
                difference == null -> "-"

                difference > 0L ->
                    "+$difference ${product.unitName}"

                else ->
                    "$difference ${product.unitName}"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = when {
                difference == null ->
                    MaterialTheme.colorScheme.onSurfaceVariant

                difference == 0L ->
                    MaterialTheme.colorScheme.primary

                else ->
                    MaterialTheme.colorScheme.error
            }
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = when {
                difference == null ->
                    "Masukkan jumlah stok fisik."

                difference == 0L ->
                    "Stok fisik sesuai dengan sistem."

                difference > 0L ->
                    "Stok fisik lebih banyak dari sistem."

                else ->
                    "Stok fisik lebih sedikit dari sistem."
            },
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(16.dp))

        SinagaButton(
            text = "Simpan Hasil Pemeriksaan",
            onClick = viewModel::openInspectionConfirmation,
            enabled = !state.isSaving,
            isLoading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )

        TextButton(
            onClick = viewModel::resetCount,
            enabled = !state.isSaving
        ) {
            Text("Hitung Ulang")
        }
    }
}

@Composable
private fun StockAdjustmentForm(
    inspection: InspectionEntity,
    product: StockOperationProduct,
    state: StockOperationUiState,
    viewModel: StockOperationViewModel
) {
    val difference = inspection.counted - inspection.expected

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Menunggu Penyesuaian",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Stok sistem ${inspection.expected} ${product.unitName}"
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Stok fisik ${inspection.counted} ${product.unitName}"
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Selisih ${if (difference > 0L) "+" else ""}$difference ${product.unitName}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        if (inspection.expected == 0L) {
            SinagaTextField(
                value = state.fallbackCost,
                onValueChange = viewModel::onFallbackCostChange,
                label = "Harga Modal per Satuan",
                type = SinagaFieldType.CURRENCY,
                enabled = !state.isSaving,
                supportingText =
                    "Diperlukan karena stok sistem sebelumnya nol.",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
        }

        SinagaTextField(
            value = state.adjustmentReason,
            onValueChange = viewModel::onReasonChange,
            label = "Alasan Penyesuaian",
            placeholder = "Contoh barang rusak atau salah pencatatan",
            type = SinagaFieldType.MULTILINE,
            enabled = !state.isSaving,
            maxLength = 500,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Persetujuan akan mengubah saldo stok sesuai hasil pemeriksaan fisik.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))

        SinagaButton(
            text = "Setujui Penyesuaian",
            onClick = viewModel::openAdjustmentConfirmation,
            enabled = !state.isSaving &&
                    inspection.expected >= 0L,
            isLoading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )

        if (inspection.expected < 0L) {
            Spacer(Modifier.height(8.dp))

            Text(
                text = "Saldo negatif memerlukan pemeriksaan khusus.",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun LatestInspectionCard(
    inspection: InspectionEntity,
    unitName: String
) {
    val difference = inspection.counted - inspection.expected

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Pemeriksaan Terakhir",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(12.dp))

        Text("Stok sistem ${inspection.expected} $unitName")

        Spacer(Modifier.height(6.dp))

        Text("Stok fisik ${inspection.counted} $unitName")

        Spacer(Modifier.height(6.dp))

        Text("Selisih $difference $unitName")

        Spacer(Modifier.height(12.dp))

        Text(
            text = when {
                difference == 0L ->
                    "Sesuai"

                inspection.adjustmentId != null ->
                    "Sudah disesuaikan"

                else ->
                    "Belum disesuaikan"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        inspection.reason?.let { reason ->
            Spacer(Modifier.height(8.dp))

            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun StockConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    isSaving: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isSaving) {
                onDismiss()
            }
        },
        title = {
            Text(title)
        },
        text = {
            Text(message)
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving
            ) {
                Text(
                    if (isSaving) {
                        "Menyimpan..."
                    } else {
                        confirmText
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun StockMessageCard(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    ) {
        Text(
            text = message,
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            }
        )

        TextButton(
            onClick = onDismiss
        ) {
            Text("Tutup")
        }
    }
}