package com.example.currencyflow.ui.rates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.example.currencyflow.ui.RatesRefresh
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RatesViewModel(
    private val repository: CurrencyRepository,
    private val refresh: RatesRefresh
) : ViewModel() {
    private val mutableState: MutableStateFlow<RatesUiState>
    val state: StateFlow<RatesUiState>

    init {
        mutableState = MutableStateFlow(RatesUiState())
        state = mutableState.asStateFlow()

        viewModelScope.launch {
            combine(repository.rates, repository.favorites, refresh.state) { rates, favorites, status ->
                mutableState.value.copy(rates = rates, favorites = favorites, refresh = status)
            }.collect { mutableState.value = it }
        }
    }

    fun onEvent(event: RatesUiEvent) {
        when (event) {
            is RatesUiEvent.Search -> mutableState.update { it.copy(query = event.text) }
            RatesUiEvent.Refresh -> viewModelScope.launch { refresh.refresh() }
            RatesUiEvent.Dismiss -> mutableState.update { it.copy(message = null) }
            is RatesUiEvent.Toggle -> viewModelScope.launch {
                val result: Outcome<Unit>
                result = repository.setFavorite(event.code, event.code !in state.value.favorites)
                if (result is Outcome.Failure) {
                    mutableState.update { it.copy(message = "Не удалось изменить избранное") }
                }
            }
        }
    }
}
