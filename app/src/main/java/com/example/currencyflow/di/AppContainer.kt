package com.example.currencyflow.di

import com.example.currencyflow.data.repository.FakeCurrencyRepository
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.converter.DemoConverter
import com.example.currencyflow.domain.repository.CurrencyRepository

object AppContainer {
    val repository: CurrencyRepository = FakeCurrencyRepository()
    val converter: CurrencyConverter = DemoConverter()
}
