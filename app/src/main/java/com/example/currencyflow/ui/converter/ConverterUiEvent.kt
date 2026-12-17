package com.example.currencyflow.ui.converter

sealed interface ConverterUiEvent {
    data class Input(val value: String) : ConverterUiEvent
    data class Select(val code: String, val source: Boolean) : ConverterUiEvent
    data object Swap : ConverterUiEvent
    data object Refresh : ConverterUiEvent
}
