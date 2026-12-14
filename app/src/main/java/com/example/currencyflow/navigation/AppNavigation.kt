package com.example.currencyflow.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.*
import com.example.currencyflow.ui.converter.ConverterScreen
import com.example.currencyflow.ui.rates.RatesScreen
import com.example.currencyflow.ui.favorites.FavoritesScreen
import kotlinx.serialization.Serializable

@Serializable data object Converter
@Serializable data object Rates
@Serializable data object Favorites

@Composable
fun AppNavigation() {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    val routes = listOf(Converter, Rates, Favorites)
    val selected = routes.indexOfFirst { entry?.destination?.hasRoute(it::class) == true }
    Scaffold(bottomBar = {
        BottomNavigationBar(selected) { index ->
            controller.navigate(routes[index]) {
                popUpTo<Converter> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }) { padding ->
        NavHost(controller, startDestination = Converter, modifier = Modifier.padding(padding)) {
            composable<Converter> { ConverterScreen() }
            composable<Rates> { RatesScreen() }
            composable<Favorites> { FavoritesScreen() }
        }
    }
}

@Composable
fun BottomNavigationBar(selected: Int, select: (Int) -> Unit) {
    val labels = listOf("Конвертер", "Курсы", "Избранное")
    val icons = listOf(Icons.Default.Refresh, Icons.AutoMirrored.Filled.List, Icons.Default.Star)
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        labels.forEachIndexed { index, label ->
            NavigationBarItem(
                selected = selected == index, onClick = { select(index) },
                icon = { Icon(icons[index], null) },
                label = { Text(label) }
            )
        }
    }
}
