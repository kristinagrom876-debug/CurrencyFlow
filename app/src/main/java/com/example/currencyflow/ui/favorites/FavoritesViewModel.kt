package com.example.currencyflow.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.example.currencyflow.ui.RatesRefresh
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val repository: CurrencyRepository,
    private val refresh: RatesRefresh
) : ViewModel() {
    private val mutableState: MutableStateFlow<FavoritesUiState>
    val state: StateFlow<FavoritesUiState>

    init {
        mutableState = MutableStateFlow(FavoritesUiState())
        state = mutableState.asStateFlow()

        viewModelScope.launch {
            combine(repository.rates, repository.favorites, refresh.state) { rates, favorites, status ->
                mutableState.value.copy(rates = rates, favorites = favorites, refresh = status)
            }.collect { mutableState.value = it }
        }
    }

    fun onEvent(event: FavoritesUiEvent) {
        when (event) {
            FavoritesUiEvent.Refresh -> viewModelScope.launch { refresh.refresh() }
            FavoritesUiEvent.Dismiss -> mutableState.update { it.copy(message = null) }
            is FavoritesUiEvent.Remove -> viewModelScope.launch {
                val result: Outcome<Unit>
                result = repository.setFavorite(event.code, false)
                if (result is Outcome.Failure) {
                    mutableState.update { it.copy(message = "Не удалось изменить избранное") }
                }
            }
        }
    }
}
