package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItem(
        item: ItemEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(
        items: List<ItemEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM item
        WHERE id = :itemId
        LIMIT 1
        """
    )
    suspend fun getItemById(
        itemId: Long
    ): ItemEntity?

    @Query(
        """
        SELECT *
        FROM item
        WHERE id = :itemId
        LIMIT 1
        """
    )
    fun observeItemById(
        itemId: Long
    ): Flow<ItemEntity?>

    @Query(
        """
        SELECT *
        FROM item
        WHERE doc_id = :documentId
        ORDER BY id ASC
        """
    )
    suspend fun getItemsByDocument(
        documentId: Long
    ): List<ItemEntity>

    @Query(
        """
        SELECT *
        FROM item
        WHERE doc_id = :documentId
        ORDER BY id ASC
        """
    )
    fun observeItemsByDocument(
        documentId: Long
    ): Flow<List<ItemEntity>>

    @Query(
        """
        SELECT i.*
        FROM item AS i
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        ORDER BY d.at_ms DESC, i.id DESC
        """
    )
    fun observeItemsByProduct(
        productId: Long
    ): Flow<List<ItemEntity>>

    @Query(
        """
        SELECT i.*
        FROM item AS i
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        AND d.day BETWEEN :startDay AND :endDay
        ORDER BY d.at_ms DESC, i.id DESC
        """
    )
    fun observeProductHistoryByPeriod(
        productId: Long,
        startDay: String,
        endDay: String
    ): Flow<List<ItemEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM item
        WHERE doc_id = :documentId
        """
    )
    suspend fun countItemsByDocument(
        documentId: Long
    ): Long

    @Query(
        """
        SELECT COALESCE(
            SUM(qty * actual_price),
            0
        )
        FROM item
        WHERE doc_id = :documentId
        """
    )
    suspend fun getDocumentSubtotal(
        documentId: Long
    ): Long

    @Query(
        """
        SELECT
            CASE
                WHEN COUNT(*) = 0 THEN NULL
                WHEN COUNT(cost_total) < COUNT(*) THEN NULL
                ELSE SUM(cost_total)
            END
        FROM item
        WHERE doc_id = :documentId
        """
    )
    suspend fun getDocumentCostTotal(
        documentId: Long
    ): Long?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM item
            WHERE doc_id = :documentId
            AND cost_total IS NULL
        )
        """
    )
    suspend fun hasUnknownCost(
        documentId: Long
    ): Boolean

    @Query(
        """
        SELECT COALESCE(
            SUM(i.qty * i.factor),
            0
        )
        FROM item AS i
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE i.original_item_id = :originalItemId
        AND d.kind IN (
            'SALE_RETURN',
            'BUY_RETURN'
        )
        """
    )
    suspend fun getReturnedBaseQuantity(
        originalItemId: Long
    ): Long

    @Query(
        """
        SELECT *
        FROM item
        WHERE original_item_id = :originalItemId
        ORDER BY id ASC
        """
    )
    suspend fun getReturnItems(
        originalItemId: Long
    ): List<ItemEntity>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM item AS i
            INNER JOIN pack AS p
                ON p.id = i.pack_id
            INNER JOIN document AS d
                ON d.id = i.doc_id
            WHERE p.product_id = :productId
            AND d.kind = 'OPEN'
        )
        """
    )
    suspend fun hasOpeningStock(
        productId: Long
    ): Boolean

    @Query(
        """
        SELECT i.*
        FROM item AS i
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        AND d.kind = 'BUY'
        ORDER BY d.at_ms DESC, i.id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestPurchaseItem(
        productId: Long
    ): ItemEntity?

    @Query(
        """
        SELECT i.*
        FROM item AS i
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        AND d.kind IN ('SALE', 'RECAP')
        ORDER BY d.at_ms DESC, i.id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestSaleItem(
        productId: Long
    ): ItemEntity?

    @Query(
        """
        SELECT COALESCE(
            SUM(
                CASE
                    WHEN d.kind = 'SALE_RETURN'
                        THEN -(i.qty * i.factor)
                    ELSE i.qty * i.factor
                END
            ),
            0
        )
        FROM item AS i
        INNER JOIN pack AS p
            ON p.id = i.pack_id
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE p.product_id = :productId
        AND d.day BETWEEN :startDay AND :endDay
        AND d.kind IN (
            'SALE',
            'RECAP',
            'SALE_RETURN'
        )
        """
    )
    fun observeSoldBaseQuantity(
        productId: Long,
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT i.*
        FROM item AS i
        INNER JOIN document AS d
            ON d.id = i.doc_id
        WHERE i.approved_low = 1
        AND d.day BETWEEN :startDay AND :endDay
        AND d.kind IN ('SALE', 'RECAP')
        ORDER BY d.at_ms DESC, i.id DESC
        """
    )
    fun observeBelowCostSales(
        startDay: String,
        endDay: String
    ): Flow<List<ItemEntity>>
}