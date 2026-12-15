package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.dao.UnitDao
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class UnitRepository @Inject constructor(
    private val database: SinagaDatabase,
    private val unitDao: UnitDao
) {

    fun observeUnits(): Flow<List<UnitEntity>> {
        return unitDao.observeAllUnits()
    }

    fun searchUnits(
        keyword: String
    ): Flow<List<UnitEntity>> {
        return unitDao.searchUnits(
            keyword = keyword.trim()
        )
    }

    suspend fun getUnitById(
        unitId: Long
    ): UnitEntity? {
        return unitDao.getUnitById(unitId)
    }

    suspend fun countProducts(
        unitId: Long
    ): Long {
        return unitDao.countProductsByBaseUnit(
            unitId = unitId
        )
    }

    suspend fun countPacks(
        unitId: Long
    ): Long {
        return unitDao.countPacksByUnit(
            unitId = unitId
        )
    }

    suspend fun isUnitUsed(
        unitId: Long
    ): Boolean {
        return unitDao.isUnitUsed(
            unitId = unitId
        )
    }

    suspend fun addUnit(
        name: String
    ): Long {
        return database.withTransaction {
            val normalizedName = name.trim()

            require(normalizedName.isNotBlank()) {
                "Nama satuan wajib diisi."
            }

            require(normalizedName.length <= 50) {
                "Nama satuan maksimal 50 karakter."
            }

            if (
                unitDao.isUnitNameExists(
                    name = normalizedName
                )
            ) {
                throw DuplicateUnitException()
            }

            unitDao.insertUnit(
                unit = UnitEntity(
                    name = normalizedName
                )
            )
        }
    }

    suspend fun updateUnit(
        unitId: Long,
        name: String
    ) {
        database.withTransaction {
            val normalizedName = name.trim()

            require(normalizedName.isNotBlank()) {
                "Nama satuan wajib diisi."
            }

            require(normalizedName.length <= 50) {
                "Nama satuan maksimal 50 karakter."
            }

            val existingUnit = unitDao.getUnitById(
                unitId = unitId
            ) ?: throw UnitNotFoundException()

            if (
                unitDao.isUnitNameExists(
                    name = normalizedName,
                    excludeId = unitId
                )
            ) {
                throw DuplicateUnitException()
            }

            val affectedRows = unitDao.updateUnit(
                unit = existingUnit.copy(
                    name = normalizedName
                )
            )

            if (affectedRows == 0) {
                throw UnitNotFoundException()
            }
        }
    }

    suspend fun deleteUnit(
        unitId: Long
    ) {
        database.withTransaction {
            unitDao.getUnitById(unitId)
                ?: throw UnitNotFoundException()

            val productCount =
                unitDao.countProductsByBaseUnit(
                    unitId = unitId
                )

            val packCount =
                unitDao.countPacksByUnit(
                    unitId = unitId
                )

            if (productCount > 0L || packCount > 0L) {
                throw UnitInUseException(
                    productCount = productCount,
                    packCount = packCount
                )
            }

            val affectedRows =
                unitDao.deleteUnitIfUnused(
                    unitId = unitId
                )

            if (affectedRows == 0) {
                throw IllegalStateException(
                    "Satuan tidak dapat dihapus."
                )
            }
        }
    }
}

class DuplicateUnitException :
    IllegalArgumentException(
        "Nama satuan sudah digunakan."
    )

class UnitNotFoundException :
    IllegalArgumentException(
        "Satuan tidak ditemukan."
    )

class UnitInUseException(
    val productCount: Long,
    val packCount: Long
) : IllegalStateException(
    "Satuan masih digunakan sebagai satuan dasar " +
            "oleh $productCount barang dan pada " +
            "$packCount data kemasan."
)