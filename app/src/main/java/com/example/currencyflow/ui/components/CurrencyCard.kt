package com.example.currencyflow.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currencyflow.domain.model.Currency

@Composable
fun CurrencyCard(label: String, code: String, currency: Currency?, select: () -> Unit, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                CurrencySelector(code, select)
            }
            Text(currency?.name ?: "Валюта недоступна", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun CurrencySelector(code: String, select: () -> Unit) {
    FilledTonalButton(onClick = select, contentPadding = PaddingValues(horizontal = 16.dp)) {
        Text(code, fontWeight = FontWeight.Bold)
        Icon(Icons.Default.ArrowDropDown, null)
    }
}

@Composable
fun AmountTextField(value: String, invalid: Boolean, change: (String) -> Unit) {
    val colors: ColorScheme
    colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value, onValueChange = change,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.headlineLarge.copy(
            color = colors.onSurface, fontWeight = FontWeight.Bold
        ),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Box {
                if (value.isEmpty()) Text("0", fontSize = 32.sp, color = colors.outline)
                field()
            }
        }
    )
    HorizontalDivider(Modifier.padding(top = 6.dp), color = if (invalid) colors.error else colors.primary)
    if (invalid) Text("До 12 цифр и до 4 знаков после запятой", color = colors.error)
}

@Composable
fun ResultAmount(value: String) {
    Text(
        value, Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        color = MaterialTheme.colorScheme.primary,
        fontSize = if (value.length > 14) 22.sp else 32.sp,
        fontWeight = FontWeight.Bold, maxLines = 1
    )
}

@Composable
fun SwapButton(swap: () -> Unit) {
    var angle by remember { mutableFloatStateOf(0f) }
    val rotation by animateFloatAsState(angle, label = "Обмен")
    FilledIconButton(
        onClick = {
            angle += 180f
            swap()
        },
        modifier = Modifier.size(52.dp).semantics { contentDescription = "Поменять валюты местами" }
    ) {
        Text("⇅", Modifier.rotate(rotation), fontSize = 26.sp)
    }
}
