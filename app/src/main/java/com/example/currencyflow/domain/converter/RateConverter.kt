package com.example.currencyflow.domain.converter

import com.example.currencyflow.domain.model.*
import java.math.BigDecimal
import java.math.MathContext

class RateConverter : CurrencyConverter {
    override fun convert(amount: BigDecimal, from: Currency, to: Currency): Outcome<BigDecimal> {
        if (amount.signum() < 0) return Outcome.Failure(CurrencyError.INVALID_AMOUNT)
        if (from.rubPerUnit.signum() <= 0 || to.rubPerUnit.signum() <= 0) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        }
        if (from.code == to.code) return Outcome.Success(amount)
        val rubles: BigDecimal
        rubles = amount.multiply(from.rubPerUnit)
        return Outcome.Success(rubles.divide(to.rubPerUnit, MathContext.DECIMAL128))
    }
}
