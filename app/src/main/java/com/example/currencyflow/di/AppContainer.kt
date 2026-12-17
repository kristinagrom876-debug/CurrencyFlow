package com.example.currencyflow.di

import android.content.Context
import com.example.currencyflow.data.local.CurrencyDatabase
import com.example.currencyflow.data.remote.RetrofitClient
import com.example.currencyflow.data.repository.CurrencyRepositoryImpl
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.converter.RateConverter
import com.example.currencyflow.domain.repository.CurrencyRepository

object AppContainer {
    @Volatile
    private var repositoryInstance: CurrencyRepository? = null

    val repository: CurrencyRepository
        get() = checkNotNull(repositoryInstance) {
            "AppContainer is not initialized"
        }

    val converter: CurrencyConverter = RateConverter()

    fun initialize(context: Context) {
        if (repositoryInstance != null) return
        synchronized(this) {
            if (repositoryInstance == null) {
                val database = CurrencyDatabase.getInstance(context.applicationContext)
                repositoryInstance = CurrencyRepositoryImpl(
                    api = RetrofitClient.api,
                    currencyDao = database.currencyDao(),
                    favoriteDao = database.favoriteDao(),
                    autoRefresh = false
                )
            }
        }
    }
}
