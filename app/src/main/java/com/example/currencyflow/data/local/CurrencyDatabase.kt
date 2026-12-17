package com.example.currencyflow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CurrencyEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CurrencyDatabase : RoomDatabase() {
    abstract fun currencyDao(): CurrencyDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        fun create(context: Context): CurrencyDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                CurrencyDatabase::class.java,
                "currencyflow.db"
            ).build()
        }
    }
}
