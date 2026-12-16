package com.example.currencyflow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrencyDao {
    @Query("SELECT * FROM currencies ORDER BY code ASC")
    fun observeAll(): Flow<List<CurrencyEntity>>

    @Query("SELECT * FROM currencies WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): CurrencyEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM currencies)")
    suspend fun hasRates(): Boolean

    @Query("SELECT MAX(rateDate) FROM currencies")
    suspend fun getLastUpdateDate(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(currencies: List<CurrencyEntity>)

    @Query("DELETE FROM currencies")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(currencies: List<CurrencyEntity>) {
        deleteAll()
        insertAll(currencies)
    }
}
