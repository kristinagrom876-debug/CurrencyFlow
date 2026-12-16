package com.example.currencyflow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Query("SELECT code FROM favorites ORDER BY code ASC")
    fun observeAll(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE code = :code")
    suspend fun delete(code: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE code = :code)")
    suspend fun isFavorite(code: String): Boolean
}
