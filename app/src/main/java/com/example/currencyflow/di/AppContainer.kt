package com.example.currencyflow.di

import com.example.currencyflow.data.remote.RetrofitClient
import com.example.currencyflow.data.repository.CurrencyRepositoryImpl
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.repository.CurrencyRepository

object AppContainer {
    val repository: CurrencyRepository = CurrencyRepositoryImpl(RetrofitClient.api)
    val converter: CurrencyConverter = RateConverter()
}
