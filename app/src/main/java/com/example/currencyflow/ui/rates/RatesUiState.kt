package com.example.currencyflow.ui.rates

import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.ui.RefreshState

data class RatesUiState(
    val rates: Rates? = null,
    val favorites: Set<String> = emptySet(),
    val refresh: RefreshState = RefreshState(),
    val message: String? = null,
    val query: String = ""
) {
    val items: List<Currency>
        get() = rates?.currencies.orEmpty().filter {
            it.code.contains(query.trim(), true) || it.name.contains(query.trim(), true)
        }
}
