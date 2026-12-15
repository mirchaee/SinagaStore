package com.sinagastore.app.presentation.setup

import com.sinagastore.app.domain.model.StoreAccount
import java.time.LocalDate
import java.time.ZoneId

data class StoreSetupUiState(
    val storeName: String = "Sinaga Store",
    val zone: String = defaultStoreZone(),
    val startDate: LocalDate = LocalDate.now(ZoneId.of(zone)),
    val accounts: List<StoreAccount> = emptyList(),
    val openingBalances: Map<Long, String> = emptyMap(),
    val isChecking: Boolean = true,
    val isInitialized: Boolean = false,
    val isSaving: Boolean = false,
    val hasLoadError: Boolean = false,
    val storeNameError: String? = null,
    val dateError: String? = null,
    val errorMessage: String? = null
)

enum class IndonesianTimeZone(
    val zoneId: String,
    val label: String
) {
    WIB(
        zoneId = "Asia/Jakarta",
        label = "WIB (UTC+7)"
    ),

    WITA(
        zoneId = "Asia/Makassar",
        label = "WITA (UTC+8)"
    ),

    WIT(
        zoneId = "Asia/Jayapura",
        label = "WIT (UTC+9)"
    )
}

fun defaultStoreZone(): String {
    val currentZone = ZoneId.systemDefault()

    val offset = currentZone.rules
        .getOffset(java.time.Instant.now())
        .totalSeconds / 3600

    return when (offset) {
        8 -> IndonesianTimeZone.WITA.zoneId
        9 -> IndonesianTimeZone.WIT.zoneId
        else -> IndonesianTimeZone.WIB.zoneId
    }
}