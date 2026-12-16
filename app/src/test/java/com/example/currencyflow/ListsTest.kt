package com.example.currencyflow

import com.example.currencyflow.data.repository.FakeCurrencyRepository
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.example.currencyflow.ui.RatesRefresh
import com.example.currencyflow.ui.favorites.*
import com.example.currencyflow.ui.rates.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListsTest {
    private val fake = FakeCurrencyRepository()
    private val data = MutableStateFlow(fake.rates.value)
    private var offline = false
    private val repository = object : CurrencyRepository by fake {
        override val rates = data
        override suspend fun refresh(): Outcome<Unit> {
            delay(100)
            return if (offline) Outcome.Failure(CurrencyError.NETWORK) else Outcome.Success(Unit)
        }
    }
    private val dispatcher = UnconfinedTestDispatcher()
    private val refresh = RatesRefresh(repository)
    private lateinit var rates: RatesViewModel
    private lateinit var favorites: FavoritesViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        rates = RatesViewModel(repository, refresh)
        favorites = FavoritesViewModel(repository, refresh)
    }

    @After fun reset() = Dispatchers.resetMain()

    @Test fun caseInsensitiveSearch() {
        for (text in listOf(" uSd ", "доЛЛар")) {
            rates.onEvent(RatesUiEvent.Search(text))
            assertEquals("USD", rates.state.value.items.single().code)
        }
        rates.onEvent(RatesUiEvent.Search("нет совпадений"))
        assertTrue(rates.state.value.items.isEmpty())
        rates.onEvent(RatesUiEvent.Search(""))
        assertEquals(10, rates.state.value.items.size)
    }

    @Test fun bothScreensReflectChanges() {
        rates.onEvent(RatesUiEvent.Toggle("GBP"))
        assertEquals("GBP", favorites.state.value.items.single().code)
        favorites.onEvent(FavoritesUiEvent.Remove("GBP"))
        assertTrue(rates.state.value.favorites.isEmpty())
        assertTrue(favorites.state.value.items.isEmpty())
        rates.onEvent(RatesUiEvent.Toggle("XXX"))
        assertNotNull(rates.state.value.message)
        rates.onEvent(RatesUiEvent.Dismiss)
        assertNull(rates.state.value.message)
    }

    @Test fun failedUpdatePreservesCacheAndRetryClearsError() {
        data.value = data.value?.copy(source = Source.CACHE)
        offline = true
        rates.onEvent(RatesUiEvent.Refresh)
        assertTrue(favorites.state.value.refresh.loading)
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(rates.state.value.refresh.error)
        assertEquals(Source.CACHE, rates.state.value.rates?.source)
        assertEquals(10, rates.state.value.items.size)
        offline = false
        favorites.onEvent(FavoritesUiEvent.Refresh)
        dispatcher.scheduler.advanceUntilIdle()
        assertNull(rates.state.value.refresh.error)
    }

    @Test fun noSnapshot() {
        data.value = null
        offline = true
        favorites.onEvent(FavoritesUiEvent.Refresh)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(rates.state.value.items.isEmpty())
        assertFalse(rates.state.value.refresh.loading)
        assertNotNull(favorites.state.value.refresh.error)
    }
}
