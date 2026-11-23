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
}