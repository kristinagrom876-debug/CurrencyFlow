package com.example.currencyflow.ui.rates

sealed interface RatesUiEvent {
    data class Search(val text: String) : RatesUiEvent
    data class Toggle(val code: String) : RatesUiEvent
    data object Refresh : RatesUiEvent
    data object Dismiss : RatesUiEvent
}
