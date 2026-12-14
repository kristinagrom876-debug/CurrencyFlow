package com.example.currencyflow.domain.model

import java.math.BigDecimal
import java.time.LocalDate

data class Currency(val code: String, val name: String, val rubPerUnit: BigDecimal)

enum class Source { DEMO, CACHE, NETWORK }

data class Rates(
    val currencies: List<Currency>,
    val date: LocalDate,
    val source: Source
)

enum class CurrencyError { NETWORK, STORAGE, INVALID_DATA, INVALID_AMOUNT }

sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: CurrencyError) : Outcome<Nothing>
}
