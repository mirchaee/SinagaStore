package com.sinagastore.app.presentation.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.local.entity.PackEntity
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun ProductManagementScreen(
    onBack: () -> Unit,
    onArchived: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProductManagementViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val product = state.product

    LaunchedEffect(state.isArchived) {
        if (state.isArchived) {
            onArchived()
        }
    }

    BackHandler(enabled = state.isProcessing) {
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
                enabled = !state.isProcessing
            ) {
                Text("← Kembali")
            }

            Text(
                text = "Kelola Barang",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Atur informasi, kemasan, dan harga barang.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.isLoading) {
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
        } else if (product == null) {
            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage
                            ?: "Barang tidak ditemukan.",
                        color = MaterialTheme.colorScheme.error
                    )

                    TextButton(
                        onClick = viewModel::loadProduct
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }
        } else {
            if (!state.showEditProduct && !state.showPackForm) {
                state.errorMessage?.let { message ->
                    item {
                        ManagementMessageCard(
                            message = message,
                            isError = true,
                            onDismiss = viewModel::clearMessages
                        )
                    }
                }
            }

            state.successMessage?.let { message ->
                item {
                    ManagementMessageCard(
                        message = message,
                        isError = false,
                        onDismiss = viewModel::clearMessages
                    )
                }
            }

            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = product.code,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    product.variant?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(text = it)
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Text(
                        text = "Kategori"
                    )

                    Text(
                        text = state.categories.firstOrNull {
                            it.id == product.categoryId
                        }?.name ?: "Tanpa kategori",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    Text("Satuan Dasar")

                    Text(
                        text = state.baseUnitName,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    Text("Stok Minimum")

                    Text(
                        text = "${CurrencyFormatter.formatNumber(product.minQty)} ${state.baseUnitName}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    SinagaButton(
                        text = "Edit Informasi Barang",
                        onClick = viewModel::openEditProduct,
                        enabled = !state.isProcessing &&
                                !product.archived,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text(
                    text = "Kemasan dan Harga",
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "${state.packs.size} kemasan tersedia",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))

                SinagaButton(
                    text = "Tambah Kemasan",
                    onClick = viewModel::openAddPack,
                    enabled = !state.isProcessing &&
                            !product.archived,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(
                items = state.packs,
                key = { it.id }
            ) { pack ->
                ManagementPackCard(
                    pack = pack,
                    unitName = state.units.firstOrNull {
                        it.id == pack.unitId
                    }?.name ?: "-",
                    baseUnitName = state.baseUnitName,
                    isBase = pack.unitId == product.baseUnitId,
                    enabled = !state.isProcessing &&
                            !product.archived,
                    onEdit = {
                        viewModel.openEditPack(pack)
                    },
                    onDelete = {
                        viewModel.openDeletePack(pack)
                    }
                )
            }

            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Arsip Barang",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Barang yang diarsipkan akan disembunyikan dari daftar barang aktif. Riwayat transaksi tetap tersimpan.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = viewModel::openArchiveDialog,
                        enabled = !state.isProcessing &&
                                !product.archived,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Arsipkan Barang",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }

    if (state.showEditProduct) {
        EditProductDialog(
            state = state,
            viewModel = viewModel
        )
    }

    if (state.showPackForm) {
        PackFormDialog(
            state = state,
            viewModel = viewModel
        )
    }

    if (state.showArchiveDialog) {
        ManagementConfirmationDialog(
            title = "Arsipkan Barang",
            message = "Arsipkan barang \"${state.product?.name}\"?",
            confirmText = "Arsipkan",
            isProcessing = state.isProcessing,
            onConfirm = viewModel::archiveProduct,
            onDismiss = viewModel::closeArchiveDialog
        )
    }

    state.packToDelete?.let { pack ->
        val unitName = state.units.firstOrNull {
            it.id == pack.unitId
        }?.name ?: "-"

        ManagementConfirmationDialog(
            title = "Hapus Kemasan",
            message = "Hapus kemasan \"$unitName\" dari barang ini?",
            confirmText = "Hapus",
            isProcessing = state.isProcessing,
            onConfirm = viewModel::deletePack,
            onDismiss = viewModel::closeDeletePack
        )
    }
}

@Composable
private fun ManagementPackCard(
    pack: PackEntity,
    unitName: String,
    baseUnitName: String,
    isBase: Boolean,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = unitName,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = if (isBase) {
                "Satuan dasar"
            } else {
                "Kemasan tambahan"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "1 $unitName = ${CurrencyFormatter.formatNumber(pack.factor)} $baseUnitName"
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Harga Jual",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = CurrencyFormatter.format(pack.price),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(12.dp))

        val bulkMin = pack.bulkMin
        val bulkPrice = pack.bulkPrice

        if (bulkMin != null && bulkPrice != null) {
            Text(
                text = "Harga Grosir",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = CurrencyFormatter.format(bulkPrice),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Minimal ${CurrencyFormatter.formatNumber(bulkMin)} $unitName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Harga grosir belum diatur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onEdit,
                enabled = enabled
            ) {
                Text("Edit")
            }

            if (!isBase) {
                TextButton(
                    onClick = onDelete,
                    enabled = enabled
                ) {
                    Text(
                        text = "Hapus",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun EditProductDialog(
    state: ProductManagementUiState,
    viewModel: ProductManagementViewModel
) {
    AlertDialog(
        onDismissRequest = viewModel::closeEditProduct,
        title = {
            Text("Edit Informasi Barang")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SinagaTextField(
                    value = state.code,
                    onValueChange = viewModel::onCodeChange,
                    label = "Kode Barang",
                    maxLength = 50,
                    enabled = !state.isProcessing
                )

                SinagaTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Nama Barang",
                    maxLength = 150,
                    enabled = !state.isProcessing
                )

                SinagaTextField(
                    value = state.variant,
                    onValueChange = viewModel::onVariantChange,
                    label = "Varian",
                    maxLength = 100,
                    enabled = !state.isProcessing
                )

                ManagementDropdown(
                    label = "Kategori",
                    selectedText = state.selectedCategoryName,
                    options = listOf(
                        null to "Tanpa kategori"
                    ) + state.categories.map {
                        it.id to it.name
                    },
                    enabled = !state.isProcessing,
                    onSelected = viewModel::onCategoryChange
                )

                SinagaTextField(
                    value = state.minQty,
                    onValueChange = viewModel::onMinQtyChange,
                    label = "Stok Minimum",
                    type = SinagaFieldType.NUMBER,
                    enabled = !state.isProcessing
                )

                Text(
                    text = "Satuan dasar tetap ${state.baseUnitName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::saveProduct,
                enabled = !state.isProcessing
            ) {
                Text(
                    if (state.isProcessing) {
                        "Menyimpan..."
                    } else {
                        "Simpan"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = viewModel::closeEditProduct,
                enabled = !state.isProcessing
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun PackFormDialog(
    state: ProductManagementUiState,
    viewModel: ProductManagementViewModel
) {
    AlertDialog(
        onDismissRequest = viewModel::closePackForm,
        title = {
            Text(
                text = if (state.isEditingPack) {
                    "Edit Kemasan"
                } else {
                    "Tambah Kemasan"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isEditingPack) {
                    Text(
                        text = "Satuan Kemasan",
                        style = MaterialTheme.typography.labelLarge
                    )

                    Text(
                        text = state.selectedUnitName,
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    ManagementDropdown(
                        label = "Satuan Kemasan",
                        selectedText = state.selectedUnitName,
                        options = state.availableUnits.map {
                            it.id to it.name
                        },
                        enabled = !state.isProcessing,
                        onSelected = { unitId ->
                            unitId?.let {
                                viewModel.onPackUnitChange(it)
                            }
                        }
                    )
                }

                SinagaTextField(
                    value = state.factor,
                    onValueChange = viewModel::onFactorChange,
                    label = "Isi Kemasan",
                    type = SinagaFieldType.NUMBER,
                    enabled = !state.isProcessing &&
                            !state.isBasePack &&
                            !state.isPackUsed,
                    supportingText =
                        "Jumlah ${state.baseUnitName} dalam satu kemasan."
                )

                if (state.isBasePack) {
                    Text(
                        text = "Isi satuan dasar selalu 1.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (state.isPackUsed) {
                    Text(
                        text = "Isi kemasan dikunci karena sudah digunakan dalam transaksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                SinagaTextField(
                    value = state.price,
                    onValueChange = viewModel::onPriceChange,
                    label = "Harga Jual",
                    type = SinagaFieldType.CURRENCY,
                    enabled = !state.isProcessing
                )

                HorizontalDivider()

                Text(
                    text = "Harga Grosir",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Kosongkan kedua kolom jika tidak menggunakan harga grosir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SinagaTextField(
                    value = state.bulkMin,
                    onValueChange = viewModel::onBulkMinChange,
                    label = "Minimum Pembelian Grosir",
                    type = SinagaFieldType.NUMBER,
                    enabled = !state.isProcessing
                )

                SinagaTextField(
                    value = state.bulkPrice,
                    onValueChange = viewModel::onBulkPriceChange,
                    label = "Harga Grosir per Kemasan",
                    type = SinagaFieldType.CURRENCY,
                    enabled = !state.isProcessing
                )

                if (
                    state.bulkMin.isNotBlank() ||
                    state.bulkPrice.isNotBlank()
                ) {
                    TextButton(
                        onClick = viewModel::clearWholesale,
                        enabled = !state.isProcessing
                    ) {
                        Text(
                            text = "Hapus Harga Grosir",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                state.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::savePack,
                enabled = !state.isProcessing
            ) {
                Text(
                    if (state.isProcessing) {
                        "Menyimpan..."
                    } else {
                        "Simpan"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = viewModel::closePackForm,
                enabled = !state.isProcessing
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun ManagementDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<Long?, String>>,
    enabled: Boolean,
    onSelected: (Long?) -> Unit
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    expanded = true
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("$selectedText  ▾")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {
                options.forEach { (id, name) ->
                    DropdownMenuItem(
                        text = {
                            Text(name)
                        },
                        onClick = {
                            expanded = false
                            onSelected(id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagementConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    isProcessing: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isProcessing) {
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
                enabled = !isProcessing
            ) {
                Text(
                    text = confirmText,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isProcessing
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun ManagementMessageCard(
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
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
}