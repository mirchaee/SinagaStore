package com.sinagastore.app.presentation.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.ui.component.SinagaButton
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StoreSetupScreen(
    state: StoreSetupUiState,
    viewModel: StoreSetupViewModel,
    modifier: Modifier = Modifier
) {
    var showConfirmation by rememberSaveable {
        mutableStateOf(false)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            state.isChecking -> {
                StoreLoadingScreen()
            }

            state.hasLoadError -> {
                StoreLoadErrorScreen(
                    message = state.errorMessage
                        ?: "Gagal memuat database.",
                    onRetry = viewModel::checkStoreStatus
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = 24.dp,
                            vertical = 28.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    StoreSetupHeader()

                    StoreSetupForm(
                        state = state,
                        onStoreNameChange =
                            viewModel::onStoreNameChange,
                        onStartDateChange =
                            viewModel::onStartDateChange,
                        onZoneChange =
                            viewModel::onZoneChange,
                        onBalanceChange =
                            viewModel::onOpeningBalanceChange
                    )

                    state.errorMessage?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    SinagaButton(
                        text = "Mulai Mengelola Toko",
                        isLoading = state.isSaving,
                        enabled = !state.isSaving,
                        onClick = {
                            if (state.storeName.isBlank()) {
                                viewModel.saveStore()
                            } else {
                                showConfirmation = true
                            }
                        }
                    )

                    Text(
                        text = "Data usaha tersimpan secara lokal di perangkat ini.",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showConfirmation && !state.isInitialized) {
        StoreConfirmationDialog(
            state = state,
            onDismiss = {
                showConfirmation = false
            },
            onConfirm = {
                showConfirmation = false
                viewModel.saveStore()
            }
        )
    }
}

@Composable
private fun StoreSetupHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SS",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Selamat Datang",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Siapkan toko Anda",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Lengkapi informasi awal untuk mulai mencatat penjualan, persediaan, dan keuangan toko.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StoreLoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Sinaga Store",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        CircularProgressIndicator()

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Menyiapkan data toko...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StoreLoadErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Data toko gagal dimuat",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        SinagaButton(
            text = "Coba Lagi",
            onClick = onRetry
        )
    }
}

@Composable
private fun StoreConfirmationDialog(
    state: StoreSetupUiState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern(
        "d MMMM yyyy",
        Locale.forLanguageTag("id-ID")
    )

    val zoneLabel = IndonesianTimeZone.entries
        .find { it.zoneId == state.zone }
        ?.label ?: state.zone

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Konfirmasi Data Toko")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(
                    rememberScrollState()
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = state.storeName.trim(),
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = state.startDate.format(formatter)
                )

                Text(
                    text = zoneLabel
                )

                state.accounts.forEach { account ->
                    val balance = account.openingBalance
                        ?: state.openingBalances[account.id]
                            ?.toLongOrNull()

                    val formattedBalance = balance?.let {
                        CurrencyFormatter.format(it)
                    } ?: "Belum diisi"

                    Text(
                        text = "${account.name}: $formattedBalance"
                    )
                }

                Text(
                    text = "Pastikan saldo awal sesuai dengan uang usaha yang sudah dihitung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Periksa Kembali")
            }
        }
    )
}