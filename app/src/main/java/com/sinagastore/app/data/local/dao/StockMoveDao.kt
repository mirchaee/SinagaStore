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
}