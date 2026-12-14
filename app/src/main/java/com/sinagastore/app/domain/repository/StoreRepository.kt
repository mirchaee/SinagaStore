package com.sinagastore.app.domain.repository

import com.sinagastore.app.domain.model.Store
import com.sinagastore.app.domain.model.StoreAccount
import com.sinagastore.app.domain.model.StoreInitialization
import kotlinx.coroutines.flow.Flow

interface StoreRepository {

    fun observeStore(): Flow<Store?>

    suspend fun getStore(): Store?

    suspend fun isStoreInitialized(): Boolean

    fun observeAccounts(): Flow<List<StoreAccount>>

    suspend fun getAccounts(): List<StoreAccount>

    suspend fun initializeStore(
        initialization: StoreInitialization
    )

    suspend fun updateStoreName(
        name: String
    ): Boolean

    suspend fun initializeAccountBalance(
        accountId: Long,
        amount: Long
    ): Boolean
}