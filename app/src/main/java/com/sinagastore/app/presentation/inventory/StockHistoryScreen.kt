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
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.data.local.dao.StockHistoryRow
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.ui.component.SinagaCard
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class StockHistoryFilter(
    val label: String
) {
    ALL("Semua"),
    INCOMING("Masuk"),
    OUTGOING("Keluar"),
    OPENING("Stok Awal"),
    ADJUSTMENT("Penyesuaian"),
    PURCHASE("Pembelian"),
    SALE("Penjualan"),
    RETURN("Retur")
}

data class StockHistoryEntry(
    val movement: StockHistoryRow,
    val balanceQty: Long?,
    val balanceValue: Long?,
    val dateTime: String
)

data class StockHistoryUiState(
    val productName: String = "",
    val productCode: String = "",
    val unitName: String = "",
    val entries: List<StockHistoryEntry> = emptyList(),
    val filter: StockHistoryFilter = StockHistoryFilter.ALL,
    val currentQty: Long? = null,
    val currentValue: Long? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val filteredEntries: List<StockHistoryEntry>
        get() = entries.filter { entry ->
            val movement = entry.movement

            when (filter) {
                StockHistoryFilter.ALL -> true

                StockHistoryFilter.INCOMING ->
                    movement.deltaQty > 0L

                StockHistoryFilter.OUTGOING ->
                    movement.deltaQty < 0L

                StockHistoryFilter.OPENING ->
                    movement.kind == "OPEN"

                StockHistoryFilter.ADJUSTMENT ->
                    movement.kind == "ADJUST"

                StockHistoryFilter.PURCHASE ->
                    movement.kind == "BUY"

                StockHistoryFilter.SALE ->
                    movement.kind == "SALE"

                StockHistoryFilter.RETURN ->
                    movement.kind == "SALE_RETURN" ||
                            movement.kind == "BUY_RETURN"
            }
        }
}

@HiltViewModel
class StockHistoryViewModel @Inject constructor(
    private val database: SinagaDatabase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId =
        savedStateHandle.get<Long>("productId") ?: 0L

    private val _uiState = MutableStateFlow(
        StockHistoryUiState()
    )

    val uiState: StateFlow<StockHistoryUiState> =
        _uiState.asStateFlow()

    private var loadJob: Job? = null

    private val formatter = DateTimeFormatter.ofPattern(
        "dd MMM yyyy, HH:mm",
        Locale.forLanguageTag("id-ID")
    )

    init {
        loadHistory()
    }

    fun loadHistory() {
        loadJob?.cancel()

        if (productId <= 0L) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "ID barang tidak valid."
                )
            }

            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        loadJob = viewModelScope.launch {
            combine(
                database.productDao()
                    .observeProductById(productId),

                database.unitDao()
                    .observeAllUnits(),

                database.stockMoveDao()
                    .observeStockHistory(productId),

                database.stockMoveDao()
                    .observeInventoryByProduct(productId),

                database.storeDao()
                    .observeStore()
            ) { product, units, movements, inventory, store ->

                requireNotNull(product) {
                    "Barang tidak ditemukan."
                }

                val unitName = units.firstOrNull {
                    it.id == product.baseUnitId
                }?.name ?: "-"

                val zone = store?.zone?.let {
                    ZoneId.of(it)
                } ?: ZoneId.systemDefault()

                val openingTime = movements
                    .filter { it.kind == "OPEN" }
                    .maxOfOrNull { it.atMs }

                var balanceQty = 0L
                var balanceValue = 0L

                val history = movements.map { movement ->
                    val included = openingTime != null &&
                            (
                                    movement.atMs > openingTime ||
                                            (
                                                    movement.atMs == openingTime &&
                                                            movement.kind == "OPEN"
                                                    )
                                    )

                    if (included) {
                        balanceQty = Math.addExact(
                            balanceQty,
                            movement.deltaQty
                        )

                        balanceValue = Math.addExact(
                            balanceValue,
                            movement.deltaValue
                        )
                    }

                    val dateTime = Instant
                        .ofEpochMilli(movement.atMs)
                        .atZone(zone)
                        .format(formatter)

                    StockHistoryEntry(
                        movement = movement,
                        balanceQty = if (included) {
                            balanceQty
                        } else {
                            null
                        },
                        balanceValue = if (included) {
                            balanceValue
                        } else {
                            null
                        },
                        dateTime = dateTime
                    )
                }

                StockHistoryUiState(
                    productName = listOfNotNull(
                        product.name,
                        product.variant?.takeIf {
                            it.isNotBlank()
                        }
                    ).joinToString(" "),
                    productCode = product.code,
                    unitName = unitName,
                    entries = history.asReversed(),
                    currentQty = inventory?.qty,
                    currentValue = inventory?.stockValue,
                    isLoading = false
                )
            }
                .flowOn(Dispatchers.Default)
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage =
                                "Gagal memuat riwayat stok."
                        )
                    }
                }
                .collect { result ->
                    _uiState.update { state ->
                        result.copy(
                            filter = state.filter
                        )
                    }
                }
        }
    }

    fun selectFilter(filter: StockHistoryFilter) {
        _uiState.update {
            it.copy(filter = filter)
        }
    }
}

