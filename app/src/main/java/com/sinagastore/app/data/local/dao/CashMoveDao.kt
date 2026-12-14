package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.CashMoveEntity
import com.sinagastore.app.data.local.view.OutstandingView
import kotlinx.coroutines.flow.Flow

@Dao
interface CashMoveDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCashMove(
        cashMove: CashMoveEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCashMoves(
        cashMoves: List<CashMoveEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE id = :cashMoveId
        LIMIT 1
        """
    )
    suspend fun getCashMoveById(
        cashMoveId: Long
    ): CashMoveEntity?

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE request_key = :requestKey
        LIMIT 1
        """
    )
    suspend fun getCashMoveByRequestKey(
        requestKey: String
    ): CashMoveEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM cash_move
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
        FROM cash_move
        WHERE doc_id = :documentId
        ORDER BY at_ms ASC, id ASC
        """
    )
    suspend fun getCashMovesByDocument(
        documentId: Long
    ): List<CashMoveEntity>

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE doc_id = :documentId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashMovesByDocument(
        documentId: Long
    ): Flow<List<CashMoveEntity>>

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE account_id = :accountId
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashMovesByAccount(
        accountId: Long
    ): Flow<List<CashMoveEntity>>

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE day = :day
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashMovesByDay(
        day: String
    ): Flow<List<CashMoveEntity>>

    @Query(
        """
        SELECT *
        FROM cash_move
        WHERE day BETWEEN :startDay AND :endDay
        AND (
            :accountId IS NULL
            OR account_id = :accountId
        )
        ORDER BY at_ms DESC, id DESC
        """
    )
    fun observeCashMovesByPeriod(
        startDay: String,
        endDay: String,
        accountId: Long? = null
    ): Flow<List<CashMoveEntity>>

    @Query(
        """
        SELECT *
        FROM cash_move
        ORDER BY at_ms DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeRecentCashMoves(
        limit: Int = 10
    ): Flow<List<CashMoveEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(delta), 0)
        FROM cash_move
        WHERE doc_id = :documentId
        """
    )
    suspend fun getNetPaymentByDocument(
        documentId: Long
    ): Long

    @Query(
        """
        SELECT COALESCE(SUM(delta), 0)
        FROM cash_move
        WHERE day BETWEEN :startDay AND :endDay
        AND delta > 0
        AND (
            :accountId IS NULL
            OR account_id = :accountId
        )
        """
    )
    fun observeTotalIncome(
        startDay: String,
        endDay: String,
        accountId: Long? = null
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(-delta), 0)
        FROM cash_move
        WHERE day BETWEEN :startDay AND :endDay
        AND delta < 0
        AND (
            :accountId IS NULL
            OR account_id = :accountId
        )
        """
    )
    fun observeTotalExpense(
        startDay: String,
        endDay: String,
        accountId: Long? = null
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(delta), 0)
        FROM cash_move
        WHERE day BETWEEN :startDay AND :endDay
        AND (
            :accountId IS NULL
            OR account_id = :accountId
        )
        """
    )
    fun observeNetCashFlow(
        startDay: String,
        endDay: String,
        accountId: Long? = null
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(delta), 0)
        FROM cash_move
        WHERE account_id = :accountId
        AND at_ms > :startMs
        AND at_ms <= :endMs
        """
    )
    suspend fun getAccountMovementBetween(
        accountId: Long,
        startMs: Long,
        endMs: Long
    ): Long

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE id = :documentId
        LIMIT 1
        """
    )
    suspend fun getOutstandingByDocument(
        documentId: Long
    ): OutstandingView?

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE id = :documentId
        LIMIT 1
        """
    )
    fun observeOutstandingByDocument(
        documentId: Long
    ): Flow<OutstandingView?>

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE kind IN ('SALE', 'RECAP')
        AND remaining > 0
        ORDER BY id DESC
        """
    )
    fun observeReceivables(): Flow<List<OutstandingView>>

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE kind = 'BUY'
        AND remaining > 0
        ORDER BY id DESC
        """
    )
    fun observePayables(): Flow<List<OutstandingView>>

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE party_id = :partyId
        AND remaining != 0
        ORDER BY id DESC
        """
    )
    fun observeOutstandingByParty(
        partyId: Long
    ): Flow<List<OutstandingView>>

    @Query(
        """
        SELECT COALESCE(SUM(remaining), 0)
        FROM outstanding
        WHERE kind IN ('SALE', 'RECAP')
        AND remaining > 0
        """
    )
    fun observeTotalReceivables(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(remaining), 0)
        FROM outstanding
        WHERE kind = 'BUY'
        AND remaining > 0
        """
    )
    fun observeTotalPayables(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(remaining), 0)
        FROM outstanding
        WHERE party_id = :partyId
        AND kind IN ('SALE', 'RECAP')
        AND remaining > 0
        """
    )
    fun observeCustomerReceivableTotal(
        partyId: Long
    ): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(remaining), 0)
        FROM outstanding
        WHERE party_id = :partyId
        AND kind = 'BUY'
        AND remaining > 0
        """
    )
    fun observeSupplierPayableTotal(
        partyId: Long
    ): Flow<Long>

    @Query(
        """
        SELECT *
        FROM outstanding
        WHERE remaining < 0
        ORDER BY id DESC
        """
    )
    fun observeOverpayments(): Flow<List<OutstandingView>>
}