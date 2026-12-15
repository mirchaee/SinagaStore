package com.sinagastore.app.presentation.party

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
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
import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PartyRole
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun PartyScreen(
    pageRole: PartyRole,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PartyViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val isSupplier = pageRole == PartyRole.SUPPLIER

    val title = if (isSupplier) {
        "Pemasok"
    } else {
        "Pelanggan"
    }

    val parties = state.filteredParties(pageRole)

    val total = state.partiesByRole(pageRole).size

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
                Text("← Kembali")
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (isSupplier) {
                    "Kelola pemasok barang dan informasi kontak."
                } else {
                    "Kelola pelanggan dan informasi kontak."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            PartySummaryCard(
                pageRole = pageRole,
                state = state
            )
        }

        item {
            SinagaButton(
                text = "Tambah $title",
                onClick = {
                    viewModel.openAddDialog(pageRole)
                },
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
                label = "Cari $title",
                placeholder = "Nama atau nomor telepon",
                type = SinagaFieldType.SEARCH,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            PartySortDropdown(
                selectedSort = state.selectedSort,
                onSelected = viewModel::onSortChange
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                PartyFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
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

        if (
            state.searchQuery.isNotBlank() ||
            state.selectedFilter != PartyFilter.ALL ||
            state.selectedSort != PartySort.NAME_ASC
        ) {
            item {
                TextButton(
                    onClick = viewModel::resetFilters
                ) {
                    Text("Reset Pencarian dan Filter")
                }
            }
        }

        state.successMessage?.let { message ->
            item {
                PartyMessageCard(
                    message = message,
                    isError = false,
                    onDismiss = viewModel::clearMessages
                )
            }
        }

        if (!state.showFormDialog && !state.loadFailed) {
            state.errorMessage?.let { message ->
                item {
                    PartyMessageCard(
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
                            text = "Gagal memuat data kontak.",
                            color = MaterialTheme.colorScheme.error
                        )

                        TextButton(
                            onClick = viewModel::loadParties
                        ) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }

            total == 0 -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum Ada $title",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = if (isSupplier) {
                                "Tambahkan pemasok pertama untuk mencatat pembelian barang."
                            } else {
                                "Tambahkan pelanggan pertama untuk mencatat transaksi pelanggan."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            parties.isEmpty() -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$title Tidak Ditemukan",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Coba gunakan kata kunci atau filter lain."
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
                        text = "${parties.size} dari $total ${title.lowercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(
                    items = parties,
                    key = { it.id }
                ) { party ->
                    PartyItemCard(
                        party = party,
                        enabled = !state.isProcessing,
                        onEdit = {
                            viewModel.openEditDialog(party)
                        },
                        onDelete = {
                            viewModel.openDeleteDialog(party)
                        }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
        }
    }

    if (state.showFormDialog) {
        PartyFormDialog(
            state = state,
            pageRole = pageRole,
            viewModel = viewModel
        )
    }

    if (state.showDeleteDialog) {
        state.partyToDelete?.let { party ->
            PartyDeleteDialog(
                party = party,
                isDeleting = state.isDeleting,
                onConfirm = viewModel::deleteParty,
                onDismiss = viewModel::closeDeleteDialog
            )
        }
    }
}

@Composable
private fun PartySummaryCard(
    pageRole: PartyRole,
    state: PartyUiState
) {
    val isSupplier = pageRole == PartyRole.SUPPLIER

    val total = if (isSupplier) {
        state.totalSuppliers
    } else {
        state.totalCustomers
    }

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Ringkasan Kontak",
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
                    text = if (isSupplier) {
                        "Total Pemasok"
                    } else {
                        "Total Pelanggan"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = total.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Dua Peran",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = state.totalBoth.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun PartySortDropdown(
    selectedSort: PartySort,
    onSelected: (PartySort) -> Unit
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(
            onClick = {
                expanded = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Urutkan · ${selectedSort.label} ▾")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                expanded = false
            }
        ) {
            PartySort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = {
                        Text(sort.label)
                    },
                    onClick = {
                        onSelected(sort)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PartyItemCard(
    party: PartyEntity,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = party.name,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = party.role.displayLabel(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Nomor Telepon",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = party.phone ?: "Belum tersedia",
            style = MaterialTheme.typography.bodyLarge
        )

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
private fun PartyFormDialog(
    state: PartyUiState,
    pageRole: PartyRole,
    viewModel: PartyViewModel
) {
    val title = if (state.isEditing) {
        "Edit Kontak"
    } else if (pageRole == PartyRole.SUPPLIER) {
        "Tambah Pemasok"
    } else {
        "Tambah Pelanggan"
    }

    AlertDialog(
        onDismissRequest = viewModel::closeFormDialog,
        title = {
            Text(title)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SinagaTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Nama",
                    placeholder = if (pageRole == PartyRole.SUPPLIER) {
                        "Contoh UD Sumber Makmur"
                    } else {
                        "Contoh Budi Santoso"
                    },
                    enabled = !state.isSaving,
                    errorMessage = state.nameError,
                    maxLength = 150,
                    modifier = Modifier.fillMaxWidth()
                )

                SinagaTextField(
                    value = state.phone,
                    onValueChange = viewModel::onPhoneChange,
                    label = "Nomor Telepon (Opsional)",
                    placeholder = "08xxxxxxxxxx",
                    type = SinagaFieldType.PHONE,
                    enabled = !state.isSaving,
                    errorMessage = state.phoneError,
                    maxLength = 16,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    text = "Peran Kontak",
                    style = MaterialTheme.typography.titleSmall
                )

                PartyRole.entries.forEach { role ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.role == role,
                            onClick = {
                                viewModel.onRoleChange(role)
                            },
                            enabled = !state.isSaving
                        )

                        Text(
                            text = role.displayLabel(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (state.role == PartyRole.BOTH) {
                    Text(
                        text = "Kontak ini akan muncul pada daftar pelanggan dan pemasok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (
                    state.role != pageRole &&
                    state.role != PartyRole.BOTH
                ) {
                    Text(
                        text = "Kontak akan muncul pada menu ${state.role.displayLabel()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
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
                onClick = viewModel::saveParty,
                enabled = !state.isProcessing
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
                onClick = viewModel::closeFormDialog,
                enabled = !state.isSaving
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun PartyDeleteDialog(
    party: PartyEntity,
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
            Text("Hapus Kontak")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Apakah Anda yakin ingin menghapus \"${party.name}\"?"
                )

                if (party.role == PartyRole.BOTH) {
                    Text(
                        text = "Kontak ini akan dihapus dari daftar pelanggan dan pemasok sekaligus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Kontak yang memiliki riwayat transaksi tidak dapat dihapus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isDeleting
            ) {
                Text(
                    text = if (isDeleting) {
                        "Menghapus..."
                    } else {
                        "Hapus"
                    },
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun PartyMessageCard(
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
                Text("Tutup")
            }
        }
    }
}