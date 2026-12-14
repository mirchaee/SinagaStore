package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PartyRole
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertParty(
        party: PartyEntity
    ): Long

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun updateParty(
        party: PartyEntity
    ): Int

    @Query(
        """
        SELECT *
        FROM party
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAllParties(): Flow<List<PartyEntity>>

    @Query(
        """
        SELECT *
        FROM party
        WHERE role IN ('CUSTOMER', 'BOTH')
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeCustomers(): Flow<List<PartyEntity>>

    @Query(
        """
        SELECT *
        FROM party
        WHERE role IN ('SUPPLIER', 'BOTH')
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeSuppliers(): Flow<List<PartyEntity>>

    @Query(
        """
        SELECT *
        FROM party
        WHERE id = :partyId
        LIMIT 1
        """
    )
    suspend fun getPartyById(
        partyId: Long
    ): PartyEntity?

    @Query(
        """
        SELECT *
        FROM party
        WHERE id = :partyId
        LIMIT 1
        """
    )
    fun observePartyById(
        partyId: Long
    ): Flow<PartyEntity?>

    @Query(
        """
        SELECT *
        FROM party
        WHERE (
            :role IS NULL
            OR role = :role
            OR role = 'BOTH'
        )
        AND (
            INSTR(
                LOWER(name),
                LOWER(TRIM(:keyword))
            ) > 0
            OR INSTR(
                COALESCE(phone, ''),
                TRIM(:keyword)
            ) > 0
        )
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun searchParties(
        keyword: String = "",
        role: PartyRole? = null
    ): Flow<List<PartyEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM party
            WHERE phone = :phone
            AND (
                :excludeId IS NULL
                OR id != :excludeId
            )
        )
        """
    )
    suspend fun isPhoneExists(
        phone: String,
        excludeId: Long? = null
    ): Boolean

    @Query(
        """
        SELECT COUNT(*)
        FROM party
        WHERE role IN ('CUSTOMER', 'BOTH')
        """
    )
    fun observeCustomerCount(): Flow<Long>

    @Query(
        """
        SELECT COUNT(*)
        FROM party
        WHERE role IN ('SUPPLIER', 'BOTH')
        """
    )
    fun observeSupplierCount(): Flow<Long>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM document
            WHERE party_id = :partyId
        )
        """
    )
    suspend fun hasTransactionHistory(
        partyId: Long
    ): Boolean

    @Query(
        """
        DELETE FROM party
        WHERE id = :partyId
        AND NOT EXISTS(
            SELECT 1
            FROM document
            WHERE party_id = :partyId
        )
        """
    )
    suspend fun deletePartyIfUnused(
        partyId: Long
    ): Int
}