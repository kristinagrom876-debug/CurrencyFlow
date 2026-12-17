package com.example.currencyflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.currencyflow.di.AppContainer
import com.example.currencyflow.domain.model.Currency
import java.math.BigDecimal
import java.math.RoundingMode
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun waitForRates() {
        compose.waitUntil(30000) { AppContainer.repository.rates.value != null }
        compose.waitForIdle()
    }

    @Test fun selectFavoriteAndReturn() {
        compose.onNodeWithText("Избранное").performClick()
        compose.onNodeWithText("Посмотреть курсы").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("eUr")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.onNodeWithContentDescription("Добавить EUR в избранное").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithContentDescription("Удалить EUR из избранного").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Курсы валют").assertExists()
        compose.onNodeWithText("Избранное").performClick()
        compose.onNodeWithText("Евро").performClick()
        compose.onNodeWithText("EUR").assertExists()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithContentDescription("Удалить EUR из избранного").performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("Здесь пока пусто").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Здесь пока пусто").assertExists()
        compose.onNodeWithText("Курсы").performClick()
        compose.onNodeWithText("eUr").assertExists()
        compose.onNodeWithContentDescription("Очистить поиск").performClick()
        compose.onNodeWithText("eUr").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextReplacement("usd")
        compose.onNodeWithText("USD").assertExists()
    }

    @Test fun targetPicker() {
        compose.onNode(hasSetTextAction()).performTextReplacement("12.5")
        compose.onNodeWithText("RUB").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("eur")
        compose.onNodeWithText("EUR").performClick()
        val rates: Map<String, Currency>
        rates = requireNotNull(AppContainer.repository.rates.value).currencies.associateBy { it.code }
        val rubles: BigDecimal
        rubles = "12.5".toBigDecimal() * rates.getValue("USD").rubPerUnit
        val expected: BigDecimal
        expected = rubles.divide(rates.getValue("EUR").rubPerUnit, 2, RoundingMode.HALF_UP)
        compose.onNodeWithText(expected.toPlainString().replace(".", ",")).assertExists()
    }
}
