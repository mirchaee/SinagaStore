package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sinagastore.app.data.local.entity.AccountEntity
import com.sinagastore.app.data.local.view.BalanceView
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(
        account: AccountEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialAccounts(
        accounts: List<AccountEntity>
    ): List<Long>

    @Query(
        """
        SELECT *
        FROM account
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query(
        """
        SELECT *
        FROM account
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query(
        """
        SELECT *
        FROM account
        WHERE id = :accountId
        LIMIT 1
        """
    )
    suspend fun getAccountById(
        accountId: Long
    ): AccountEntity?

    @Query(
        """
        SELECT *
        FROM account
        WHERE id = :accountId
        LIMIT 1
        """
    )
    fun observeAccountById(
        accountId: Long
    ): Flow<AccountEntity?>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM account
            WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    suspend fun isAccountNameExists(
        name: String,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        UPDATE account
        SET name = :name
        WHERE id = :accountId
        AND LENGTH(TRIM(:name)) > 0
        """
    )
    suspend fun updateAccountName(
        accountId: Long,
        name: String
    ): Int

    @Query(
        """
        UPDATE account
        SET
            opening = :opening,
            opened_ms = :openedMs
        WHERE id = :accountId
        AND opening IS NULL
        AND opened_ms IS NULL
        """
    )
    suspend fun initializeOpeningBalance(
        accountId: Long,
        opening: Long,
        openedMs: Long
    ): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM account
            WHERE id = :accountId
            AND opening IS NOT NULL
            AND opened_ms IS NOT NULL
        )
        """
    )
    suspend fun isAccountInitialized(
        accountId: Long
    ): Boolean

    @Query(
        """
        SELECT *
        FROM account
        WHERE opening IS NULL
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeUninitializedAccounts(): Flow<List<AccountEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM account
        WHERE opening IS NULL
        """
    )
    fun observeUninitializedAccountCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM account
        """
    )
    fun observeAccountCount(): Flow<Long>

    @Query(
        """
        SELECT *
        FROM balances
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllBalances(): Flow<List<BalanceView>>

    @Query(
        """
        SELECT *
        FROM balances
        WHERE id = :accountId
        LIMIT 1
        """
    )
    suspend fun getBalanceByAccount(
        accountId: Long
    ): BalanceView?

    @Query(
        """
        SELECT *
        FROM balances
        WHERE id = :accountId
        LIMIT 1
        """
    )
    fun observeBalanceByAccount(
        accountId: Long
    ): Flow<BalanceView?>

    @Query(
        """
        SELECT
            CASE
                WHEN COUNT(*) = COUNT(balance)
                THEN SUM(balance)
                ELSE NULL
            END
        FROM balances
        """
    )
    fun observeTotalBalance(): Flow<Long?>

    @Query(
        """
        SELECT
            CASE
                WHEN COUNT(*) = COUNT(balance)
                THEN SUM(balance)
                ELSE NULL
            END
        FROM balances
        """
    )
    suspend fun getTotalBalance(): Long?

    @Query(
        """
        SELECT COALESCE(SUM(balance), 0)
        FROM balances
        WHERE balance IS NOT NULL
        """
    )
    fun observeKnownBalanceTotal(): Flow<Long>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM cash_move
            WHERE account_id = :accountId

            UNION ALL

            SELECT 1
            FROM inspection
            WHERE account_id = :accountId
        )
        """
    )
    suspend fun hasAccountHistory(
        accountId: Long
    ): Boolean

    @Query(
        """
        DELETE FROM account
        WHERE id = :accountId
        AND opening IS NULL
        AND NOT EXISTS(
            SELECT 1
            FROM cash_move
            WHERE account_id = :accountId
        )
        AND NOT EXISTS(
            SELECT 1
            FROM inspection
            WHERE account_id = :accountId
        )
        """
    )
    suspend fun deleteAccountIfUnused(
        accountId: Long
    ): Int
}