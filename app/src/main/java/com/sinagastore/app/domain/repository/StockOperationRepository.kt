package com.sinagastore.app.data.repository

import androidx.room.withTransaction
import com.sinagastore.app.data.local.database.SinagaDatabase
import com.sinagastore.app.data.local.entity.DocumentEntity
import com.sinagastore.app.data.local.entity.DocumentKind
import com.sinagastore.app.data.local.entity.InspectionEntity
import com.sinagastore.app.data.local.entity.ItemEntity
import com.sinagastore.app.data.local.entity.StockMoveEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

data class StockOperationProduct(
    val id: Long,
    val code: String,
    val name: String,
    val variant: String?,
    val unitName: String,
    val quantity: Long?,
    val stockValue: Long?,
    val startedMs: Long?
) {
    val displayName: String
        get() = listOfNotNull(
            name,
            variant?.takeIf { it.isNotBlank() }
        ).joinToString(" ")

    val isTracked: Boolean
        get() = startedMs != null

    val averageCost: Long?
        get() {
            val qty = quantity ?: return null
            val value = stockValue ?: return null

            if (qty <= 0L || value < 0L) return null

            return BigDecimal.valueOf(value)
                .divide(
                    BigDecimal.valueOf(qty),
                    0,
                    RoundingMode.HALF_UP
                )
                .longValueExact()
        }
}

