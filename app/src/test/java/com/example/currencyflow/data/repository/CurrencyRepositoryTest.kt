package com.example.currencyflow.data.repository

import com.example.currencyflow.data.local.CurrencyDao
import com.example.currencyflow.data.local.CurrencyEntity
import com.example.currencyflow.data.local.FavoriteDao
import com.example.currencyflow.data.local.FavoriteEntity
import com.example.currencyflow.data.mapper.toEntities
import com.example.currencyflow.data.remote.CurrencyApi
import com.example.currencyflow.data.remote.CurrencyDto
import com.example.currencyflow.data.remote.CurrencyResponseDto
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.CurrencyError
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.domain.model.Source
import java.io.IOException
import java.math.BigDecimal
import java.net.SocketTimeoutException
import java.time.LocalDate
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CurrencyRepositoryTest {
    private fun response(date: String = "2026-12-15T00:00:00+03:00") = CurrencyResponseDto(
        date = date,
        currencies = mapOf(
            "USD" to CurrencyDto("USD", "Доллар США", 1, BigDecimal("90.5")),
            "JPY" to CurrencyDto("JPY", "Японская иена", 100, BigDecimal("60"))
        )
    )

    private fun cachedRates(date: LocalDate = LocalDate.of(2026, 12, 14)) = Rates(
        currencies = listOf(
            Currency("RUB", "Российский рубль", BigDecimal.ONE),
            Currency("USD", "Доллар США", BigDecimal("90")),
            Currency("JPY", "Японская иена", BigDecimal("0.6"))
        ),
        date = date,
        source = Source.NETWORK
    )

    private fun repository(
        scheduler: TestCoroutineScheduler,
        api: CurrencyApi,
        currencyDao: MemoryCurrencyDao = MemoryCurrencyDao(),
        favoriteDao: MemoryFavoriteDao = MemoryFavoriteDao()
    ) = CurrencyRepositoryImpl(
        api = api,
        currencyDao = currencyDao,
        favoriteDao = favoriteDao,
        ioDispatcher = UnconfinedTestDispatcher(scheduler)
    )

    @Test
    fun cachedRatesAreAvailableBeforeRefresh() = runTest {
        val dao: MemoryCurrencyDao
        dao = MemoryCurrencyDao(cachedRates().toEntities())
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { Response.success(response()) }, dao)
        try {
            assertEquals(Source.CACHE, repository.rates.value?.source)
            assertEquals(LocalDate.of(2026, 12, 14), repository.rates.value?.date)
        } finally {
            repository.close()
        }
    }

    @Test
    fun successfulRefreshUpdatesCacheAndKeepsFavorites() = runTest {
        val dao: MemoryCurrencyDao
        dao = MemoryCurrencyDao(cachedRates().toEntities())
        val favorites: MemoryFavoriteDao
        favorites = MemoryFavoriteDao(listOf(FavoriteEntity("USD")))
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { Response.success(response()) }, dao, favorites)
        try {
            assertEquals(Outcome.Success(Unit), repository.refresh())
            assertEquals(LocalDate.of(2026, 12, 15), repository.rates.value?.date)
            assertEquals(setOf("USD"), repository.favorites.value)
            assertEquals(1, dao.values.value.count { it.code == "USD" })
            val usd: Currency
            usd = requireNotNull(repository.rates.value).currencies.single { it.code == "USD" }
            val jpy: Currency
            jpy = requireNotNull(repository.rates.value).currencies.single { it.code == "JPY" }
            val converted: Outcome.Success<BigDecimal>
            converted = RateConverter().convert(BigDecimal.TEN, usd, jpy) as Outcome.Success
            val expected: BigDecimal
            expected = BigDecimal("905").divide(BigDecimal("0.6"), java.math.MathContext.DECIMAL128)
            assertEquals(0, expected.compareTo(converted.value))
        } finally {
            repository.close()
        }
    }

    @Test
    fun networkErrorKeepsCachedRatesAndFavorites() = runTest {
        val original: List<CurrencyEntity>
        original = cachedRates().toEntities()
        val dao: MemoryCurrencyDao
        dao = MemoryCurrencyDao(original)
        val favorites: MemoryFavoriteDao
        favorites = MemoryFavoriteDao(listOf(FavoriteEntity("USD")))
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { throw SocketTimeoutException("offline") }, dao, favorites)
        try {
            assertEquals(Outcome.Failure(CurrencyError.NETWORK), repository.refresh())
            assertEquals(original, dao.values.value)
            assertEquals(LocalDate.of(2026, 12, 14), repository.rates.value?.date)
            assertEquals(setOf("USD"), repository.favorites.value)
        } finally {
            repository.close()
        }
    }

    @Test
    fun networkErrorWithoutCacheLeavesRatesEmpty() = runTest {
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { throw SocketTimeoutException("offline") })
        try {
            assertEquals(Outcome.Failure(CurrencyError.NETWORK), repository.refresh())
            assertNull(repository.rates.value)
        } finally {
            repository.close()
        }
    }

    @Test
    fun invalidResponseDoesNotReplaceCache() = runTest {
        val original: List<CurrencyEntity>
        original = cachedRates().toEntities()
        val dao: MemoryCurrencyDao
        dao = MemoryCurrencyDao(original)
        val invalid: CurrencyResponseDto
        invalid = response().copy(date = "not-a-date")
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { Response.success(invalid) }, dao)
        try {
            assertEquals(Outcome.Failure(CurrencyError.INVALID_DATA), repository.refresh())
            assertEquals(original, dao.values.value)
        } finally {
            repository.close()
        }
    }

    @Test
    fun storageErrorLeavesPreviousCacheAvailable() = runTest {
        val original: List<CurrencyEntity>
        original = cachedRates().toEntities()
        val dao: MemoryCurrencyDao
        dao = MemoryCurrencyDao(original).apply { failReplace = true }
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, CurrencyApi { Response.success(response()) }, dao)
        try {
            assertEquals(Outcome.Failure(CurrencyError.STORAGE), repository.refresh())
            assertEquals(original, dao.values.value)
            assertEquals(LocalDate.of(2026, 12, 14), repository.rates.value?.date)
        } finally {
            repository.close()
        }
    }

    @Test
    fun favoritesCanBeAddedRemovedAndAreNotDuplicated() = runTest {
        val favorites: MemoryFavoriteDao
        favorites = MemoryFavoriteDao()
        val repository: CurrencyRepositoryImpl
        repository = repository(
            testScheduler,
            CurrencyApi { Response.success(response()) },
            MemoryCurrencyDao(cachedRates().toEntities()),
            favorites
        )
        try {
            assertEquals(Outcome.Success(Unit), repository.setFavorite("USD", true))
            assertEquals(Outcome.Success(Unit), repository.setFavorite("USD", true))
            assertEquals(listOf("USD"), favorites.observeAll().first())
            assertEquals(setOf("USD"), repository.favorites.value)
            assertEquals(Outcome.Success(Unit), repository.setFavorite("USD", false))
            assertTrue(favorites.observeAll().first().isEmpty())
        } finally {
            repository.close()
        }
    }

    @Test
    fun unknownCurrencyCannotBeFavorited() = runTest {
        val favorites: MemoryFavoriteDao
        favorites = MemoryFavoriteDao()
        val repository: CurrencyRepositoryImpl
        repository = repository(
            testScheduler,
            CurrencyApi { Response.success(response()) },
            MemoryCurrencyDao(cachedRates().toEntities()),
            favorites
        )
        try {
            assertEquals(Outcome.Failure(CurrencyError.INVALID_DATA), repository.setFavorite("EUR", true))
            assertFalse(favorites.isFavorite("EUR"))
        } finally {
            repository.close()
        }
    }

    @Test
    fun simultaneousRefreshesUseOneNetworkRequest() = runTest {
        var calls: Int
        calls = 0
        val api: CurrencyApi
        api = CurrencyApi {
            ++calls
            delay(10)
            Response.success(response())
        }
        val repository: CurrencyRepositoryImpl
        repository = repository(testScheduler, api)
        try {
            val first: Deferred<Outcome<Unit>>
            first = async { repository.refresh() }
            val second: Deferred<Outcome<Unit>>
            second = async { repository.refresh() }
            advanceUntilIdle()
            assertEquals(Outcome.Success(Unit), first.await())
            assertEquals(Outcome.Success(Unit), second.await())
            assertEquals(1, calls)
        } finally {
            repository.close()
        }
    }

    private class MemoryCurrencyDao(initial: List<CurrencyEntity> = emptyList()) : CurrencyDao {
        val values = MutableStateFlow(initial)
        var failReplace = false

        override fun observeAll(): Flow<List<CurrencyEntity>> = values
        override suspend fun getByCode(code: String): CurrencyEntity? = values.value.firstOrNull { it.code == code }
        override suspend fun hasRates(): Boolean = values.value.isNotEmpty()
        override suspend fun getLastUpdateDate(): String? = values.value.maxOfOrNull { it.rateDate }
        override suspend fun insertAll(currencies: List<CurrencyEntity>) {
            values.value = (values.value + currencies).associateBy { it.code }.values.toList()
        }
        override suspend fun deleteAll() {
            values.value = emptyList()
        }
        override suspend fun replaceAll(currencies: List<CurrencyEntity>) {
            if (failReplace) error("write failed")
            values.value = currencies.distinctBy { it.code }
        }
    }

    private class MemoryFavoriteDao(initial: List<FavoriteEntity> = emptyList()) : FavoriteDao {
        private val values = MutableStateFlow(initial.map { it.code }.distinct())
        override fun observeAll(): Flow<List<String>> = values
        override suspend fun insert(favorite: FavoriteEntity) {
            values.value = (values.value + favorite.code).distinct()
        }
        override suspend fun delete(code: String) {
            values.value = values.value.filterNot { it == code }
        }
        override suspend fun isFavorite(code: String): Boolean = code in values.value
    }
}
