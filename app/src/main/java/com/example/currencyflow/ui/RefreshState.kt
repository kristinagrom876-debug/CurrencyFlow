package com.example.currencyflow.ui

import com.example.currencyflow.domain.model.CurrencyError
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.repository.CurrencyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RefreshState(val loading: Boolean = false, val error: String? = null)

class RatesRefresh(private val repository: CurrencyRepository) {
    private val current: MutableStateFlow<RefreshState>
    val state: StateFlow<RefreshState>

    init {
        current = MutableStateFlow(RefreshState())
        state = current.asStateFlow()
    }

    suspend fun refresh() {
        if (current.value.loading) return
        current.value = RefreshState(loading = true)
        val result: Outcome<Unit>
        result = repository.refresh()
        val message: String?
        message = when (result) {
            is Outcome.Success -> null
            is Outcome.Failure -> when (result.error) {
                CurrencyError.NETWORK -> "Нет связи. Проверьте подключение к интернету."
                CurrencyError.STORAGE -> "Не удалось сохранить курсы."
                else -> "Не удалось обновить курсы."
            }
        }
        current.value = RefreshState(error = message)
    }
}
