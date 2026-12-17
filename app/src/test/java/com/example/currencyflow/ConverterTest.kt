package com.example.currencyflow

import com.example.currencyflow.data.repository.FakeCurrencyRepository
import com.example.currencyflow.domain.converter.DemoConverter
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.example.currencyflow.ui.converter.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConverterTest {
    private val fake = FakeCurrencyRepository()
    private lateinit var model: ConverterViewModel
    private val state get() = model.state.value
    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        model = ConverterViewModel(fake, DemoConverter())
    }

    @After fun reset() = Dispatchers.resetMain()

    @Test fun initialPair() {
        assertEquals("USD", state.from)
        assertEquals("RUB", state.to)
        assertEquals(10, state.rates?.currencies?.size)
        assertEquals(Source.DEMO, state.rates?.source)
        assertEquals("9 050,00", state.result)
    }

    @Test fun decimalInput() {
        for (value in listOf("1,5", "1.5")) {
            model.onEvent(ConverterUiEvent.Input(value))
            assertEquals("135,75", state.result)
        }
    }

    @Test fun rejectInvalidInput() {
        for (value in listOf("-2", "1..2", "текст", "0.12345", "1234567890123")) {
            model.onEvent(ConverterUiEvent.Input(value))
            assertTrue(state.inputError)
            assertEquals("100", state.amount)
        }
        model.onEvent(ConverterUiEvent.Input(""))
        assertFalse(state.inputError)
        assertEquals("—", state.result)
    }

    @Test fun chooseAndSwap() {
        model.onEvent(ConverterUiEvent.Select("EUR", true))
        model.onEvent(ConverterUiEvent.Select("JPY", false))
        model.onEvent(ConverterUiEvent.Swap)
        assertEquals("JPY", state.from)
        assertEquals("EUR", state.to)
        assertEquals("0,62", state.result)
        assertEquals("100", state.amount)
    }

    @Test fun sameCurrency() {
        model.onEvent(ConverterUiEvent.Select("USD", false))
        assertEquals("100,00", state.result)
    }

    @Test fun refreshKeepsPair() {
        model.onEvent(ConverterUiEvent.Swap)
        dispatcher.scheduler.advanceUntilIdle()
        model.onEvent(ConverterUiEvent.Refresh)
        assertTrue(state.loading)
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(state.loading)
        assertEquals("RUB", state.from)
    }

    @Test fun offlineKeepsRates() {
        val offline: CurrencyRepository
        offline = object : CurrencyRepository by fake {
            override suspend fun refresh() = Outcome.Failure(CurrencyError.NETWORK)
        }
        model = ConverterViewModel(offline, DemoConverter())
        assertNotNull(state.error)
        assertNotNull(state.rates)
        assertFalse(state.loading)
    }
}
