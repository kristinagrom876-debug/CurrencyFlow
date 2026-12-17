package com.example.currencyflow.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.currencyflow.R
import com.example.currencyflow.domain.model.Currency
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
fun CurrencySearchBar(query: String, change: (String) -> Unit) {
    val focus: FocusManager
    focus = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = change,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        placeholder = { Text("Код или название") },
        leadingIcon = { Icon(Icons.Default.Search, "Поиск валюты") },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton({ change("") }) { Icon(Icons.Default.Close, "Очистить поиск") }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() })
    )
}

@Composable
fun FavoriteButton(code: String, favorite: Boolean, toggle: () -> Unit) {
    val colors: ColorScheme
    colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(if (favorite) colors.primary else colors.outline, label = "Избранное")
    IconToggleButton(checked = favorite, onCheckedChange = { toggle() }) {
        if (favorite) {
            Icon(Icons.Default.Star, "Удалить $code из избранного", tint = tint)
        } else {
            Icon(painterResource(R.drawable.ic_star_outline), "Добавить $code в избранное", tint = tint)
        }
    }
}

@Composable
fun CurrencyListItem(item: Currency, favorite: Boolean, select: () -> Unit, toggle: () -> Unit) {
    val price: String
    price = remember(item.rubPerUnit) {
        val symbols: DecimalFormatSymbols
        symbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU"))
        DecimalFormat("#,##0.00######", symbols).format(item.rubPerUnit) + " ₽"
    }
    Surface(onClick = select, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.code, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(12.dp))
                    Text(price, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Text(item.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FavoriteButton(item.code, favorite, toggle)
        }
    }
}
