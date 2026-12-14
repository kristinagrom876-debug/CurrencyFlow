package com.example.currencyflow.domain.converter

import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Outcome
import java.math.BigDecimal

fun interface CurrencyConverter {
    fun convert(amount: BigDecimal, from: Currency, to: Currency): Outcome<BigDecimal>
}
