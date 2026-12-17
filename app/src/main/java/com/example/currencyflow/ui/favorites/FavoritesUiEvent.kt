package com.example.currencyflow.ui.favorites

sealed interface FavoritesUiEvent {
    data class Remove(val code: String) : FavoritesUiEvent
    data object Refresh : FavoritesUiEvent
    data object Dismiss : FavoritesUiEvent
}
