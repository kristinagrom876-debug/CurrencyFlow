package com.example.currencyflow.ui.favorites

import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.ui.RefreshState

data class FavoritesUiState(
    val rates: Rates? = null,
    val favorites: Set<String> = emptySet(),
    val refresh: RefreshState = RefreshState(),
    val message: String? = null
) {
    val items: List<Currency>
        get() = rates?.currencies.orEmpty().filter {
            it.code in favorites
        }
}
