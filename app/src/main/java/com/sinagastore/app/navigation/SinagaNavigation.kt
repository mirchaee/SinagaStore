package com.sinagastore.app.navigation

import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sinagastore.app.data.local.entity.PartyRole
import com.sinagastore.app.presentation.dashboard.DashboardAction
import com.sinagastore.app.presentation.dashboard.DashboardScreen
import com.sinagastore.app.presentation.inventory.AddProductScreen
import com.sinagastore.app.presentation.inventory.ArchivedProductScreen
import com.sinagastore.app.presentation.inventory.CategoryScreen
import com.sinagastore.app.presentation.inventory.InventoryScreen
import com.sinagastore.app.presentation.inventory.ProductDetailScreen
import com.sinagastore.app.presentation.inventory.ProductDetailViewModel
import com.sinagastore.app.presentation.inventory.ProductManagementScreen
import com.sinagastore.app.presentation.inventory.StockFormScreen
import com.sinagastore.app.presentation.inventory.StockHistoryScreen
import com.sinagastore.app.presentation.inventory.StockOperationScreen
import com.sinagastore.app.presentation.inventory.UnitScreen
import com.sinagastore.app.presentation.party.PartyScreen
import com.sinagastore.app.presentation.preview.DesignSystemScreen
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaButtonType
import com.sinagastore.app.ui.component.SinagaCard

private const val PRODUCT_DETAIL_ROUTE =
    "product_detail/{productCode}"

private const val PRODUCT_MANAGEMENT_ROUTE =
    "product_management/{productId}"

private const val ARCHIVED_PRODUCT_ROUTE =
    "archived_products"

private const val STOCK_FORM_ROUTE =
    "stock_form/{productId}"

private const val STOCK_HISTORY_ROUTE =
    "stock_history/{productId}"

