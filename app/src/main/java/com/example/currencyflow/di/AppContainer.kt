package com.example.currencyflow.di

import android.content.Context
import com.example.currencyflow.data.local.CurrencyDatabase
import com.example.currencyflow.data.remote.RetrofitClient
import com.example.currencyflow.data.repository.CurrencyRepositoryImpl
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.repository.CurrencyRepository

object AppContainer {
    lateinit var repository: CurrencyRepository
        private set

    val converter: CurrencyConverter

    init {
        converter = RateConverter()
    }

    fun initialize(context: Context) {
        val database: CurrencyDatabase
        database = CurrencyDatabase.create(context)
        initialize(
            CurrencyRepositoryImpl(
                api = RetrofitClient.api,
                currencyDao = database.currencyDao(),
                favoriteDao = database.favoriteDao()
            )
        )
    }

    fun initialize(source: CurrencyRepository) {
        repository = source
    }
}
