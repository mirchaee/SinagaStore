package com.sinagastore.app.domain.usecase

import com.sinagastore.app.domain.model.StoreInitialization
import com.sinagastore.app.domain.model.StoreInitializationResult
import com.sinagastore.app.domain.repository.StoreRepository
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class InitializeStoreUseCase @Inject constructor(
    private val storeRepository: StoreRepository
) {

    suspend operator fun invoke(
        initialization: StoreInitialization
    ): StoreInitializationResult {

        val storeName = initialization.name.trim()

        if (storeName.isBlank()) {
            return StoreInitializationResult.Error(
                "Nama toko wajib diisi."
            )
        }

        if (storeName.length > 100) {
            return StoreInitializationResult.Error(
                "Nama toko maksimal 100 karakter."
            )
        }

        val zone = runCatching {
            ZoneId.of(initialization.zone)
        }.getOrNull()

        if (zone == null) {
            return StoreInitializationResult.Error(
                "Zona waktu tidak valid."
            )
        }

        val startDate = runCatching {
            LocalDate.parse(initialization.startDay)
        }.getOrNull()

        if (startDate == null) {
            return StoreInitializationResult.Error(
                "Tanggal mulai tidak valid."
            )
        }

        if (startDate.isAfter(LocalDate.now(zone))) {
            return StoreInitializationResult.Error(
                "Tanggal mulai tidak boleh melebihi hari ini."
            )
        }

        val balances = initialization.openingBalances

        if (balances.any { it.accountId <= 0L }) {
            return StoreInitializationResult.Error(
                "Akun kas tidak valid."
            )
        }

        if (balances.any { it.amount < 0L }) {
            return StoreInitializationResult.Error(
                "Saldo awal tidak boleh negatif."
            )
        }

        val accountIds = balances.map {
            it.accountId
        }

        if (accountIds.distinct().size != accountIds.size) {
            return StoreInitializationResult.Error(
                "Terdapat akun kas yang sama lebih dari sekali."
            )
        }

        return try {

            if (storeRepository.isStoreInitialized()) {
                return StoreInitializationResult.Error(
                    "Profil toko sudah tersedia."
                )
            }

            storeRepository.initializeStore(
                initialization.copy(
                    name = storeName,
                    startDay = startDate.toString(),
                    zone = zone.id
                )
            )

            StoreInitializationResult.Success

        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: IllegalArgumentException) {
            StoreInitializationResult.Error(
                exception.message ?: "Data toko tidak valid."
            )
        } catch (exception: IllegalStateException) {
            StoreInitializationResult.Error(
                exception.message ?: "Gagal menyimpan profil toko."
            )
        } catch (exception: Exception) {
            StoreInitializationResult.Error(
                "Terjadi kesalahan saat menyimpan data toko."
            )
        }
    }
}