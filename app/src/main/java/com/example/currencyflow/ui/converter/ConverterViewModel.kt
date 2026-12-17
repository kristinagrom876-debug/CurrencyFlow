package com.example.currencyflow.ui.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyflow.domain.converter.CurrencyConverter
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.example.currencyflow.ui.RatesRefresh
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ConverterViewModel(
    private val repository: CurrencyRepository,
    private val converter: CurrencyConverter,
    val updates: RatesRefresh = RatesRefresh(repository)
) : ViewModel() {
    private val mutableState: MutableStateFlow<ConverterUiState>
    val state: StateFlow<ConverterUiState>
    private val input: Regex
    private val symbols: DecimalFormatSymbols

    init {
        mutableState = MutableStateFlow(ConverterUiState())
        state = mutableState.asStateFlow()
        input = Regex("[0-9]{0,12}([.,][0-9]{0,4})?")
        symbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU"))

        viewModelScope.launch {
            repository.rates.collect { rates -> calculate(state.value.copy(rates = rates)) }
        }
        viewModelScope.launch {
            updates.state.collect {
                mutableState.value = state.value.copy(loading = it.loading, error = it.error)
            }
        }
        refresh()
    }

    fun onEvent(event: ConverterUiEvent) {
        val current: ConverterUiState
        current = state.value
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
        viewModelScope.launch { updates.refresh() }
    }

    private fun calculate(next: ConverterUiState) {
        val from: Currency?
        from = next.currency(next.from)
        val to: Currency?
        to = next.currency(next.to)
        val cleared: ConverterUiState
        cleared = next.copy(result = "—", pair = "", conversionFailed = false)
        if (from == null || to == null) {
            mutableState.value = cleared
            return
        }

        val amount: BigDecimal?
        amount = next.amount.replace(',', '.').toBigDecimalOrNull()
        val rate: Outcome<BigDecimal>
        rate = converter.convert(BigDecimal.ONE, from, to)
        val result: Outcome<BigDecimal>?
        result = amount?.let { converter.convert(it, from, to) }
        if (rate !is Outcome.Success || result is Outcome.Failure) {
            mutableState.value = cleared.copy(conversionFailed = true)
            return
        }
        val unit: String
        unit = format(rate.value, "#,##0.00######")
        mutableState.value = cleared.copy(
            pair = "1 ${from.code} = $unit ${to.code}",
            result = if (result is Outcome.Success) format(result.value, "#,##0.00") else "—"
        )
    }

    private fun format(value: BigDecimal, pattern: String) =
        DecimalFormat(pattern, symbols).apply { roundingMode = RoundingMode.HALF_UP }.format(value)
}
