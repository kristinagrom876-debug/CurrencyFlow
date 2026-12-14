package com.example.currencyflow.data.repository

import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeCurrencyRepository : CurrencyRepository {
    private val sample = Rates(
        listOf(
            Currency("RUB", "Российский рубль", "1".toBigDecimal()),
            Currency("USD", "Доллар США", "90.50".toBigDecimal()),
            Currency("EUR", "Евро", "98.30".toBigDecimal()),
            Currency("CNY", "Китайский юань", "12.45".toBigDecimal()),
            Currency("GBP", "Фунт стерлингов", "116.70".toBigDecimal()),
            Currency("JPY", "Японская иена", "0.61".toBigDecimal()),
            Currency("KZT", "Казахстанский тенге", "0.18".toBigDecimal()),
            Currency("TRY", "Турецкая лира", "2.65".toBigDecimal()),
            Currency("CHF", "Швейцарский франк", "101.20".toBigDecimal()),
            Currency("AED", "Дирхам ОАЭ", "24.64".toBigDecimal())
        ),
        LocalDate.of(2026, 12, 14),
        Source.DEMO
    )
    override val rates = MutableStateFlow<Rates?>(sample).asStateFlow()
    private val selected = MutableStateFlow(emptySet<String>())
    override val favorites = selected.asStateFlow()

    override suspend fun refresh(): Outcome<Unit> {
        delay(450)
        return Outcome.Success(Unit)
    }

    override suspend fun setFavorite(code: String, enabled: Boolean): Outcome<Unit> {
        if (sample.currencies.none { it.code == code }) return Outcome.Failure(CurrencyError.INVALID_DATA)
        selected.update { if (enabled) it + code else it - code }
        return Outcome.Success(Unit)
    }
}
