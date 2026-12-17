package com.example.currencyflow

import androidx.activity.compose.setContent
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.currencyflow.data.repository.FakeCurrencyRepository
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.ui.RefreshState
import com.example.currencyflow.ui.components.CurrencyList
import com.example.currencyflow.ui.components.EmptyState
import com.example.currencyflow.ui.theme.CurrencyFlowTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "w320dp-h568dp-night")
class ListScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private var retried = false

    private fun show(rates: Rates?, refresh: RefreshState) {
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CurrencyFlowTheme {
                    CurrencyList(
                        "Курсы валют", rates, rates?.currencies.orEmpty(), emptySet(),
                        refresh, rememberLazyListState(), { retried = true }, {}, {}
                    ) { EmptyState("Ничего не найдено", "Измените запрос") }
                }
            }
        }
    }

    @Test fun noDataAllowsRetry() {
        show(null, RefreshState(error = "Нет связи"))
        compose.onNodeWithText("Нет связи").assertIsDisplayed()
        compose.onNodeWithText("Повторить").performClick()
        assertTrue(retried)
    }

    @Test fun cachedCurrencyFitsCompactScreen() {
        val currency: Currency
        currency = Currency("XYZ", "Очень длинное название демонстрационной валюты", "123456789.123456".toBigDecimal())
        val rates: Rates
        rates = requireNotNull(FakeCurrencyRepository().rates.value).copy(source = Source.CACHE, currencies = listOf(currency))
        show(rates, RefreshState(error = "Нет связи"))
        compose.onNodeWithText("Сохранённые курсы").assertIsDisplayed()
        compose.onNodeWithText(currency.name).assertIsDisplayed()
        compose.onNodeWithText("123 456 789,123456 ₽").assertIsDisplayed()
        compose.onNodeWithContentDescription("Добавить XYZ в избранное").assertIsDisplayed()
    }

    @Test fun initialProgress() {
        show(null, RefreshState(loading = true))
        compose.onNode(hasProgressBarRangeInfo(androidx.compose.ui.semantics.ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
    }
}
