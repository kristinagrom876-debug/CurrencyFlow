package com.example.currencyflow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import com.example.currencyflow.domain.model.Currency
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.ui.RefreshState
import java.time.format.DateTimeFormatter

@Composable
fun CurrencyList(
    title: String,
    rates: Rates?,
    items: List<Currency>,
    favorites: Set<String>,
    status: RefreshState,
    list: LazyListState,
    refresh: () -> Unit,
    select: (String) -> Unit,
    toggle: (String) -> Unit,
    search: @Composable () -> Unit = {},
    empty: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                rates?.let {
                    val date: String
                    date = it.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                    Text("Курсы на $date", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(refresh, enabled = !status.loading) {
                if (status.loading) LoadingIndicator()
                else Icon(Icons.Default.Refresh, "Обновить курсы", tint = MaterialTheme.colorScheme.primary)
            }
        }
        search()
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (rates != null) item { OfflineBanner(rates.source) }
            when {
                rates?.currencies.isNullOrEmpty() -> item {
                    if (!status.loading) ErrorState(status.error ?: "Нет доступных курсов", refresh)
                }
                items.isEmpty() -> item { empty() }
                else -> items(items, key = { it.code }) { item ->
                    CurrencyListItem(item, item.code in favorites, { select(item.code) }, { toggle(item.code) })
                }
            }
        }
    }
}
