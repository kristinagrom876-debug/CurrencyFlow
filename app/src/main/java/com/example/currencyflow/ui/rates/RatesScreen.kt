package com.example.currencyflow.ui.rates

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.currencyflow.ui.components.*

@Composable
fun RatesScreen(
    model: RatesViewModel,
    list: LazyListState,
    select: (String) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        CurrencyList(
            title = "Курсы валют",
            rates = state.rates,
            items = state.items,
            favorites = state.favorites,
            status = state.refresh,
            list = list,
            refresh = { model.onEvent(RatesUiEvent.Refresh) },
            select = select,
            toggle = { model.onEvent(RatesUiEvent.Toggle(it)) },
            search = {
                Spacer(Modifier.height(12.dp))
                CurrencySearchBar(state.query) {
                    list.requestScrollToItem(0)
                    model.onEvent(RatesUiEvent.Search(it))
                }
            }
        ) {
            EmptyState("Ничего не найдено", "Попробуйте другой код или название валюты")
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            MessageSnackbar(state.message ?: state.refresh.error) {
                model.onEvent(RatesUiEvent.Dismiss)
            }
        }
    }
}
