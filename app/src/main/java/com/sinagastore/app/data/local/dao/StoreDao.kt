package com.sinagastore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sinagastore.app.data.local.entity.StoreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {

    @Upsert
    suspend fun upsertStore(store: StoreEntity)

    @Query(
        """
        SELECT *
        FROM store
        WHERE id = 1
        LIMIT 1
        """
    )
    fun observeStore(): Flow<StoreEntity?>

    @Query(
        """
        SELECT *
        FROM store
        WHERE id = 1
        LIMIT 1
        """
    )
    suspend fun getStore(): StoreEntity?

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM store
            WHERE id = 1
        )
        """
    )
    suspend fun isStoreInitialized(): Boolean

    @Query(
        """
        UPDATE store
        SET name = :name
        WHERE id = 1
        """
    )
    suspend fun updateStoreName(name: String): Int

    @Query(
        """
        UPDATE store
        SET zone = :zone
        WHERE id = 1
        """
    )
    suspend fun updateStoreZone(zone: String): Int

    @Query(
        """
        SELECT name
        FROM store
        WHERE id = 1
        LIMIT 1
        """
    )
    fun observeStoreName(): Flow<String?>
}