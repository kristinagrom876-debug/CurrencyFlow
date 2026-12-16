package com.example.currencyflow.ui.favorites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.currencyflow.ui.components.*

@Composable
fun FavoritesScreen(
    model: FavoritesViewModel,
    list: LazyListState,
    select: (String) -> Unit,
    openRates: () -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        CurrencyList(
            title = "Избранное",
            rates = state.rates,
            items = state.items,
            favorites = state.favorites,
            status = state.refresh,
            list = list,
            refresh = { model.onEvent(FavoritesUiEvent.Refresh) },
            select = select,
            toggle = { model.onEvent(FavoritesUiEvent.Remove(it)) }
        ) {
            EmptyState(
                "Здесь пока пусто",
                "Добавляйте валюты в избранное, чтобы быстро отслеживать их курсы",
                openRates
            )
        }
        Box(Modifier.align(Alignment.BottomCenter)) {
            MessageSnackbar(state.message ?: state.refresh.error) {
                model.onEvent(FavoritesUiEvent.Dismiss)
            }
        }
    }
}
