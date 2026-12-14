package com.example.currencyflow.ui.rates

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun RatesScreen() {
    Text("Курсы", Modifier.padding(20.dp), style = MaterialTheme.typography.headlineMedium)
}
