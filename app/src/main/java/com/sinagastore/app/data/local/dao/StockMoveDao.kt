package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.StockMoveEntity
import com.sinagastore.app.data.local.view.InventoryView
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMoveDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStockMove(
        stockMove: StockMoveEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStockMoves(
        stockMoves: List<StockMoveEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM stock_move
        WHERE id = :stockMoveId
        LIMIT 1
        """
    )
    suspend fun getStockMoveById(
        stockMoveId: Long
    ): StockMoveEntity?

    @Query(
        """
        SELECT *
        FROM stock_move
        WHERE item_id = :itemId
        LIMIT 1
        """
    )
    suspend fun getStockMoveByItem(
        itemId: Long
    ): StockMoveEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM stock_move
            WHERE item_id = :itemId
        )
        """
    )
    suspend fun isStockMoveExists(
        itemId: Long
    ): Boolean

    @Query(
        """
        SELECT m.*
        FROM stock_move AS m
        INNER JOIN item AS i
            ON i.id = m.item_id
        WHERE i.doc_id = :documentId
        ORDER BY m.id ASC
        """
    )
    suspend fun getStockMovesByDocument(
        documentId: Long
    ): List<StockMoveEntity>

    @Query(
        """
        SELECT m.*
        FROM stock_move AS m
        INNER JOIN item AS i
            ON i.id = m.item_id
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        ORDER BY d.at_ms DESC, m.id DESC
        """
    )
    fun observeStockMovesByProduct(
        productId: Long
    ): Flow<List<StockMoveEntity>>

    @Query(
        """
        SELECT m.*
        FROM stock_move AS m
        INNER JOIN item AS i
            ON i.id = m.item_id
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        AND d.day BETWEEN :startDay AND :endDay
        ORDER BY d.at_ms DESC, m.id DESC
        """
    )
    fun observeStockMovesByPeriod(
        productId: Long,
        startDay: String,
        endDay: String
    ): Flow<List<StockMoveEntity>>

    @Query(
        """
        SELECT *
        FROM inventory
        WHERE id = :productId
        LIMIT 1
        """
    )
    suspend fun getInventoryByProduct(
        productId: Long
    ): InventoryView?

    @Query(
        """
        SELECT *
        FROM inventory
        WHERE id = :productId
        LIMIT 1
        """
    )
    fun observeInventoryByProduct(
        productId: Long
    ): Flow<InventoryView?>

    @Query(
        """
        SELECT v.*
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        ORDER BY v.name COLLATE NOCASE ASC
        """
    )
    fun observeAllInventory(): Flow<List<InventoryView>>

    @Query(
        """
        SELECT qty
        FROM inventory
        WHERE id = :productId
        LIMIT 1
        """
    )
    suspend fun getCurrentStock(
        productId: Long
    ): Long?

    @Query(
        """
        SELECT qty
        FROM inventory
        WHERE id = :productId
        LIMIT 1
        """
    )
    fun observeCurrentStock(
        productId: Long
    ): Flow<Long?>

    @Query(
        """
        SELECT stock_value
        FROM inventory
        WHERE id = :productId
        LIMIT 1
        """
    )
    suspend fun getCurrentStockValue(
        productId: Long
    ): Long?

    @Query(
        """
        SELECT v.*
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.qty IS NOT NULL
        AND v.qty > 0
        AND v.qty <= p.min_qty
        ORDER BY v.qty ASC
        """
    )
    fun observeLowStockProducts(): Flow<List<InventoryView>>

    @Query(
        """
        SELECT COUNT(*)
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.qty IS NOT NULL
        AND v.qty > 0
        AND v.qty <= p.min_qty
        """
    )
    fun observeLowStockCount(): Flow<Long>

    @Query(
        """
        SELECT v.*
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.qty = 0
        ORDER BY v.name COLLATE NOCASE ASC
        """
    )
    fun observeOutOfStockProducts(): Flow<List<InventoryView>>

    @Query(
        """
        SELECT COUNT(*)
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.qty = 0
        """
    )
    fun observeOutOfStockCount(): Flow<Long>

    @Query(
        """
        SELECT v.*
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.started_ms IS NULL
        ORDER BY v.name COLLATE NOCASE ASC
        """
    )
    fun observeUntrackedProducts(): Flow<List<InventoryView>>

    @Query(
        """
        SELECT COUNT(*)
        FROM inventory AS v
        INNER JOIN product AS p
            ON p.id = v.id
        WHERE p.archived = 0
        AND v.started_ms IS NULL
        """
    )
    fun observeUntrackedProductCount(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(stock_value), 0)
        FROM inventory
        WHERE stock_value IS NOT NULL
        """
    )
    fun observeTrackedInventoryValue(): Flow<Long>

    @Query(
        """
        SELECT *
        FROM inventory
        WHERE qty < 0
        ORDER BY qty ASC
        """
    )
    fun observeNegativeStockProducts(): Flow<List<InventoryView>>

    @Query(
        """
        SELECT
            m.id AS id,
            d.id AS docId,
            d.at_ms AS atMs,
            d.day AS day,
            d.kind AS kind,
            d.note AS note,
            m.delta_qty AS deltaQty,
            m.delta_value AS deltaValue
        FROM stock_move AS m
        INNER JOIN item AS i
            ON i.id = m.item_id
        INNER JOIN pack AS k
            ON k.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE k.product_id = :productId
        ORDER BY d.at_ms ASC, m.id ASC
        """
    )
    fun observeStockHistory(
        productId: Long
    ): Flow<List<StockHistoryRow>>

    @Query(
        """
        SELECT
            p.id AS id,
            p.code AS code,
            p.name AS name,
            p.variant AS variant,
            p.category_id AS categoryId,
            c.name AS categoryName,
            u.name AS unitName,
            p.min_qty AS minQty,
            v.qty AS qty,
            v.stock_value AS stockValue,
            k.price AS price
        FROM product AS p
        INNER JOIN unit AS u
            ON u.id = p.base_unit_id
        LEFT JOIN category AS c
            ON c.id = p.category_id
        LEFT JOIN inventory AS v
            ON v.id = p.id
        LEFT JOIN pack AS k
            ON k.product_id = p.id
            AND k.unit_id = p.base_unit_id
            AND k.factor = 1
        WHERE p.archived = 0
        ORDER BY p.name COLLATE NOCASE ASC, p.id ASC
        """
    )
    fun observeInventoryCatalog(): Flow<List<InventoryCatalogRow>>
}

data class StockHistoryRow(
    val id: Long,
    val docId: Long,
    val atMs: Long,
    val day: String,
    val kind: String,
    val note: String?,
    val deltaQty: Long,
    val deltaValue: Long
)

data class InventoryCatalogRow(
    val id: Long,
    val code: String,
    val name: String,
    val variant: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val unitName: String,
    val minQty: Long,
    val qty: Long?,
    val stockValue: Long?,
    val price: Long?
) {
    val displayName: String
        get() = listOfNotNull(
            name,
            variant?.takeIf { it.isNotBlank() }
        ).joinToString(" ")
}