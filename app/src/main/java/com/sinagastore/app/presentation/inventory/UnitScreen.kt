package com.sinagastore.app.presentation.inventory

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.data.local.entity.UnitEntity
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun UnitScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UnitViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val filteredUnits = state.filteredUnits

    BackHandler(
        enabled = state.isProcessing
    ) {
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
                enabled = !state.isProcessing
            ) {
                Text(text = "← Kembali")
            }

            Text(
                text = "Satuan Barang",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Kelola satuan dasar dan kemasan barang.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SinagaButton(
                text = "Tambah Satuan",
                onClick = viewModel::openAddDialog,
                enabled = !state.isProcessing &&
                        !state.isLoading &&
                        !state.loadFailed,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            SinagaTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                label = "Cari Satuan",
                placeholder = "Masukkan nama satuan",
                type = SinagaFieldType.SEARCH,
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.successMessage?.let { message ->
            item {
                UnitMessageCard(
                    message = message,
                    isError = false,
                    onDismiss = viewModel::clearMessages
                )
            }
        }

        if (!state.showFormDialog && !state.loadFailed) {
            state.errorMessage?.let { message ->
                item {
                    UnitMessageCard(
                        message = message,
                        isError = true,
                        onDismiss = viewModel::clearMessages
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
                            .padding(vertical = 40.dp),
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
                            text = "Gagal memuat data satuan.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = viewModel::loadUnits
                        ) {
                            Text(text = "Coba Lagi")
                        }
                    }
                }
            }

            state.units.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum Ada Satuan",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Tambahkan satuan untuk digunakan pada barang dan kemasan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            filteredUnits.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Satuan Tidak Ditemukan",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Coba gunakan kata kunci lain.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TextButton(
                            onClick = {
                                viewModel.onSearchChange("")
                            }
                        ) {
                            Text(text = "Hapus Pencarian")
                        }
                    }
                }
            }

            else -> {
                item {
                    Text(
                        text = "${filteredUnits.size} dari ${state.totalUnits} satuan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(
                    items = filteredUnits,
                    key = { it.id }
                ) { unit ->
                    UnitItemCard(
                        unit = unit,
                        enabled = !state.isProcessing,
                        onEdit = {
                            viewModel.openEditDialog(unit)
                        },
                        onDelete = {
                            viewModel.openDeleteDialog(unit)
                        }
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.showFormDialog) {
        UnitFormDialog(
            state = state,
            onNameChange = viewModel::onUnitNameChange,
            onConfirm = viewModel::saveUnit,
            onDismiss = viewModel::closeFormDialog
        )
    }

    if (state.showDeleteDialog) {
        state.unitToDelete?.let { unit ->
            UnitDeleteDialog(
                unit = unit,
                isDeleting = state.isDeleting,
                onConfirm = viewModel::deleteUnit,
                onDismiss = viewModel::closeDeleteDialog
            )
        }
    }
}

@Composable
private fun UnitItemCard(
    unit: UnitEntity,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = unit.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = onEdit,
                enabled = enabled
            ) {
                Text(
                    text = "Edit",
                    color = MaterialTheme.colorScheme.primary
                )
            }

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

@Composable
private fun UnitFormDialog(
    state: UnitUiState,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!state.isSaving) {
                onDismiss()
            }
        },
        title = {
            Text(
                text = if (state.isEditing) {
                    "Edit Satuan"
                } else {
                    "Tambah Satuan"
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SinagaTextField(
                    value = state.unitName,
                    onValueChange = onNameChange,
                    label = "Nama Satuan",
                    placeholder = "Contoh Bungkus, Botol, Dus",
                    enabled = !state.isSaving,
                    errorMessage = state.nameError,
                    maxLength = 50,
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.isEditing) {
                    Text(
                        text = "Perubahan nama akan berlaku pada seluruh barang dan kemasan yang menggunakan satuan ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = state.canSave
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (state.isEditing) {
                            "Perbarui"
                        } else {
                            "Simpan"
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSaving
            ) {
                Text(text = "Batal")
            }
        }
    )
}

@Composable
private fun UnitDeleteDialog(
    unit: UnitEntity,
    isDeleting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (!isDeleting) {
                onDismiss()
            }
        },
        title = {
            Text(
                text = "Hapus Satuan"
            )
        },
        text = {
            Text(
                text = "Apakah Anda yakin ingin menghapus satuan \"${unit.name}\"?"
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isDeleting
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Hapus",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text(text = "Batal")
            }
        }
    )
}

@Composable
private fun UnitMessageCard(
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
                style = MaterialTheme.typography.bodyMedium,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )

            TextButton(
                onClick = onDismiss
            ) {
                Text(text = "Tutup")
            }
        }
    }
}