@Composable
fun StockHistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StockHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val entries = state.filteredEntries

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
                text = "Riwayat Stok",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Pantau seluruh perubahan persediaan barang.",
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
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.errorMessage != null -> {
                item {
                    SinagaCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage
                                ?: "Terjadi kesalahan.",
                            color = MaterialTheme.colorScheme.error
                        )

                        TextButton(
                            onClick = viewModel::loadHistory
                        ) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }

            else -> {
                item {
                    StockHistorySummary(
                        state = state
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(
                                rememberScrollState()
                            ),
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        StockHistoryFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = {
                                    viewModel.selectFilter(filter)
                                },
                                label = {
                                    Text(filter.label)
                                }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "${entries.size} dari ${state.entries.size} pergerakan stok",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (entries.isEmpty()) {
                    item {
                        SinagaCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum Ada Riwayat",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = if (state.entries.isEmpty()) {
                                    "Barang belum memiliki pergerakan stok."
                                } else {
                                    "Tidak ada pergerakan yang sesuai dengan filter."
                                }
                            )
                        }
                    }
                } else {
                    items(
                        items = entries,
                        key = { it.movement.id }
                    ) { entry ->
                        StockHistoryItem(
                            entry = entry,
                            unitName = state.unitName
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StockHistorySummary(
    state: StockHistoryUiState
) {
    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = state.productName,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = state.productCode,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Stok Saat Ini",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = state.currentQty?.let {
                "${CurrencyFormatter.formatNumber(it)} ${state.unitName}"
            } ?: "Belum didata",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Nilai Persediaan",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = state.currentValue?.let {
                CurrencyFormatter.format(it)
            } ?: "-",
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun StockHistoryItem(
    entry: StockHistoryEntry,
    unitName: String
) {
    val movement = entry.movement

    val title = when (movement.kind) {
        "OPEN" -> "Stok Awal"
        "BUY" -> "Pembelian"
        "SALE" -> "Penjualan"
        "BUY_RETURN" -> "Retur Pembelian"
        "SALE_RETURN" -> "Retur Penjualan"
        "ADJUST" -> "Penyesuaian Stok"
        else -> movement.kind
    }

    val movementColor = when {
        movement.deltaQty > 0L ->
            MaterialTheme.colorScheme.primary

        movement.deltaQty < 0L ->
            MaterialTheme.colorScheme.error

        else ->
            MaterialTheme.colorScheme.onSurfaceVariant
    }

    val quantityText = if (movement.deltaQty > 0L) {
        "+${CurrencyFormatter.formatNumber(movement.deltaQty)}"
    } else {
        CurrencyFormatter.formatNumber(movement.deltaQty)
    }

    SinagaCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "$quantityText $unitName",
                style = MaterialTheme.typography.titleMedium,
                color = movementColor
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = entry.dateTime,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Dokumen #${movement.docId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = "Perubahan Nilai",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = CurrencyFormatter.formatSigned(
                movement.deltaValue
            ),
            style = MaterialTheme.typography.titleSmall,
            color = movementColor
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Saldo Setelah Transaksi",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = entry.balanceQty?.let {
                "${CurrencyFormatter.formatNumber(it)} $unitName"
            } ?: "Di luar periode stok aktif",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Nilai Persediaan Setelah Transaksi",
            style = MaterialTheme.typography.bodySmall
        )

        Text(
            text = entry.balanceValue?.let {
                CurrencyFormatter.format(it)
            } ?: "-",
            style = MaterialTheme.typography.titleSmall
        )

        movement.note?.takeIf {
            it.isNotBlank()
        }?.let { note ->
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text(
                text = "Catatan",
                style = MaterialTheme.typography.labelLarge
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}