package com.sinagastore.app.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaButtonType
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaSummaryCard
import com.sinagastore.app.ui.component.SinagaSummaryType
import com.sinagastore.app.ui.theme.SinagaStoreTheme
import com.sinagastore.app.ui.theme.SinagaTheme

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    onAction: (DashboardAction) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DashboardContent(
        uiState = uiState,
        onAction = onAction,
        modifier = modifier
    )
}

@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    onAction: (DashboardAction) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp
        )
    ) {
        item {
            DashboardHeader(uiState)
        }

        uiState.errorMessage?.let { message ->
            item {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            RevenueCard(
                uiState = uiState,
                onClick = {
                    onAction(DashboardAction.REPORT)
                }
            )
        }

        item {
            DashboardSectionTitle(
                title = "Aksi Cepat"
            )
        }

        item {
            DashboardQuickActions(
                onAction = onAction
            )
        }

        item {
            DashboardSectionTitle(
                title = "Keuangan Hari Ini",
                actionText = "Lihat laporan",
                onAction = {
                    onAction(DashboardAction.REPORT)
                }
            )
        }

        item {
            SinagaSummaryCard(
                title = "Pemasukan Kas",
                value = CurrencyFormatter.format(
                    uiState.todayIncome
                ),
                subtitle = "Total uang yang diterima",
                type = SinagaSummaryType.INCOME
            )
        }

        item {
            SinagaSummaryCard(
                title = "Pengeluaran Kas",
                value = CurrencyFormatter.format(
                    uiState.todayExpense
                ),
                subtitle = "Total uang yang dikeluarkan",
                type = SinagaSummaryType.EXPENSE
            )
        }

        item {
            DashboardSectionTitle(
                title = "Persediaan",
                actionText = "Lihat semua",
                onAction = {
                    onAction(DashboardAction.INVENTORY)
                }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SinagaSummaryCard(
                    title = "Total Produk",
                    value = uiState.totalProducts.toString(),
                    subtitle = "Produk terdaftar",
                    type = SinagaSummaryType.INFO,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onAction(DashboardAction.INVENTORY)
                    }
                )

                SinagaSummaryCard(
                    title = "Stok Menipis",
                    value = uiState.lowStockProducts.toString(),
                    subtitle = "Perlu diperiksa",
                    type = SinagaSummaryType.WARNING,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onAction(DashboardAction.INVENTORY)
                    }
                )
            }
        }

        item {
            DashboardSectionTitle(
                title = "Utang dan Piutang"
            )
        }

        item {
            SinagaSummaryCard(
                title = "Piutang Pelanggan",
                value = CurrencyFormatter.format(
                    uiState.totalReceivables
                ),
                subtitle = "Bon pelanggan yang belum lunas",
                type = SinagaSummaryType.INFO,
                onClick = {
                    onAction(DashboardAction.RECEIVABLE)
                }
            )
        }

        item {
            SinagaSummaryCard(
                title = "Utang Pemasok",
                value = CurrencyFormatter.format(
                    uiState.totalPayables
                ),
                subtitle = "Tagihan yang belum dibayar",
                type = SinagaSummaryType.WARNING,
                onClick = {
                    onAction(DashboardAction.PAYABLE)
                }
            )
        }

        item {
            DashboardSectionTitle(
                title = "Transaksi Terbaru",
                actionText = "Lihat semua",
                onAction = {
                    onAction(DashboardAction.TRANSACTION_HISTORY)
                }
            )
        }

        item {
            RecentTransactionsCard(
                transactions = uiState.recentTransactions
            )
        }

        item {
            ReportStatusCard(
                uiState = uiState,
                onClick = {
                    onAction(DashboardAction.REPORT)
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DashboardHeader(
    uiState: DashboardUiState
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = uiState.greeting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = uiState.storeName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = uiState.currentDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "SS",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RevenueCard(
    uiState: DashboardUiState,
    onClick: () -> Unit
) {
    SinagaCard(
        containerColor = MaterialTheme.colorScheme.primary,
        contentPadding = 22.dp,
        elevation = 0.dp,
        onClick = onClick
    ) {
        Text(
            text = "Omzet Hari Ini",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = CurrencyFormatter.format(
                uiState.todayRevenue
            ),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "${uiState.totalTransactions} transaksi penjualan",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary
        )

        Spacer(modifier = Modifier.height(18.dp))

        HorizontalDivider(
            color = MaterialTheme.colorScheme.onPrimary.copy(
                alpha = 0.25f
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Saldo Kas Usaha",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = uiState.cashBalance?.let {
                CurrencyFormatter.format(it)
            } ?: "Belum diisi",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun DashboardSectionTitle(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (actionText != null && onAction != null) {
            TextButton(
                onClick = onAction
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun DashboardQuickActions(
    onAction: (DashboardAction) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SinagaButton(
            text = "+ Catat Penjualan",
            onClick = {
                onAction(DashboardAction.SALE)
            }
        )

        SinagaButton(
            text = "Catat Pembelian",
            type = SinagaButtonType.SECONDARY,
            onClick = {
                onAction(DashboardAction.PURCHASE)
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SinagaButton(
                text = "Biaya",
                modifier = Modifier.weight(1f),
                type = SinagaButtonType.SECONDARY,
                fullWidth = false,
                onClick = {
                    onAction(DashboardAction.EXPENSE)
                }
            )

            SinagaButton(
                text = "Prive",
                modifier = Modifier.weight(1f),
                type = SinagaButtonType.SECONDARY,
                fullWidth = false,
                onClick = {
                    onAction(DashboardAction.PERSONAL_WITHDRAWAL)
                }
            )
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    transactions: List<DashboardTransaction>
) {
    SinagaCard {
        if (transactions.isEmpty()) {
            Text(
                text = "Belum ada transaksi hari ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            transactions.forEachIndexed { index, transaction ->
                DashboardTransactionItem(
                    transaction = transaction
                )

                if (index < transactions.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardTransactionItem(
    transaction: DashboardTransaction
) {
    val isIncome = when (transaction.type) {
        DashboardTransactionType.SALE,
        DashboardTransactionType.INCOME,
        DashboardTransactionType.RECEIVABLE_PAYMENT,
        DashboardTransactionType.CAPITAL -> true

        else -> false
    }

    val amountColor = if (isIncome) {
        SinagaTheme.colors.income
    } else {
        SinagaTheme.colors.expense
    }

    val signedAmount = if (isIncome) {
        transaction.amount
    } else {
        -transaction.amount
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = transaction.title,
                style = MaterialTheme.typography.titleSmall
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = transaction.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = CurrencyFormatter.formatSigned(signedAmount),
                style = MaterialTheme.typography.labelMedium,
                color = amountColor,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = transaction.time,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReportStatusCard(
    uiState: DashboardUiState,
    onClick: () -> Unit
) {
    val statusColor = if (uiState.isReportComplete) {
        SinagaTheme.colors.income
    } else {
        SinagaTheme.colors.warning
    }

    SinagaCard(
        onClick = onClick
    ) {
        Text(
            text = "Status Laporan",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (uiState.isReportComplete) {
                "Pencatatan lengkap"
            } else {
                "Laporan sementara"
            },
            style = MaterialTheme.typography.titleMedium,
            color = statusColor
        )

        Spacer(modifier = Modifier.height(6.dp))

        val description = when {
            uiState.isReportComplete -> {
                "Seluruh data laporan sudah direkonsiliasi."
            }

            uiState.unrecordedRevenue > 0L -> {
                "Terdapat omzet sebesar ${
                    CurrencyFormatter.format(uiState.unrecordedRevenue)
                } yang belum memiliki rincian barang. Perhitungan laba masih sementara."
            }

            else -> {
                "Persediaan dan harga pokok perlu diperiksa kembali."
            }
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun DashboardPreview() {
    SinagaStoreTheme(darkTheme = false) {
        DashboardContent(
            uiState = DashboardUiState(
                greeting = "Selamat pagi",
                currentDate = "Senin, 14 Desember 2026",
                todayRevenue = 2450000L,
                cashBalance = 3850000L,
                todayIncome = 2150000L,
                todayExpense = 450000L,
                totalProducts = 548,
                lowStockProducts = 12,
                totalTransactions = 48,
                unrecordedRevenue = 350000L
            ),
            onAction = {}
        )
    }
}