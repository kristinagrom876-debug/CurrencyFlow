package com.example.currencyflow

import com.example.currencyflow.data.mapper.toRates
import com.example.currencyflow.data.remote.CurrencyDto
import com.example.currencyflow.data.remote.CurrencyResponseDto
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.CurrencyError
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.model.Rates
import com.google.gson.Gson
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RatesTest {
    private val rub = Currency("RUB", "Рубль", BigDecimal.ONE)
    private val usd = Currency("USD", "Доллар", BigDecimal("90"))
    private val eur = Currency("EUR", "Евро", BigDecimal("100"))
    private val converter = RateConverter()
    private val json = """{"Date":"2026-01-15T00:00:00+03:00","Valute":{"JPY":{"CharCode":"JPY","Name":"Иена","Nominal":100,"Value":60}}}"""
    private val dto = Gson().fromJson(json, CurrencyResponseDto::class.java)

    private fun checkRate(amount: String, from: Currency, to: Currency, expected: String) {
        val result: Outcome.Success<BigDecimal>
        result = converter.convert(amount.toBigDecimal(), from, to) as Outcome.Success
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

    @Test fun dailyRatesAcrossNominals() {
        val values: Map<String, Pair<Int, String>>
        values = mapOf(
            "USD" to (1 to "83.7233"), "EUR" to (1 to "89.8602"),
            "CNY" to (1 to "12.4212"), "KZT" to (100 to "17.908"),
            "JPY" to (100 to "51.7609"), "KRW" to (1000 to "62.6812"),
            "TRY" to (10 to "16.3492")
        )
        val items: Map<String, CurrencyDto>
        items = values.mapValues { (code, data) ->
            CurrencyDto(code, code, data.first, data.second.toBigDecimal())
        }
        val rates: Map<String, Currency>
        rates = requireNotNull(dto.copy(currencies = items).toRates()).currencies.associateBy { it.code }
        fun check(from: String, to: String, expected: String) {
            val result: Outcome<BigDecimal>
            result = converter.convert(100.toBigDecimal(), rates.getValue(from), rates.getValue(to))
            val amount: BigDecimal
            amount = (result as Outcome.Success).value
            assertEquals(expected, amount.setScale(4, java.math.RoundingMode.HALF_UP).toPlainString())
        }
        check("USD", "RUB", "8372.3300")
        check("RUB", "USD", "1.1944")
        check("EUR", "RUB", "8986.0200")
        check("USD", "EUR", "93.1706")
        check("CNY", "RUB", "1242.1200")
        check("RUB", "KZT", "558.4096")
        check("JPY", "RUB", "51.7609")
        check("KRW", "RUB", "6.2681")
        check("TRY", "RUB", "163.4920")
    }

    @Test fun nominalAndDate() {
        val rates: Rates
        rates = requireNotNull(dto.toRates())
        assertEquals(LocalDate.of(2026, 1, 15), rates.date)
        assertEquals(1, rates.currencies.count { it.code == "RUB" })
        checkRate("1", rates.currencies.single { it.code == "JPY" }, rub, "0.6")
        val withRub: CurrencyResponseDto
        withRub = dto.copy(currencies = dto.currencies.orEmpty() + ("RUB" to null))
        assertEquals(rates, withRub.toRates())
    }

    @Test fun invalidResponse() {
        assertNull(dto.copy(currencies = emptyMap()).toRates())
        assertNull(dto.copy(date = null).toRates())
        val yen: CurrencyDto
        yen = requireNotNull(dto.currencies?.get("JPY"))
        for (nominal in listOf(0, -1)) {
            assertNull(dto.copy(currencies = mapOf("JPY" to yen.copy(nominal = nominal))).toRates())
        }
    }
}
