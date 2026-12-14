package com.example.currencyflow.ui.converter

import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Rates

data class ConverterUiState(
    val amount: String = "100",
    val from: String = "USD",
    val to: String = "RUB",
    val rates: Rates? = null,
    val result: String = "—",
    val pair: String = "",
    val loading: Boolean = false,
    val inputError: Boolean = false,
    val error: String? = null,
    val conversionFailed: Boolean = false
) {
    fun currency(code: String): Currency? = rates?.currencies?.find { it.code == code }
}
