package com.sinagastore.app.presentation.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.dao.CategoryDao
import com.sinagastore.app.data.local.dao.InventoryCatalogRow
import com.sinagastore.app.data.local.dao.StockMoveDao
import com.sinagastore.app.data.local.entity.CategoryEntity
import com.sinagastore.app.domain.repository.StockStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class InventoryFilter(
    val label: String
) {
    ALL("Semua"),
    AVAILABLE("Tersedia"),
    LOW("Menipis"),
    EMPTY("Habis"),
    UNTRACKED("Belum didata"),
    NEGATIVE("Perlu diperiksa")
}

enum class InventorySort(
    val label: String
) {
    NAME_ASC("Nama A-Z"),
    NAME_DESC("Nama Z-A"),
    STOCK_ASC("Stok Terendah"),
    STOCK_DESC("Stok Tertinggi"),
    PRICE_ASC("Harga Terendah"),
    PRICE_DESC("Harga Tertinggi")
}

fun InventoryCatalogRow.getStockStatus(): StockStatus {
    val currentQty = qty ?: return StockStatus.UNTRACKED

    return when {
        currentQty < 0L ->
            StockStatus.NEGATIVE

        currentQty == 0L ->
            StockStatus.EMPTY

        currentQty <= minQty ->
            StockStatus.LOW

        else ->
            StockStatus.AVAILABLE
    }
}

data class InventoryUiState(
    val products: List<InventoryCatalogRow> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Long? = null,
    val selectedFilter: InventoryFilter = InventoryFilter.ALL,
    val selectedSort: InventorySort = InventorySort.NAME_ASC,
    val totalProducts: Int = 0,
    val availableProducts: Int = 0,
    val lowStockProducts: Int = 0,
    val emptyProducts: Int = 0,
    val untrackedProducts: Int = 0,
    val negativeStockProducts: Int = 0,
    val totalStockValue: Long = 0L,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val selectedCategoryName: String
        get() = categories.firstOrNull {
            it.id == selectedCategoryId
        }?.name ?: "Semua Kategori"
}

private data class InventoryOptions(
    val categoryId: Long? = null,
    val filter: InventoryFilter = InventoryFilter.ALL,
    val sort: InventorySort = InventorySort.NAME_ASC
)

@OptIn(FlowPreview::class)
@HiltViewModel
class InventoryViewModel @Inject constructor(
    stockMoveDao: StockMoveDao,
    categoryDao: CategoryDao
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    val searchQuery: StateFlow<String> =
        _searchQuery.asStateFlow()

    private val options = MutableStateFlow(
        InventoryOptions()
    )

    private val debouncedSearch = _searchQuery
        .debounce(300L)
        .map { it.trim() }
        .distinctUntilChanged()

    val uiState: StateFlow<InventoryUiState> = combine(
        stockMoveDao.observeInventoryCatalog(),
        categoryDao.observeAllCategories(),
        debouncedSearch,
        options
    ) { products, categories, keyword, option ->

        val categoryId = option.categoryId?.takeIf { id ->
            categories.any { it.id == id }
        }

        val keywords = keyword
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val filtered = products.filter { product ->
            val searchableText = listOfNotNull(
                product.code,
                product.name,
                product.variant,
                product.categoryName,
                product.unitName
            ).joinToString(" ")

            val matchesSearch = keywords.all {
                searchableText.contains(
                    other = it,
                    ignoreCase = true
                )
            }

            val matchesCategory =
                categoryId == null ||
                        product.categoryId == categoryId

            val status = product.getStockStatus()

            val matchesFilter = when (option.filter) {
                InventoryFilter.ALL -> true

                InventoryFilter.AVAILABLE ->
                    status == StockStatus.AVAILABLE

                InventoryFilter.LOW ->
                    status == StockStatus.LOW

                InventoryFilter.EMPTY ->
                    status == StockStatus.EMPTY

                InventoryFilter.UNTRACKED ->
                    status == StockStatus.UNTRACKED

                InventoryFilter.NEGATIVE ->
                    status == StockStatus.NEGATIVE
            }

            matchesSearch &&
                    matchesCategory &&
                    matchesFilter
        }

        val sorted = when (option.sort) {
            InventorySort.NAME_ASC ->
                filtered.sortedBy {
                    it.displayName.lowercase()
                }

            InventorySort.NAME_DESC ->
                filtered.sortedByDescending {
                    it.displayName.lowercase()
                }

            InventorySort.STOCK_ASC ->
                filtered.sortedWith(
                    compareBy<InventoryCatalogRow> {
                        it.qty == null
                    }.thenBy {
                        it.qty
                    }
                )

            InventorySort.STOCK_DESC ->
                filtered.sortedWith(
                    compareBy<InventoryCatalogRow> {
                        it.qty == null
                    }.thenByDescending {
                        it.qty
                    }
                )

            InventorySort.PRICE_ASC ->
                filtered.sortedWith(
                    compareBy<InventoryCatalogRow> {
                        it.price == null
                    }.thenBy {
                        it.price
                    }
                )

            InventorySort.PRICE_DESC ->
                filtered.sortedWith(
                    compareBy<InventoryCatalogRow> {
                        it.price == null
                    }.thenByDescending {
                        it.price
                    }
                )
        }

        InventoryUiState(
            products = sorted,
            categories = categories,
            selectedCategoryId = categoryId,
            selectedFilter = option.filter,
            selectedSort = option.sort,
            totalProducts = products.size,

            availableProducts = products.count {
                it.getStockStatus() == StockStatus.AVAILABLE
            },

            lowStockProducts = products.count {
                it.getStockStatus() == StockStatus.LOW
            },

            emptyProducts = products.count {
                it.getStockStatus() == StockStatus.EMPTY
            },

            untrackedProducts = products.count {
                it.getStockStatus() == StockStatus.UNTRACKED
            },

            negativeStockProducts = products.count {
                it.getStockStatus() == StockStatus.NEGATIVE
            },

            totalStockValue = products.fold(0L) { total, product ->
                Math.addExact(
                    total,
                    product.stockValue ?: 0L
                )
            },

            isLoading = false
        )
    }
        .flowOn(Dispatchers.Default)
        .catch {
            emit(
                InventoryUiState(
                    isLoading = false,
                    errorMessage = "Gagal memuat inventaris."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = InventoryUiState()
        )

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun onCategorySelected(categoryId: Long?) {
        options.value = options.value.copy(
            categoryId = categoryId
        )
    }

    fun onFilterSelected(filter: InventoryFilter) {
        options.value = options.value.copy(
            filter = filter
        )
    }

    fun onSortSelected(sort: InventorySort) {
        options.value = options.value.copy(
            sort = sort
        )
    }

    fun resetFilters() {
        _searchQuery.value = ""
        options.value = InventoryOptions()
    }
}