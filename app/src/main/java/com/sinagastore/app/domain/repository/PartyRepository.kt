package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PartyRole
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PartyRepository @Inject constructor(
    private val database: SinagaDatabase
) {
    private val partyDao = database.partyDao()

    fun observeAllParties(): Flow<List<PartyEntity>> {
        return partyDao.observeAllParties()
    }

    fun observeCustomers(): Flow<List<PartyEntity>> {
        return partyDao.observeCustomers()
    }

    fun observeSuppliers(): Flow<List<PartyEntity>> {
        return partyDao.observeSuppliers()
    }

    suspend fun getPartyById(
        partyId: Long
    ): PartyEntity? {
        return partyDao.getPartyById(partyId)
    }

    suspend fun hasTransactionHistory(
        partyId: Long
    ): Boolean {
        return partyDao.hasTransactionHistory(partyId)
    }

    suspend fun addParty(
        name: String,
        phone: String?,
        role: PartyRole
    ): Long {
        return database.withTransaction {
            val normalizedName = name.trim()
            val normalizedPhone = normalizePhone(phone)

            validateParty(
                name = normalizedName,
                phone = normalizedPhone
            )

            if (
                normalizedPhone != null &&
                phoneExists(normalizedPhone)
            ) {
                throw DuplicatePartyPhoneException()
            }

            partyDao.insertParty(
                PartyEntity(
                    name = normalizedName,
                    phone = normalizedPhone,
                    role = role
                )
            )
        }
    }

    suspend fun updateParty(
        partyId: Long,
        name: String,
        phone: String?,
        role: PartyRole
    ) {
        database.withTransaction {
            val existingParty = partyDao.getPartyById(partyId)
                ?: throw IllegalArgumentException(
                    "Kontak tidak ditemukan."
                )

            val normalizedName = name.trim()
            val normalizedPhone = normalizePhone(phone)

            validateParty(
                name = normalizedName,
                phone = normalizedPhone
            )

            if (
                normalizedPhone != null &&
                phoneExists(
                    phone = normalizedPhone,
                    excludeId = partyId
                )
            ) {
                throw DuplicatePartyPhoneException()
            }

            if (
                existingParty.role != role &&
                role != PartyRole.BOTH &&
                partyDao.hasTransactionHistory(partyId)
            ) {
                throw IllegalArgumentException(
                    "Kontak memiliki riwayat transaksi. Gunakan peran Pelanggan dan Pemasok untuk mempertahankan peran sebelumnya."
                )
            }

            val affectedRows = partyDao.updateParty(
                existingParty.copy(
                    name = normalizedName,
                    phone = normalizedPhone,
                    role = role
                )
            )

            check(affectedRows == 1) {
                "Kontak gagal diperbarui."
            }
        }
    }

    suspend fun deleteParty(
        partyId: Long
    ) {
        database.withTransaction {
            partyDao.getPartyById(partyId)
                ?: throw IllegalArgumentException(
                    "Kontak tidak ditemukan."
                )

            if (partyDao.hasTransactionHistory(partyId)) {
                throw PartyInUseException()
            }

            val affectedRows = partyDao.deletePartyIfUnused(
                partyId = partyId
            )

            check(affectedRows == 1) {
                "Kontak gagal dihapus."
            }
        }
    }

    private suspend fun phoneExists(
        phone: String,
        excludeId: Long? = null
    ): Boolean {
        val alternatives = mutableSetOf(phone)

        if (phone.startsWith("+62")) {
            val localNumber = phone.removePrefix("+62")

            alternatives.add("0$localNumber")
            alternatives.add("62$localNumber")
        }

        for (number in alternatives) {
            if (
                partyDao.isPhoneExists(
                    phone = number,
                    excludeId = excludeId
                )
            ) {
                return true
            }
        }

        return false
    }

    private fun normalizePhone(
        value: String?
    ): String? {
        val phone = value
            ?.trim()
            ?.replace(" ", "")
            ?.replace("-", "")
            ?.takeIf { it.isNotBlank() }
            ?: return null

        return when {
            phone.startsWith("+62") -> phone

            phone.startsWith("62") -> "+$phone"

            phone.startsWith("0") ->
                "+62${phone.drop(1)}"

            phone.startsWith("8") ->
                "+62$phone"

            else -> phone
        }
    }

    private fun validateParty(
        name: String,
        phone: String?
    ) {
        require(name.isNotBlank()) {
            "Nama kontak wajib diisi."
        }

        require(name.length <= 150) {
            "Nama maksimal 150 karakter."
        }

        if (phone != null) {
            require(
                phone.matches(
                    Regex("^\\+?[0-9]{8,15}$")
                )
            ) {
                "Nomor telepon tidak valid."
            }
        }
    }
}

class DuplicatePartyPhoneException :
    IllegalArgumentException(
        "Nomor telepon sudah digunakan. Edit kontak yang tersedia jika ingin menambahkan peran."
    )

class PartyInUseException :
    IllegalStateException(
        "Kontak tidak dapat dihapus karena memiliki riwayat transaksi."
    )