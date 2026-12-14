package com.sinagastore.app.domain.model

data class Store(
    val id: Long = 1L,
    val name: String,
    val startDay: String,
    val zone: String
)

data class StoreAccount(
    val id: Long,
    val name: String,
    val openingBalance: Long?,
    val openedMs: Long?
)

data class InitialAccountBalance(
    val accountId: Long,
    val amount: Long
)

data class StoreInitialization(
    val name: String,
    val startDay: String,
    val zone: String,
    val openingBalances: List<InitialAccountBalance> = emptyList()
)

sealed interface StoreInitializationResult {

    data object Success : StoreInitializationResult

    data class Error(
        val message: String
    ) : StoreInitializationResult
}