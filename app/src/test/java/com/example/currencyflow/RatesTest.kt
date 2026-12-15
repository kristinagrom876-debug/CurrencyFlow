package com.example.currencyflow

import com.example.currencyflow.data.mapper.toRates
import com.example.currencyflow.data.remote.*
import com.example.currencyflow.data.repository.CurrencyRepositoryImpl
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.model.*
import com.google.gson.Gson
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Response
import java.net.SocketTimeoutException
import java.time.LocalDate

class RatesTest {
    private val rub = Currency("RUB", "Рубль", 1.toBigDecimal())
    private val usd = Currency("USD", "Доллар", 90.toBigDecimal())
    private val eur = Currency("EUR", "Евро", 100.toBigDecimal())
    private val converter = RateConverter()
    private val json = """{"Date":"2026-01-15T00:00:00+03:00","Valute":{
        "JPY":{"CharCode":"JPY","Name":"Иена","Nominal":100,"Value":60}}}"""
    private val dto = Gson().fromJson(json, CurrencyResponseDto::class.java)

    private fun checkRate(amount: String, from: Currency, to: Currency, expected: String) {
        val result = converter.convert(amount.toBigDecimal(), from, to) as Outcome.Success
        assertEquals(0, expected.toBigDecimal().compareTo(result.value))
    }

    @Test fun dollarsToRubles() = checkRate("10", usd, rub, "900")
    @Test fun rublesToDollars() = checkRate("900", rub, usd, "10")
    @Test fun eurosToRubles() = checkRate("10", eur, rub, "1000")
    @Test fun dollarsToEuros() = checkRate("100", usd, eur, "90")
    @Test fun sameCurrency() = checkRate("7", usd, usd, "7")
    @Test fun zeroAmount() = checkRate("0", usd, rub, "0")
    @Test fun fraction() = checkRate("1.25", usd, rub, "112.5")

    @Test fun invalidInput() {
        assertEquals(Outcome.Failure(CurrencyError.INVALID_DATA),
            converter.convert(1.toBigDecimal(), usd, rub.copy(rubPerUnit = 0.toBigDecimal())))
        assertEquals(Outcome.Failure(CurrencyError.INVALID_AMOUNT),
            converter.convert((-1).toBigDecimal(), rub, usd))
    }

    @Test fun nominalAndDate() {
        val rates = requireNotNull(dto.toRates())
        assertEquals(LocalDate.of(2026, 1, 15), rates.date)
        assertEquals(1, rates.currencies.count { it.code == "RUB" })
        checkRate("1", rates.currencies.single { it.code == "JPY" }, rub, "0.6")
        val withRub = dto.copy(currencies = dto.currencies.orEmpty() + ("RUB" to null))
        assertEquals(rates, withRub.toRates())
    }

    @Test fun invalidResponse() {
        assertNull(dto.copy(currencies = emptyMap()).toRates())
        assertNull(dto.copy(date = null).toRates())
        val yen = requireNotNull(dto.currencies?.get("JPY"))
        for (n in listOf(0, -1)) {
            assertNull(dto.copy(currencies = mapOf("JPY" to yen.copy(nominal = n))).toRates())
        }
    }

    @Test fun timeoutKeepsRates() = runBlocking {
        var offline = false
        val repository = CurrencyRepositoryImpl {
            if (offline) throw SocketTimeoutException()
            Response.success(dto)
        }
        assertEquals(Outcome.Success(Unit), repository.refresh())
        repository.setFavorite("JPY", true)
        offline = true
        assertEquals(Outcome.Failure(CurrencyError.NETWORK), repository.refresh())
        assertEquals(dto.toRates(), repository.rates.value)
        assertEquals(setOf("JPY"), repository.favorites.value)
    }

    @Test fun emptyBody() = runBlocking {
        val repository = CurrencyRepositoryImpl { Response.success<CurrencyResponseDto>(null) }
        assertEquals(Outcome.Failure(CurrencyError.INVALID_DATA), repository.refresh())
    }

    @Test fun simultaneousRefresh() = runBlocking {
        var calls = 0
        val repository = CurrencyRepositoryImpl {
            calls++
            yield()
            Response.success(dto)
        }
        val first = async { repository.refresh() }
        val second = async { repository.refresh() }
        assertEquals(first.await(), second.await())
        assertEquals(1, calls)
    }
}
