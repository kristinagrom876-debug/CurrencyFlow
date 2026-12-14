package com.example.currencyflow.ui.converter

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.currencyflow.di.AppContainer
import com.example.currencyflow.domain.model.Source
import com.example.currencyflow.ui.components.*
import java.time.format.DateTimeFormatter

@Composable
fun ConverterScreen() {
    val model = viewModel { ConverterViewModel(AppContainer.repository, AppContainer.converter) }
    val state by model.state.collectAsStateWithLifecycle()
    ConverterContent(state, model::onEvent)
}

@Composable
private fun ConverterContent(state: ConverterUiState, send: (ConverterUiEvent) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val colors = MaterialTheme.colorScheme
    val date = state.rates?.date?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CurrencyFlow", color = colors.primary, fontWeight = FontWeight.Bold)
                Text("Конвертер валют", fontSize = 25.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                Text(date?.let { "Курсы на $it" } ?: "Дата недоступна", color = colors.onSurfaceVariant)
            }
            IconButton({ send(ConverterUiEvent.Refresh) }, enabled = !state.loading) {
                if (state.loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, "Обновить курсы", tint = colors.primary)
            }
        }
        Spacer(Modifier.height(20.dp))
        CurrencyCard("Отдаю", state.from, state.currency(state.from), { picker = true }) {
            AmountTextField(state.amount, state.inputError) { send(ConverterUiEvent.Input(it)) }
        }
        SwapButton { send(ConverterUiEvent.Swap) }
        CurrencyCard("Получаю", state.to, state.currency(state.to), { picker = false }) {
            ResultAmount(state.result)
        }
        Spacer(Modifier.height(20.dp))
        if (state.pair.isNotEmpty()) Text(state.pair, fontWeight = FontWeight.SemiBold)
        val status = when (state.rates?.source) {
            Source.DEMO -> "Демонстрационные курсы"
            Source.CACHE -> "Сохранённые курсы"
            Source.NETWORK -> "Курсы из сети"
            null -> if (state.loading) "Загрузка…" else "Нет данных"
        }
        Text(status, Modifier.padding(vertical = 6.dp), color = colors.onSurfaceVariant)
        if (state.conversionFailed || (state.rates != null && state.pair.isEmpty())) {
            Text("Курс пары недоступен", color = colors.error)
        }
        state.error?.let { Text(it, color = colors.error) }
    }
    picker?.let { source ->
        CurrencyPicker(state.rates?.currencies.orEmpty(), if (source) state.from else state.to, { picker = null }) {
            send(ConverterUiEvent.Select(it, source))
            picker = null
        }
    }
}