@Composable
fun SinagaNavigation(
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentDestination = SinagaDestination.fromRoute(
        backStackEntry?.destination?.route
    )

    val showBottomBar =
        currentDestination?.isBottomBar == true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                SinagaBottomBar(
                    currentDestination = currentDestination,
                    onDestinationSelected = { destination ->
                        navController.navigateToMainDestination(
                            destination
                        )
                    }
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = SinagaDestination.DASHBOARD.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(SinagaDestination.DASHBOARD.route) {
                DashboardScreen(
                    onAction = { action ->
                        val destination = when (action) {
                            DashboardAction.SALE ->
                                SinagaDestination.SALE

                            DashboardAction.PURCHASE ->
                                SinagaDestination.PURCHASE

                            DashboardAction.EXPENSE ->
                                SinagaDestination.EXPENSE

                            DashboardAction.PERSONAL_WITHDRAWAL ->
                                SinagaDestination.PERSONAL_WITHDRAWAL

                            DashboardAction.INVENTORY ->
                                SinagaDestination.INVENTORY

                            DashboardAction.RECEIVABLE ->
                                SinagaDestination.RECEIVABLE

                            DashboardAction.PAYABLE ->
                                SinagaDestination.PAYABLE

                            DashboardAction.TRANSACTION_HISTORY ->
                                SinagaDestination.TRANSACTION_HISTORY

                            DashboardAction.REPORT ->
                                SinagaDestination.REPORT
                        }

                        navController.openDestination(destination)
                    }
                )
            }

            composable(SinagaDestination.INVENTORY.route) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                navController.navigate(
                                    ARCHIVED_PRODUCT_ROUTE
                                ) {
                                    launchSingleTop = true
                                }
                            }
                        ) {
                            Text("Arsip Barang")
                        }
                    }

                    InventoryScreen(
                        onAddProduct = {
                            navController.openDestination(
                                SinagaDestination.ADD_PRODUCT
                            )
                        },
                        onCategory = {
                            navController.openDestination(
                                SinagaDestination.CATEGORY
                            )
                        },
                        onUnit = {
                            navController.openDestination(
                                SinagaDestination.UNIT
                            )
                        },
                        onStockOpname = {
                            navController.openDestination(
                                SinagaDestination.STOCK_OPNAME
                            )
                        },
                        onProductClick = { productCode ->
                            navController.openProductDetail(
                                productCode
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            composable(
                route = PRODUCT_DETAIL_ROUTE,
                arguments = listOf(
                    navArgument("productCode") {
                        type = NavType.StringType
                    }
                )
            ) {
                val detailViewModel: ProductDetailViewModel =
                    hiltViewModel()

                val detailState by detailViewModel.uiState
                    .collectAsStateWithLifecycle()

                val detail = detailState.detail

                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (detail != null) {
                        val product = detail.product

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(
                                    rememberScrollState()
                                )
                                .padding(horizontal = 12.dp),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            if (!product.archived) {
                                TextButton(
                                    onClick = {
                                        navController.openProductManagement(
                                            product.id
                                        )
                                    }
                                ) {
                                    Text("Kelola Barang")
                                }

                                TextButton(
                                    onClick = {
                                        navController.openStockForm(
                                            product.id
                                        )
                                    }
                                ) {
                                    Text(
                                        if (detail.quantity == null) {
                                            "Catat Stok Awal"
                                        } else {
                                            "Stok Opname"
                                        }
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    navController.openStockHistory(
                                        product.id
                                    )
                                }
                            ) {
                                Text("Riwayat Stok")
                            }
                        }
                    }

                    ProductDetailScreen(
                        onBack = {
                            navController.popBackStack()
                        },
                        modifier = Modifier.weight(1f),
                        viewModel = detailViewModel
                    )
                }
            }

            composable(
                route = PRODUCT_MANAGEMENT_ROUTE,
                arguments = listOf(
                    navArgument("productId") {
                        type = NavType.LongType
                    }
                )
            ) {
                ProductManagementScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onArchived = {
                        val returned = navController.popBackStack(
                            route = SinagaDestination.INVENTORY.route,
                            inclusive = false
                        )

                        if (!returned) {
                            navController.navigateToMainDestination(
                                SinagaDestination.INVENTORY
                            )
                        }
                    }
                )
            }

            composable(ARCHIVED_PRODUCT_ROUTE) {
                ArchivedProductScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.ADD_PRODUCT.route) {
                AddProductScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onSaved = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.CATEGORY.route) {
                CategoryScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.UNIT.route) {
                UnitScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.STOCK_OPNAME.route) {
                StockOperationScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onProductSelected = { productId ->
                        navController.openStockForm(productId)
                    }
                )
            }

            composable(
                route = STOCK_FORM_ROUTE,
                arguments = listOf(
                    navArgument("productId") {
                        type = NavType.LongType
                    }
                )
            ) {
                StockFormScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = STOCK_HISTORY_ROUTE,
                arguments = listOf(
                    navArgument("productId") {
                        type = NavType.LongType
                    }
                )
            ) {
                StockHistoryScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.CUSTOMER.route) {
                PartyScreen(
                    pageRole = PartyRole.CUSTOMER,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.SUPPLIER.route) {
                PartyScreen(
                    pageRole = PartyRole.SUPPLIER,
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(SinagaDestination.TRANSACTION.route) {
                SinagaMenuScreen(
                    title = "Transaksi",
                    description = "Kelola seluruh transaksi usaha.",
                    destinations = listOf(
                        SinagaDestination.SALE,
                        SinagaDestination.PURCHASE,
                        SinagaDestination.EXPENSE,
                        SinagaDestination.CAPITAL,
                        SinagaDestination.PERSONAL_WITHDRAWAL,
                        SinagaDestination.RECEIVABLE,
                        SinagaDestination.PAYABLE,
                        SinagaDestination.RETURN,
                        SinagaDestination.TRANSACTION_HISTORY
                    ),
                    onDestinationSelected = {
                        navController.openDestination(it)
                    }
                )
            }

            composable(SinagaDestination.REPORT.route) {
                SinagaMenuScreen(
                    title = "Laporan",
                    description = "Pantau dan periksa kondisi usaha.",
                    destinations = listOf(
                        SinagaDestination.TRANSACTION_HISTORY,
                        SinagaDestination.AUDIT,
                        SinagaDestination.PERIOD_LOCK
                    ),
                    onDestinationSelected = {
                        navController.openDestination(it)
                    }
                )
            }

            composable(SinagaDestination.MORE.route) {
                SinagaMenuScreen(
                    title = "Lainnya",
                    description = "Kelola data pendukung dan pengaturan.",
                    destinations = listOf(
                        SinagaDestination.CUSTOMER,
                        SinagaDestination.SUPPLIER,
                        SinagaDestination.BACKUP,
                        SinagaDestination.SETTINGS,
                        SinagaDestination.DESIGN_SYSTEM
                    ),
                    onDestinationSelected = {
                        navController.openDestination(it)
                    }
                )
            }

            composable(SinagaDestination.DESIGN_SYSTEM.route) {
                DesignSystemScreen(
                    isDarkMode = isDarkMode,
                    onDarkModeChange = onDarkModeChange
                )
            }

            SinagaDestination.entries
                .filter {
                    !it.isBottomBar &&
                            it != SinagaDestination.DESIGN_SYSTEM &&
                            it != SinagaDestination.ADD_PRODUCT &&
                            it != SinagaDestination.CATEGORY &&
                            it != SinagaDestination.UNIT &&
                            it != SinagaDestination.STOCK_OPNAME &&
                            it != SinagaDestination.CUSTOMER &&
                            it != SinagaDestination.SUPPLIER
                }
                .forEach { destination ->
                    composable(destination.route) {
                        SinagaPlaceholderScreen(
                            title = destination.title,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
        }
    }
}

private fun NavHostController.openProductDetail(
    productCode: String
) {
    if (productCode.isBlank()) return

    val encodedCode = Uri.encode(productCode)

    navigate("product_detail/$encodedCode") {
        launchSingleTop = true
    }
}

private fun NavHostController.openProductManagement(
    productId: Long
) {
    if (productId <= 0L) return

    navigate("product_management/$productId") {
        launchSingleTop = true
    }
}

private fun NavHostController.openStockForm(
    productId: Long
) {
    if (productId <= 0L) return

    navigate("stock_form/$productId") {
        launchSingleTop = true
    }
}

private fun NavHostController.openStockHistory(
    productId: Long
) {
    if (productId <= 0L) return

    navigate("stock_history/$productId") {
        launchSingleTop = true
    }
}

private fun NavHostController.navigateToMainDestination(
    destination: SinagaDestination
) {
    if (currentDestination?.route == destination.route) {
        return
    }

    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }

        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.openDestination(
    destination: SinagaDestination
) {
    if (destination.isBottomBar) {
        navigateToMainDestination(destination)
    } else {
        navigate(destination.route) {
            launchSingleTop = true
        }
    }
}

@Composable
private fun SinagaBottomBar(
    currentDestination: SinagaDestination?,
    onDestinationSelected: (SinagaDestination) -> Unit
) {
    Column {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant
        )

        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            SinagaDestination.bottomBarDestinations.forEach { destination ->

                val selected = currentDestination == destination

                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        onDestinationSelected(destination)
                    },
                    icon = {
                        SinagaNavigationIcon(destination)
                    },
                    label = {
                        Text(
                            text = destination.title,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor =
                            MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor =
                            MaterialTheme.colorScheme.primary,
                        indicatorColor =
                            MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor =
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor =
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun SinagaNavigationIcon(
    destination: SinagaDestination
) {
    val color = LocalContentColor.current

    Canvas(
        modifier = Modifier.size(24.dp)
    ) {
        val unit = size.minDimension / 24f

        val stroke = Stroke(
            width = 1.8f * unit,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        fun point(x: Float, y: Float): Offset {
            return Offset(x * unit, y * unit)
        }

        fun line(
            startX: Float,
            startY: Float,
            endX: Float,
            endY: Float
        ) {
            drawLine(
                color = color,
                start = point(startX, startY),
                end = point(endX, endY),
                strokeWidth = 1.8f * unit,
                cap = StrokeCap.Round
            )
        }

        when (destination) {
            SinagaDestination.DASHBOARD -> {
                val path = Path().apply {
                    moveTo(3f * unit, 10f * unit)
                    lineTo(12f * unit, 3f * unit)
                    lineTo(21f * unit, 10f * unit)
                    lineTo(21f * unit, 21f * unit)
                    lineTo(15f * unit, 21f * unit)
                    lineTo(15f * unit, 14f * unit)
                    lineTo(9f * unit, 14f * unit)
                    lineTo(9f * unit, 21f * unit)
                    lineTo(3f * unit, 21f * unit)
                    close()
                }

                drawPath(
                    path = path,
                    color = color,
                    style = stroke
                )
            }

            SinagaDestination.INVENTORY -> {
                val path = Path().apply {
                    moveTo(12f * unit, 3f * unit)
                    lineTo(21f * unit, 7.5f * unit)
                    lineTo(21f * unit, 16.5f * unit)
                    lineTo(12f * unit, 21f * unit)
                    lineTo(3f * unit, 16.5f * unit)
                    lineTo(3f * unit, 7.5f * unit)
                    close()
                }

                drawPath(
                    path = path,
                    color = color,
                    style = stroke
                )

                line(3f, 7.5f, 12f, 12f)
                line(21f, 7.5f, 12f, 12f)
                line(12f, 12f, 12f, 21f)
            }

            SinagaDestination.TRANSACTION -> {
                line(3f, 7f, 21f, 7f)
                line(17f, 3f, 21f, 7f)
                line(17f, 11f, 21f, 7f)
                line(3f, 17f, 21f, 17f)
                line(3f, 17f, 7f, 13f)
                line(3f, 17f, 7f, 21f)
            }

            SinagaDestination.REPORT -> {
                drawRoundRect(
                    color = color,
                    topLeft = point(3f, 3f),
                    size = Size(
                        18f * unit,
                        18f * unit
                    ),
                    cornerRadius = CornerRadius(
                        3f * unit,
                        3f * unit
                    ),
                    style = stroke
                )

                line(8f, 16f, 8f, 12f)
                line(12f, 16f, 12f, 8f)
                line(16f, 16f, 16f, 10f)
            }

            SinagaDestination.MORE -> {
                listOf(5f, 12f, 19f).forEach { x ->
                    drawCircle(
                        color = color,
                        radius = 1.8f * unit,
                        center = point(x, 12f)
                    )
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun SinagaMenuScreen(
    title: String,
    description: String,
    destinations: List<SinagaDestination>,
    onDestinationSelected: (SinagaDestination) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))
            }
        }

        items(
            items = destinations,
            key = { it.route }
        ) { destination ->
            SinagaCard(
                onClick = {
                    onDestinationSelected(destination)
                }
            ) {
                Text(
                    text = destination.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SinagaPlaceholderScreen(
    title: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Fitur ini sedang dalam tahap pengembangan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        SinagaButton(
            text = "Kembali",
            type = SinagaButtonType.SECONDARY,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        )
    }
}