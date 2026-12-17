package com.example.currencyflow.data.mapper

import com.example.currencyflow.data.local.CurrencyEntity
import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.domain.model.Source
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException

fun Rates.toEntities(): List<CurrencyEntity> = currencies.map { currency ->
    CurrencyEntity(
        code = currency.code,
        name = currency.name,
        nominal = 1,
        rubPerUnit = currency.rubPerUnit.toPlainString(),
        rateDate = date.toString()
    )
}

fun List<CurrencyEntity>.toRates(): Rates? {
    if (isEmpty()) return null
    if (map { it.code }.toSet().size != size) return null

    val dates: Set<String>
    dates = map { it.rateDate }.toSet()
    if (dates.size != 1) return null
    val date: LocalDate
    date = try {
        LocalDate.parse(dates.first())
    } catch (e: DateTimeParseException) {
        return null
    }

    val currencies: List<Currency>
    currencies = map { entity ->
        if (!CURRENCY_CODE.matches(entity.code) || entity.name.isBlank() || entity.nominal <= 0) return null
        val rate: BigDecimal
        rate = entity.rubPerUnit.toBigDecimalOrNull() ?: return null
        if (rate.signum() <= 0) return null
        Currency(entity.code, entity.name, rate)
    }
    if (currencies.none { it.code == "RUB" }) return null
    return Rates(currencies, date, Source.CACHE)
}

private val CURRENCY_CODE = Regex("[A-Z]{3}")
