package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.dao.AccountDao
import com.sinagastore.app.data.local.dao.StoreDao
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.AccountEntity
import com.sinagastore.app.data.local.entity.StoreEntity
import com.sinagastore.app.domain.model.Store
import com.sinagastore.app.domain.model.StoreAccount
import com.sinagastore.app.domain.model.StoreInitialization
import com.sinagastore.app.domain.repository.StoreRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class StoreRepositoryImpl @Inject constructor(
    private val database: SinagaDatabase,
    private val storeDao: StoreDao,
    private val accountDao: AccountDao
) : StoreRepository {

    override fun observeStore(): Flow<Store?> {
        return storeDao.observeStore()
            .map { entity ->
                entity?.toDomain()
            }
            .distinctUntilChanged()
    }

    override suspend fun getStore(): Store? {
        return storeDao.getStore()?.toDomain()
    }

    override suspend fun isStoreInitialized(): Boolean {
        return storeDao.isStoreInitialized()
    }

    override fun observeAccounts(): Flow<List<StoreAccount>> {
        return accountDao.observeAllAccounts()
            .map { accounts ->
                accounts.map { it.toDomain() }
            }
            .distinctUntilChanged()
    }

    override suspend fun getAccounts(): List<StoreAccount> {
        return accountDao.getAllAccounts().map {
            it.toDomain()
        }
    }

    override suspend fun initializeStore(
        initialization: StoreInitialization
    ) {
        database.withTransaction {

            check(!storeDao.isStoreInitialized()) {
                "Profil toko sudah tersedia."
            }

            val storeName = initialization.name.trim()
            val startDate = LocalDate.parse(initialization.startDay)
            val zone = ZoneId.of(initialization.zone)

            require(storeName.isNotBlank()) {
                "Nama toko wajib diisi."
            }

            require(!startDate.isAfter(LocalDate.now(zone))) {
                "Tanggal mulai tidak boleh melebihi hari ini."
            }

            val store = StoreEntity(
                id = 1L,
                name = storeName,
                startDay = startDate.toString(),
                zone = zone.id
            )

            storeDao.upsertStore(store)

            val timestamp = System.currentTimeMillis()

            initialization.openingBalances.forEach { balance ->

                require(balance.amount >= 0L) {
                    "Saldo awal tidak boleh negatif."
                }

                val account = accountDao.getAccountById(
                    balance.accountId
                )

                checkNotNull(account) {
                    "Akun kas tidak ditemukan."
                }

                check(account.opening == null) {
                    "Saldo awal ${account.name} sudah tersedia."
                }

                val updatedRows = accountDao.initializeOpeningBalance(
                    accountId = balance.accountId,
                    opening = balance.amount,
                    openedMs = timestamp
                )

                check(updatedRows == 1) {
                    "Gagal menyimpan saldo awal ${account.name}."
                }
            }
        }
    }

    override suspend fun updateStoreName(
        name: String
    ): Boolean {
        val normalizedName = name.trim()

        require(normalizedName.isNotBlank()) {
            "Nama toko tidak boleh kosong."
        }

        return storeDao.updateStoreName(
            name = normalizedName
        ) > 0
    }

    override suspend fun initializeAccountBalance(
        accountId: Long,
        amount: Long
    ): Boolean {
        require(amount >= 0L) {
            "Saldo awal tidak boleh negatif."
        }

        return database.withTransaction {

            val account = accountDao.getAccountById(accountId)
                ?: return@withTransaction false

            if (account.opening != null) {
                return@withTransaction false
            }

            accountDao.initializeOpeningBalance(
                accountId = accountId,
                opening = amount,
                openedMs = System.currentTimeMillis()
            ) == 1
        }
    }

    private fun StoreEntity.toDomain(): Store {
        return Store(
            id = id,
            name = name,
            startDay = startDay,
            zone = zone
        )
    }

    private fun AccountEntity.toDomain(): StoreAccount {
        return StoreAccount(
            id = id,
            name = name,
            openingBalance = opening,
            openedMs = openedMs
        )
    }
}