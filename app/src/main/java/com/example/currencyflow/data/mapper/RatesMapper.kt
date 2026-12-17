package com.example.currencyflow.data.mapper

import com.example.currencyflow.data.remote.CurrencyResponseDto
import com.example.currencyflow.domain.model.*
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

fun CurrencyResponseDto.toRates(): Rates? {
    val day: LocalDate
    day = try {
        OffsetDateTime.parse(date ?: return null).toLocalDate()
    } catch (e: DateTimeParseException) {
        return null
    }

    val result: MutableList<Currency>
    result = mutableListOf(Currency("RUB", "Российский рубль", BigDecimal.ONE))
    for ((key, item) in currencies ?: return null) {
        if (key == "RUB") continue
        val code: String
        code = item?.code ?: return null
        val name: String
        name = item.name?.trim() ?: return null
        val nominal: Int
        nominal = item.nominal ?: return null
        val value: BigDecimal
        value = item.value ?: return null
        if (code != key || !code.matches(Regex("[A-Z]{3}")) || name.isEmpty()) return null
        if (nominal <= 0 || value.signum() <= 0) return null

        val rate: BigDecimal
        rate = value.divide(nominal.toBigDecimal(), MathContext.DECIMAL128)
        result.add(Currency(code, name, rate))
    }
    if (result.size == 1) return null
    return Rates(result, day, Source.NETWORK)
}
