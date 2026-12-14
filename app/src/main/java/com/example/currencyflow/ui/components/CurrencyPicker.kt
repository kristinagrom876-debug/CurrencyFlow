package com.example.currencyflow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.currencyflow.domain.model.Currency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPicker(currencies: List<Currency>, selected: String, dismiss: () -> Unit, choose: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = currencies.filter {
        it.code.contains(query.trim(), true) || it.name.contains(query.trim(), true)
    }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(true)) {
        Column(Modifier.padding(horizontal = 20.dp).imePadding()) {
            Text("Выбор валюты", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth().padding(vertical = 12.dp),
                placeholder = { Text("Код или название") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) }
            )
            if (matches.isEmpty()) Text("Валюта не найдена", Modifier.padding(bottom = 24.dp))
            LazyColumn {
                items(matches, key = { it.code }) { item ->
                    ListItem(
                        headlineContent = { Text(item.name) },
                        leadingContent = { Text(item.code, fontWeight = FontWeight.Bold) },
                        trailingContent = {
                            if (item.code == selected) Icon(Icons.Default.Check, "Выбрано")
                        },
                        modifier = Modifier.clickable { choose(item.code) }
                    )
                }
            }
        }
    }
}
