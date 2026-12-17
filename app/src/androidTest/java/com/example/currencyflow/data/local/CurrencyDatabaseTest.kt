package com.example.currencyflow.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CurrencyDatabaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun ratesCanBeInsertedUpdatedAndObserved() = runBlocking {
        val database: CurrencyDatabase
        database = Room.inMemoryDatabaseBuilder(context, CurrencyDatabase::class.java).build()
        try {
            val dao: CurrencyDao
            dao = database.currencyDao()
            dao.replaceAll(listOf(currency("USD", "90", "2026-12-14")))
            assertEquals("90", dao.getByCode("USD")?.rubPerUnit)
            assertTrue(dao.hasRates())

            dao.replaceAll(
                listOf(
                    currency("USD", "91", "2026-12-15"),
                    currency("EUR", "100", "2026-12-15")
                )
            )

            val saved: List<CurrencyEntity>
            saved = dao.observeAll().first()
            assertEquals(2, saved.size)
            assertEquals("91", dao.getByCode("USD")?.rubPerUnit)
            assertEquals("2026-12-15", dao.getLastUpdateDate())
            assertEquals(listOf("EUR", "USD"), saved.map { it.code })
        } finally {
            database.close()
        }
    }

    @Test
    fun favoritesAreUniqueAndSurviveRateRefresh() = runBlocking {
        val database: CurrencyDatabase
        database = Room.inMemoryDatabaseBuilder(context, CurrencyDatabase::class.java).build()
        try {
            val currencyDao: CurrencyDao
            currencyDao = database.currencyDao()
            val favoriteDao: FavoriteDao
            favoriteDao = database.favoriteDao()
            currencyDao.replaceAll(listOf(currency("USD", "90", "2026-12-14")))

            favoriteDao.insert(FavoriteEntity("USD"))
            favoriteDao.insert(FavoriteEntity("USD"))
            currencyDao.replaceAll(listOf(currency("USD", "91", "2026-12-15")))

            assertEquals(listOf("USD"), favoriteDao.observeAll().first())
            assertTrue(favoriteDao.isFavorite("USD"))
            favoriteDao.delete("USD")
            assertFalse(favoriteDao.isFavorite("USD"))
        } finally {
            database.close()
        }
    }

    @Test
    fun ratesAndFavoritesRemainAfterDatabaseReopens() = runBlocking {
        val name: String
        name = "currencyflow-reopen-test.db"
        context.deleteDatabase(name)
        var reopenedDatabase: CurrencyDatabase?
        reopenedDatabase = null
        try {
            val firstDatabase: CurrencyDatabase
            firstDatabase = Room.databaseBuilder(context, CurrencyDatabase::class.java, name).build()
            firstDatabase.currencyDao().replaceAll(listOf(currency("USD", "90.5", "2026-12-15")))
            firstDatabase.favoriteDao().insert(FavoriteEntity("USD"))
            firstDatabase.close()

            val reopened: CurrencyDatabase
            reopened = Room.databaseBuilder(context, CurrencyDatabase::class.java, name).build()
            reopenedDatabase = reopened
            val savedRates: List<CurrencyEntity>
            savedRates = reopened.currencyDao().observeAll().first()
            assertEquals("90.5", savedRates.single().rubPerUnit)
            assertEquals(1, savedRates.single().nominal)
            assertNotNull(reopened.currencyDao().getByCode("USD"))
            assertEquals(listOf("USD"), reopened.favoriteDao().observeAll().first())
        } finally {
            reopenedDatabase?.close()
            context.deleteDatabase(name)
        }
    }

    private fun currency(code: String, rate: String, date: String) = CurrencyEntity(
        code = code,
        name = "Тестовая валюта $code",
        nominal = 1,
        rubPerUnit = rate,
        rateDate = date
    )
}
