package com.sinagastore.app.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sinagastore.app.presentation.dashboard.DashboardAction
import com.sinagastore.app.presentation.dashboard.DashboardScreen
import com.sinagastore.app.presentation.preview.DesignSystemScreen
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaButtonType
import com.sinagastore.app.ui.component.SinagaCard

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

    val showBottomBar = currentDestination?.isBottomBar == true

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
                SinagaMenuScreen(
                    title = "Inventaris",
                    description = "Kelola barang dan persediaan toko.",
                    destinations = listOf(
                        SinagaDestination.ADD_PRODUCT,
                        SinagaDestination.CATEGORY,
                        SinagaDestination.UNIT,
                        SinagaDestination.STOCK_OPNAME
                    ),
                    onDestinationSelected = {
                        navController.openDestination(it)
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
                            it != SinagaDestination.DESIGN_SYSTEM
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
                        SinagaNavigationIcon(
                            destination = destination
                        )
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

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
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

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Fitur ini sedang dalam tahap pengembangan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        SinagaButton(
            text = "Kembali",
            type = SinagaButtonType.SECONDARY,
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        )
    }
}