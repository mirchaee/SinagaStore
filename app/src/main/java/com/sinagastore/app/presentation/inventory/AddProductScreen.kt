package com.sinagastore.app.presentation.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaButtonType
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField

@Composable
fun AddProductScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddProductViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            onSaved()
        }
    }

    BackHandler(
        enabled = state.isSaving
    ) {
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        return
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
                Text(text = "← Kembali")
            }

            Text(
                text = "Tambah Barang",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Masukkan informasi barang baru.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SinagaCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Informasi Barang",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                SinagaTextField(
                    value = state.code,
                    onValueChange = viewModel::onCodeChange,
                    label = "Kode Barang",
                    placeholder = "Contoh BRG001",
                    enabled = !state.isSaving,
                    errorMessage = state.codeError,
                    maxLength = 50,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                SinagaTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Nama Barang",
                    placeholder = "Contoh Indomie Goreng",
                    enabled = !state.isSaving,
                    errorMessage = state.nameError,
                    maxLength = 150,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                SinagaTextField(
                    value = state.variant,
                    onValueChange = viewModel::onVariantChange,
                    label = "Varian (Opsional)",
                    placeholder = "Contoh Original 85 gram",
                    enabled = !state.isSaving,
                    maxLength = 100,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                ProductDropdown(
                    label = "Kategori",
                    selectedText = state.selectedCategory?.name
                        ?: "Tanpa Kategori",
                    options = listOf(
                        null to "Tanpa Kategori"
                    ) + state.categories.map {
                        it.id to it.name
                    },
                    onSelected = viewModel::onCategoryChange,
                    enabled = !state.isSaving
                )
            }
        }

        item {
            SinagaCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Satuan dan Persediaan",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                ProductDropdown(
                    label = "Satuan Dasar",
                    selectedText = state.selectedUnit?.name
                        ?: "Pilih Satuan",
                    options = state.units.map {
                        it.id to it.name
                    },
                    onSelected = { id ->
                        if (id != null) {
                            viewModel.onUnitChange(id)
                        }
                    },
                    enabled = !state.isSaving &&
                            state.units.isNotEmpty(),
                    errorMessage = state.unitError
                )

                Spacer(modifier = Modifier.height(16.dp))

                SinagaTextField(
                    value = state.minQty,
                    onValueChange = viewModel::onMinQtyChange,
                    label = "Stok Minimum",
                    placeholder = "0",
                    type = SinagaFieldType.NUMBER,
                    enabled = !state.isSaving,
                    errorMessage = state.minQtyError,
                    supportingText = "Batas peringatan stok menipis.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SinagaCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Harga Barang",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                SinagaTextField(
                    value = state.price,
                    onValueChange = viewModel::onPriceChange,
                    label = "Harga Jual",
                    placeholder = "0",
                    type = SinagaFieldType.CURRENCY,
                    enabled = !state.isSaving,
                    errorMessage = state.priceError,
                    supportingText = state.selectedUnit?.let {
                        "Harga jual per ${it.name}."
                    } ?: "Harga jual per satuan dasar.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.units.isEmpty()) {
            item {
                SinagaCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Satuan belum tersedia.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Pastikan data satuan sudah tersedia.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    TextButton(
                        onClick = viewModel::loadReferenceData
                    ) {
                        Text(text = "Muat Ulang")
                    }
                }
            }
        }

        state.errorMessage?.let { message ->
            item {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SinagaButton(
                text = "Simpan Barang",
                onClick = viewModel::saveProduct,
                enabled = state.canSave,
                isLoading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            SinagaButton(
                text = "Batal",
                type = SinagaButtonType.SECONDARY,
                onClick = onBack,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProductDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<Long?, String>>,
    onSelected: (Long?) -> Unit,
    enabled: Boolean = true,
    errorMessage: String? = null
) {
    var expanded by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    expanded = true
                },
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = "$selectedText  ▾",
                    style = MaterialTheme.typography.bodyLarge
                )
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
                            Text(text = name)
                        },
                        onClick = {
                            onSelected(id)
                            expanded = false
                        }
                    )
                }
            }
        }

        errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(
                    start = 12.dp,
                    top = 4.dp
                )
            )
        }
    }
}