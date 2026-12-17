package com.example.currencyflow.navigation

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import androidx.navigation.toRoute
import com.example.currencyflow.di.AppContainer
import com.example.currencyflow.ui.converter.ConverterScreen
import com.example.currencyflow.ui.converter.ConverterUiEvent
import com.example.currencyflow.ui.converter.ConverterViewModel
import com.example.currencyflow.ui.favorites.FavoritesScreen
import com.example.currencyflow.ui.favorites.FavoritesViewModel
import com.example.currencyflow.ui.rates.RatesScreen
import com.example.currencyflow.ui.rates.RatesViewModel
import kotlinx.serialization.Serializable

@Serializable data class Converter(val code: String? = null)
@Serializable data object Rates
@Serializable data object Favorites

private enum class Tab(val title: String, val icon: ImageVector) {
    CONVERTER("Конвертер", Icons.Default.Refresh),
    RATES("Курсы", Icons.AutoMirrored.Filled.List),
    FAVORITES("Избранное", Icons.Default.Star)
}

private fun currentTab(destination: NavDestination?): Tab = when {
    destination?.hasRoute<Rates>() == true -> Tab.RATES
    destination?.hasRoute<Favorites>() == true -> Tab.FAVORITES
    else -> Tab.CONVERTER
}

@Composable
fun AppNavigation() {
    val controller: NavHostController
    controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val focus: FocusManager
    focus = LocalFocusManager.current
    val converter: ConverterViewModel
    converter = viewModel { ConverterViewModel(AppContainer.repository, AppContainer.converter) }
    val rates: RatesViewModel
    rates = viewModel { RatesViewModel(AppContainer.repository, converter.updates) }
    val favorites: FavoritesViewModel
    favorites = viewModel { FavoritesViewModel(AppContainer.repository, converter.updates) }
    val ratesList: LazyListState
    ratesList = rememberLazyListState()
    val favoritesList: LazyListState
    favoritesList = rememberLazyListState()
    var returnTab by rememberSaveable { mutableStateOf(Tab.CONVERTER) }
    val selected: Tab
    selected = currentTab(entry?.destination)

    fun openTab(tab: Tab) {
        if (tab == currentTab(controller.currentDestination)) return
        focus.clearFocus()
        returnTab = Tab.CONVERTER
        if (tab == Tab.CONVERTER) {
            controller.popBackStack<Converter>(inclusive = false)
            return
        }
        controller.navigate(if (tab == Tab.RATES) Rates else Favorites) {
            popUpTo<Converter>()
            launchSingleTop = true
        }
    }

    fun choose(code: String) {
        focus.clearFocus()
        returnTab = currentTab(controller.currentDestination)
        controller.navigate(Converter(code)) {
            popUpTo<Converter> { inclusive = true }
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = { BottomNavigationBar(selected, ::openTab) }
    ) { padding ->
        NavHost(controller, startDestination = Converter(), modifier = Modifier.padding(padding)) {
            composable<Converter> { destination ->
                ApplyCurrency(destination.toRoute<Converter>().code, converter)
                BackHandler(returnTab != Tab.CONVERTER) { openTab(returnTab) }
                ConverterScreen(converter)
            }
            composable<Rates> { RatesScreen(rates, ratesList, ::choose) }
            composable<Favorites> {
                FavoritesScreen(favorites, favoritesList, ::choose) { openTab(Tab.RATES) }
            }
        }
    }
}

@Composable
private fun ApplyCurrency(code: String?, model: ConverterViewModel) {
    var applied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(code) {
        if (code != null && !applied) {
            model.onEvent(ConverterUiEvent.Select(code, source = true))
            applied = true
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomNavigationBar(selected: Tab, select: (Tab) -> Unit) {
    val landscape: Boolean
    landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val hideForKeyboard: Boolean
    hideForKeyboard = landscape && WindowInsets.isImeVisible && selected != Tab.FAVORITES
    if (hideForKeyboard) return

    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selected == tab,
                onClick = { select(tab) },
                icon = { Icon(tab.icon, null) },
                label = { Text(tab.title) }
            )
        }
    }
}
