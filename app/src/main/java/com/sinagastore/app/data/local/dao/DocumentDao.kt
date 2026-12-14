package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.DocumentEntity
import com.sinagastore.app.data.local.entity.DocumentKind
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDocument(
        document: DocumentEntity
    ): Long

    @Query(
        """
        SELECT *
        FROM document
        WHERE id = :documentId
        LIMIT 1
        """
    )
    suspend fun getDocumentById(
        documentId: Long
    ): DocumentEntity?

    @Query(
        """
        SELECT *
        FROM document
        WHERE id = :documentId
        LIMIT 1
        """
    )
    fun observeDocumentById(
        documentId: Long
    ): Flow<DocumentEntity?>

    @Query(
        """
        SELECT *
        FROM document
        WHERE request_key = :requestKey
        LIMIT 1
        """
    )
    suspend fun getDocumentByRequestKey(
        requestKey: String
    ): DocumentEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM document
            WHERE request_key = :requestKey
        )
        """
    )
    suspend fun isRequestKeyExists(
        requestKey: String
    ): Boolean

    @Query(
        """
        SELECT *
        FROM document
        WHERE day = :day
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeDocumentsByDay(
        day: String
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE day BETWEEN :startDay AND :endDay
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeDocumentsByPeriod(
        startDay: String,
        endDay: String
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE day BETWEEN :startDay AND :endDay
        AND (
            :kind IS NULL
            OR kind = :kind
        )
        AND (
            :partyId IS NULL
            OR party_id = :partyId
        )
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeFilteredDocuments(
        startDay: String,
        endDay: String,
        kind: DocumentKind? = null,
        partyId: Long? = null
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE party_id = :partyId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeDocumentsByParty(
        partyId: Long
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE kind = :kind
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeDocumentsByKind(
        kind: DocumentKind
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE kind NOT IN ('OPEN', 'ADJUST')
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentDocuments(
        limit: Int = 5
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT *
        FROM document
        WHERE day = :day
        AND kind = 'DAILY'
        LIMIT 1
        """
    )
    suspend fun getDailyRevenueDocument(
        day: String
    ): DocumentEntity?

    @Query(
        """
        SELECT *
        FROM document
        WHERE day = :day
        AND kind = 'DAILY'
        LIMIT 1
        """
    )
    fun observeDailyRevenueDocument(
        day: String
    ): Flow<DocumentEntity?>

    @Query(
        """
        UPDATE document
        SET
            amount = :amount,
            note = :note
        WHERE id = :documentId
        AND kind = 'DAILY'
        AND :amount >= 0
        """
    )
    suspend fun updateDailyRevenue(
        documentId: Long,
        amount: Long,
        note: String?
    ): Int

    @Query(
        """
        SELECT COALESCE(
            SUM(
                CASE
                    WHEN kind = 'SALE_RETURN' THEN -amount
                    ELSE amount
                END
            ),
            0
        )
        FROM document
        WHERE day = :day
        AND kind IN (
            'SALE',
            'RECAP',
            'SALE_RETURN'
        )
        """
    )
    suspend fun getDetailedRevenue(
        day: String
    ): Long

    @Query(
        """
        SELECT COUNT(*)
        FROM document
        WHERE day = :day
        AND kind IN ('SALE', 'RECAP')
        """
    )
    fun observeSalesDocumentCount(
        day: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day BETWEEN :startDay AND :endDay
        AND kind = 'EXPENSE'
        """
    )
    fun observeOperationalExpenses(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day BETWEEN :startDay AND :endDay
        AND kind = 'CAPITAL'
        """
    )
    fun observeCapitalTotal(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE day BETWEEN :startDay AND :endDay
        AND kind = 'DRAW'
        """
    )
    fun observePersonalWithdrawalTotal(
        startDay: String,
        endDay: String
    ): Flow<Long>

    @Query(
        """
        SELECT *
        FROM document
        WHERE origin_id = :originId
        AND kind IN (
            'SALE_RETURN',
            'BUY_RETURN'
        )
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeReturnsByOrigin(
        originId: Long
    ): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0)
        FROM document
        WHERE origin_id = :originId
        AND kind IN (
            'SALE_RETURN',
            'BUY_RETURN'
        )
        """
    )
    suspend fun getTotalReturnAmount(
        originId: Long
    ): Long

    @Query(
        """
        UPDATE document
        SET note = :note
        WHERE id = :documentId
        """
    )
    suspend fun updateDocumentNote(
        documentId: Long,
        note: String?
    ): Int
}