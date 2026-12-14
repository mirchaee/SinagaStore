package com.sinagastore.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        val locale = Locale.forLanguageTag("id-ID")

        val dateFormatter = DateTimeFormatter.ofPattern(
            "EEEE, d MMMM yyyy",
            locale
        )

        val currentDate = LocalDate.now().format(dateFormatter)

        val greeting = when (LocalTime.now().hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }

        _uiState.update {
            it.copy(
                storeName = "Sinaga Store",
                greeting = greeting,
                currentDate = currentDate,
                todayRevenue = 2450000L,
                unrecordedRevenue = 350000L,
                cashBalance = 3850000L,
                todayIncome = 2150000L,
                todayExpense = 450000L,
                totalProducts = 548,
                lowStockProducts = 12,
                totalReceivables = 750000L,
                totalPayables = 1250000L,
                totalTransactions = 48,
                isReportComplete = false,
                isLoading = false,
                errorMessage = null,
                recentTransactions = listOf(
                    DashboardTransaction(
                        id = 1L,
                        title = "Penjualan Tunai",
                        description = "Indomie Goreng dan lainnya",
                        amount = 35000L,
                        time = "16.42",
                        type = DashboardTransactionType.SALE
                    ),
                    DashboardTransaction(
                        id = 2L,
                        title = "Pembelian Barang",
                        description = "Supplier Sembako",
                        amount = 250000L,
                        time = "15.30",
                        type = DashboardTransactionType.PURCHASE
                    ),
                    DashboardTransaction(
                        id = 3L,
                        title = "Penjualan Tunai",
                        description = "Aqua 600 ml dan lainnya",
                        amount = 18000L,
                        time = "14.25",
                        type = DashboardTransactionType.SALE
                    ),
                    DashboardTransaction(
                        id = 4L,
                        title = "Biaya Operasional",
                        description = "Pembayaran listrik",
                        amount = 150000L,
                        time = "12.15",
                        type = DashboardTransactionType.EXPENSE
                    ),
                    DashboardTransaction(
                        id = 5L,
                        title = "Pelunasan Bon",
                        description = "Pelanggan toko",
                        amount = 50000L,
                        time = "10.30",
                        type = DashboardTransactionType.RECEIVABLE_PAYMENT
                    )
                )
            )
        }
    }
}