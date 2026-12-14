package com.example.currencyflow.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConverterViewModel(
    private val repository: CurrencyRepository,
    private val converter: CurrencyConverter
) : ViewModel() {
    private val mutableState = MutableStateFlow(ConverterUiState())
    val state = mutableState.asStateFlow()
    private val input = Regex("[0-9]{0,12}([.,][0-9]{0,4})?")
    private val symbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU"))

    init {
        viewModelScope.launch {
            repository.rates.collect { rates -> calculate(state.value.copy(rates = rates)) }
        }
        refresh()
    }

    fun onEvent(event: ConverterUiEvent) {
        val current = state.value
        when (event) {
            is ConverterUiEvent.Input -> {
                if (input.matches(event.value)) {
                    calculate(current.copy(amount = event.value, inputError = false))
                } else mutableState.value = current.copy(inputError = true)
            }
            is ConverterUiEvent.Select -> {
                if (current.currency(event.code) == null) return
                calculate(if (event.source) current.copy(from = event.code) else current.copy(to = event.code))
            }
            ConverterUiEvent.Swap -> calculate(current.copy(from = current.to, to = current.from))
            ConverterUiEvent.Refresh -> refresh()
        }
    }

    private fun refresh() {
        if (state.value.loading) return
        mutableState.value = state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val message = when (val response = repository.refresh()) {
                is Outcome.Success -> null
                is Outcome.Failure -> when (response.error) {
                    CurrencyError.NETWORK -> "Нет связи. Повторите обновление."
                    CurrencyError.STORAGE -> "Не удалось сохранить курсы."
                    else -> "Не удалось обновить курсы."
                }
            }
            mutableState.value = state.value.copy(loading = false, error = message)
        }
    }

    private fun calculate(next: ConverterUiState) {
        val from = next.currency(next.from)
        val to = next.currency(next.to)
        val cleared = next.copy(result = "—", pair = "", conversionFailed = false)
        if (from == null || to == null) {
            mutableState.value = cleared
            return
        }

        val amount = next.amount.replace(',', '.').toBigDecimalOrNull()
        val rate = converter.convert(BigDecimal.ONE, from, to)
        val result = amount?.let { converter.convert(it, from, to) }
        if (rate !is Outcome.Success || result is Outcome.Failure) {
            mutableState.value = cleared.copy(conversionFailed = true)
            return
        }
        val unit = format(rate.value, "#,##0.00######")
        mutableState.value = cleared.copy(
            pair = "1 ${from.code} = $unit ${to.code}",
            result = if (result is Outcome.Success) format(result.value, "#,##0.00") else "—"
        )
    }

    private fun format(value: BigDecimal, pattern: String) =
        DecimalFormat(pattern, symbols).apply { roundingMode = RoundingMode.HALF_UP }.format(value)
}
