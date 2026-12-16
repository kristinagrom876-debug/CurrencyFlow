package com.example.currencyflow

import android.app.Application
import com.example.currencyflow.di.AppContainer

class CurrencyFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.initialize(this)
    }
}
