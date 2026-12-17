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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import com.example.currencyflow.domain.model.Source

@Composable
fun LoadingIndicator() {
    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
}

@Composable
fun ErrorState(message: String, retry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, textAlign = TextAlign.Center)
        TextButton(onClick = retry) { Text("Повторить") }
    }
}

@Composable
fun EmptyState(title: String, detail: String, openRates: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (openRates != null) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Icon(Icons.Default.Star, null, Modifier.padding(16.dp).size(36.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(detail, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (openRates != null) Button(openRates) { Text("Посмотреть курсы") }
    }
}

@Composable
fun OfflineBanner(source: Source?) {
    val text: String
    text = when (source) {
        Source.CACHE -> "Сохранённые курсы"
        Source.DEMO -> "Демонстрационные курсы"
        Source.NETWORK -> "Курсы из сети"
        null -> return
    }
    Text(text, Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium)
}

@Composable
fun MessageSnackbar(message: String?, dismiss: () -> Unit = {}) {
    val host: SnackbarHostState
    host = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message != null) {
            host.showSnackbar(message, duration = SnackbarDuration.Short)
            dismiss()
        }
    }
    SnackbarHost(host)
}
