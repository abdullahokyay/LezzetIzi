package com.example.lezzet_izi.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaceDao {

    @Query("""
        SELECT * FROM places 
        WHERE userId = :userId 
        AND (:category = 'Tümü' OR category = :category)
        AND (:status = 'ALL' OR status = :status)
        ORDER BY createdAt DESC
    """)
    fun getFilteredPlaces(userId: String, category: String, status: String): Flow<List<PlaceEntity>>


    @Query("SELECT * FROM places WHERE isSynced = 0")
    suspend fun getUnsyncedPlaces(): List<PlaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlace(place: PlaceEntity): Long

    @Delete
    suspend fun deletePlace(place: PlaceEntity)

    @Query("UPDATE places SET isSynced = 1, remoteId = :remoteId WHERE id = :localId")
    suspend fun markAsSynced(localId: Int, remoteId: String)

    @Query("SELECT remoteId FROM places WHERE userId = :userId AND remoteId IS NOT NULL")
    fun getSavedRemoteIds(userId: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM places WHERE userId = :userId AND remoteId = :remoteId)")
    suspend fun isRemotePlaceSaved(userId: String, remoteId: String): Boolean
    @Query("DELETE FROM places WHERE userId = :userId AND remoteId = :remoteId")
    suspend fun deleteByRemoteId(userId: String, remoteId: String)

    @Query("UPDATE places SET status = 'VISITED' WHERE id = :placeId")
    suspend fun markAsVisited(placeId: Int)

    @Update
    suspend fun updatePlace(place: PlaceEntity)
}