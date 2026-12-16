package com.example.currencyflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun selectFavoriteAndReturn() {
        compose.onNodeWithText("Избранное").performClick()
        compose.onNodeWithText("Посмотреть курсы").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("eUr")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.onNodeWithContentDescription("Добавить EUR в избранное").performClick()
        compose.onNodeWithText("Курсы валют").assertExists()
        compose.onNodeWithText("Избранное").performClick()
        compose.onNodeWithText("Евро").performClick()
        compose.onNodeWithText("EUR").assertExists()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithContentDescription("Удалить EUR из избранного").performClick()
        compose.onNodeWithText("Здесь пока пусто").assertExists()
        compose.onNodeWithText("Курсы").performClick()
        compose.onNodeWithText("eUr").assertExists()
        compose.onNodeWithContentDescription("Очистить поиск").performClick()
        compose.onNodeWithText("USD").assertExists()
    }

    @Test fun targetPicker() {
        compose.onNode(hasSetTextAction()).performTextReplacement("12.5")
        compose.onNodeWithText("RUB").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("eur")
        compose.onNodeWithText("EUR").performClick()
        compose.onNodeWithText("11,51").assertExists()
    }
}
