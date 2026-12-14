package com.example.currencyflow.domain.repository

import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.model.Rates
import kotlinx.coroutines.flow.StateFlow

interface CurrencyRepository {
    val rates: StateFlow<Rates?>
    val favorites: StateFlow<Set<String>>
    suspend fun refresh(): Outcome<Unit>
    suspend fun setFavorite(code: String, enabled: Boolean): Outcome<Unit>
}