class StockOperationRepository @Inject constructor(
    private val database: SinagaDatabase
) {
    private val productDao = database.productDao()
    private val unitDao = database.unitDao()
    private val packDao = database.packDao()
    private val documentDao = database.documentDao()
    private val itemDao = database.itemDao()
    private val stockMoveDao = database.stockMoveDao()
    private val inspectionDao = database.inspectionDao()
    private val periodLockDao = database.periodLockDao()
    private val storeDao = database.storeDao()

    fun observeProducts(): Flow<List<StockOperationProduct>> {
        return combine(
            productDao.observeActiveProducts(),
            unitDao.observeAllUnits(),
            stockMoveDao.observeAllInventory()
        ) { products, units, inventories ->

            val unitMap = units.associate {
                it.id to it.name
            }

            val inventoryMap = inventories.associateBy {
                it.id
            }

            products.map { product ->
                val inventory = inventoryMap[product.id]

                StockOperationProduct(
                    id = product.id,
                    code = product.code,
                    name = product.name,
                    variant = product.variant,
                    unitName = unitMap[product.baseUnitId] ?: "-",
                    quantity = inventory?.qty,
                    stockValue = inventory?.stockValue,
                    startedMs = inventory?.startedMs
                )
            }
        }
    }

    fun observeInspections(
        productId: Long
    ): Flow<List<InspectionEntity>> {
        return inspectionDao.observeInspectionsByProduct(
            productId = productId
        )
    }

    private suspend fun getTransactionDay(
        timestamp: Long
    ): String {
        val store = storeDao.getStore()
            ?: throw IllegalStateException(
                "Data toko belum tersedia."
            )

        val day = Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.of(store.zone))
            .toLocalDate()
            .toString()

        require(day >= store.startDay) {
            "Tanggal transaksi mendahului tanggal mulai toko."
        }

        require(!periodLockDao.isDayLocked(day)) {
            "Periode transaksi sudah ditutup."
        }

        return day
    }

    private suspend fun validateProduct(
        productId: Long
    ) {
        val product = productDao.getProductById(productId)
            ?: throw IllegalArgumentException(
                "Barang tidak ditemukan."
            )

        require(!product.archived) {
            "Barang sudah diarsipkan."
        }
    }

    suspend fun saveOpeningStock(
        productId: Long,
        quantity: Long,
        unitCost: Long
    ) {
        database.withTransaction {
            validateProduct(productId)

            require(quantity > 0L) {
                "Stok awal harus lebih dari nol."
            }

            require(unitCost >= 0L) {
                "Harga modal tidak boleh negatif."
            }

            val inventory = stockMoveDao.getInventoryByProduct(
                productId
            )

            require(inventory?.startedMs == null) {
                "Stok awal barang sudah pernah dicatat."
            }

            val basePack = packDao.getBasePack(productId)
                ?: throw IllegalStateException(
                    "Kemasan dasar tidak ditemukan."
                )

            val timestamp = System.currentTimeMillis()

            val day = getTransactionDay(timestamp)

            val totalValue = Math.multiplyExact(
                quantity,
                unitCost
            )

            val documentId = documentDao.insertDocument(
                DocumentEntity(
                    requestKey = "OPEN-$productId",
                    day = day,
                    atMs = timestamp,
                    kind = DocumentKind.OPEN,
                    amount = 0L,
                    label = "Stok Awal",
                    note = "Pencatatan persediaan awal barang"
                )
            )

            val itemId = itemDao.insertItem(
                ItemEntity(
                    docId = documentId,
                    packId = basePack.id,
                    qty = quantity,
                    factor = 1L,
                    actualPrice = unitCost,
                    costTotal = totalValue
                )
            )

            stockMoveDao.insertStockMove(
                StockMoveEntity(
                    itemId = itemId,
                    deltaQty = quantity,
                    deltaValue = totalValue
                )
            )

            val result = stockMoveDao.getInventoryByProduct(
                productId
            )

            check(
                result?.qty == quantity &&
                        result.stockValue == totalValue
            ) {
                "Saldo stok awal tidak sesuai."
            }
        }
    }

    suspend fun saveInspection(
        productId: Long,
        expected: Long,
        counted: Long
    ): Long {
        return database.withTransaction {
            validateProduct(productId)

            require(counted >= 0L) {
                "Stok fisik tidak boleh negatif."
            }

            val timestamp = System.currentTimeMillis()

            getTransactionDay(timestamp)

            val inventory = stockMoveDao.getInventoryByProduct(
                productId
            ) ?: throw IllegalStateException(
                "Data persediaan tidak ditemukan."
            )

            require(inventory.startedMs != null) {
                "Catat stok awal terlebih dahulu."
            }

            val currentStock = inventory.qty
                ?: throw IllegalStateException(
                    "Stok sistem belum tersedia."
                )

            require(currentStock == expected) {
                "Stok sistem berubah. Periksa kembali jumlah fisik."
            }

            val latest = inspectionDao.getLatestProductInspection(
                productId
            )

            require(
                latest == null ||
                        latest.adjustmentId != null ||
                        latest.expected == latest.counted ||
                        latest.expected != currentStock
            ) {
                "Masih ada hasil pemeriksaan yang menunggu penyesuaian."
            }

            inspectionDao.insertInspection(
                InspectionEntity(
                    atMs = timestamp,
                    productId = productId,
                    expected = expected,
                    counted = counted
                )
            )
        }
    }

    suspend fun approveAdjustment(
        inspectionId: Long,
        reason: String,
        fallbackUnitCost: Long?
    ) {
        database.withTransaction {
            require(reason.isNotBlank()) {
                "Alasan penyesuaian wajib diisi."
            }

            val inspection = inspectionDao.getInspectionById(
                inspectionId
            ) ?: throw IllegalArgumentException(
                "Pemeriksaan tidak ditemukan."
            )

            val productId = inspection.productId
                ?: throw IllegalArgumentException(
                    "Pemeriksaan bukan pemeriksaan barang."
                )

            validateProduct(productId)

            require(inspection.adjustmentId == null) {
                "Penyesuaian sudah dilakukan."
            }

            val latest = inspectionDao.getLatestProductInspection(
                productId
            )

            require(latest?.id == inspectionId) {
                "Gunakan hasil pemeriksaan terbaru."
            }

            val difference = Math.subtractExact(
                inspection.counted,
                inspection.expected
            )

            require(difference != 0L) {
                "Tidak ada selisih stok."
            }

            val inventory = stockMoveDao.getInventoryByProduct(
                productId
            ) ?: throw IllegalStateException(
                "Persediaan tidak ditemukan."
            )

            val currentQty = inventory.qty
                ?: throw IllegalStateException(
                    "Stok belum didata."
                )

            val currentValue = inventory.stockValue
                ?: throw IllegalStateException(
                    "Nilai persediaan belum tersedia."
                )

            require(currentQty == inspection.expected) {
                "Stok telah berubah. Lakukan pemeriksaan ulang."
            }

            require(currentQty >= 0L && currentValue >= 0L) {
                "Saldo negatif memerlukan pemeriksaan khusus."
            }

            require(currentQty != 0L || currentValue == 0L) {
                "Nilai persediaan tidak sesuai dengan stok nol."
            }

            val basePack = packDao.getBasePack(productId)
                ?: throw IllegalStateException(
                    "Kemasan dasar tidak ditemukan."
                )

            val timestamp = System.currentTimeMillis()

            require(timestamp > (inventory.startedMs ?: 0L)) {
                "Waktu penyesuaian harus setelah stok awal."
            }

            getTransactionDay(inspection.atMs)

            val day = getTransactionDay(timestamp)

            val absoluteQty = kotlin.math.abs(difference)

            val adjustmentValue: Long

            val unitCost: Long

            if (currentQty > 0L) {
                unitCost = BigDecimal.valueOf(currentValue)
                    .divide(
                        BigDecimal.valueOf(currentQty),
                        0,
                        RoundingMode.HALF_UP
                    )
                    .longValueExact()

                adjustmentValue = BigDecimal.valueOf(currentValue)
                    .multiply(
                        BigDecimal.valueOf(absoluteQty)
                    )
                    .divide(
                        BigDecimal.valueOf(currentQty),
                        0,
                        RoundingMode.HALF_UP
                    )
                    .longValueExact()
            } else {
                unitCost = fallbackUnitCost
                    ?: throw IllegalArgumentException(
                        "Harga modal wajib diisi karena stok sistem nol."
                    )

                require(unitCost >= 0L) {
                    "Harga modal tidak boleh negatif."
                }

                adjustmentValue = Math.multiplyExact(
                    absoluteQty,
                    unitCost
                )
            }

            val deltaValue = if (difference > 0L) {
                adjustmentValue
            } else {
                -adjustmentValue
            }

            val expectedValue = Math.addExact(
                currentValue,
                deltaValue
            )

            require(expectedValue >= 0L) {
                "Nilai persediaan tidak boleh negatif."
            }

            val documentId = documentDao.insertDocument(
                DocumentEntity(
                    requestKey = "ADJUST-$inspectionId",
                    day = day,
                    atMs = timestamp,
                    kind = DocumentKind.ADJUST,
                    amount = 0L,
                    label = "Penyesuaian Stok",
                    note = reason.trim()
                )
            )

            val itemId = itemDao.insertItem(
                ItemEntity(
                    docId = documentId,
                    packId = basePack.id,
                    qty = absoluteQty,
                    factor = 1L,
                    actualPrice = unitCost,
                    costTotal = adjustmentValue
                )
            )

            stockMoveDao.insertStockMove(
                StockMoveEntity(
                    itemId = itemId,
                    deltaQty = difference,
                    deltaValue = deltaValue
                )
            )

            val affectedRows = inspectionDao.attachAdjustment(
                inspectionId = inspectionId,
                adjustmentId = documentId,
                reason = reason.trim()
            )

            check(affectedRows == 1) {
                "Gagal menghubungkan hasil pemeriksaan."
            }

            val result = stockMoveDao.getInventoryByProduct(
                productId
            )

            check(
                result?.qty == inspection.counted &&
                        result.stockValue == expectedValue
            ) {
                "Saldo akhir persediaan tidak sesuai."
            }
        }
    }
}