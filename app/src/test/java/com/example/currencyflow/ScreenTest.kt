package com.example.currencyflow

import android.content.res.Configuration
import android.app.Application
import com.example.currencyflow.data.repository.FakeCurrencyRepository
import com.example.currencyflow.di.AppContainer
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import org.junit.Assert.assertEquals
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class ScreenTestApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer::class.java.getDeclaredField("repositoryInstance").apply {
            isAccessible = true
            set(null, FakeCurrencyRepository())
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(application = ScreenTestApplication::class, sdk = [30], qualifiers = "w411dp-h891dp")
class ScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun conversionSurvivesRecreation() {
        compose.onNode(hasSetTextAction()).performTextReplacement("2,5")
        compose.onNodeWithText("226,25").assertExists()
        compose.onNodeWithText("USD").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("Евро")
        compose.onNodeWithText("EUR").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Поменять валюты местами").performClick()
        compose.onNodeWithText("0,03").assertExists()
        RuntimeEnvironment.setQualifiers("+land")
        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity {
            assertEquals(Configuration.ORIENTATION_LANDSCAPE, it.resources.configuration.orientation)
        }
        compose.onNodeWithText("2,5").assertExists()
        compose.onNodeWithText("0,03").assertExists()
        compose.onNodeWithText("Курсы").performClick()
        compose.onNodeWithText("Курсы валют").assertExists()
        compose.onNodeWithText("Конвертер").performClick()
        compose.onNodeWithText("0,03").assertExists()
    }

    @Test fun searchSurvivesRotation() {
        compose.onNodeWithText("Курсы").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("фРаНк")
        compose.onNodeWithText("CHF").assertExists()
        RuntimeEnvironment.setQualifiers("+land")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("фРаНк").assertExists()
        compose.onNodeWithText("CHF").performClick()
        compose.onNodeWithText("1 CHF = 101,20 RUB").assertExists()
        compose.onNodeWithText("Курсы").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("xxx")
        compose.onNodeWithText("Ничего не найдено").assertExists()
    }

    @Test fun chooseTargetAndClear() {
        compose.onNode(hasSetTextAction()).performTextReplacement("12.5")
        compose.onNodeWithText("RUB").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("eur")
        compose.onNodeWithText("EUR").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Выбор валюты").assertDoesNotExist()
        compose.onNodeWithText("11,51").assertExists()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNodeWithText("—").assertExists()
    }

    @Test fun selectedCurrencyIsAppliedOnlyOnce() {
        compose.onNodeWithText("Курсы").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("eur")
        compose.onNodeWithText("Евро").performClick()
        compose.onNodeWithText("1 EUR = 98,30 RUB").assertExists()
        compose.onNodeWithContentDescription("Поменять валюты местами").performClick()

        RuntimeEnvironment.setQualifiers("+land")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("1 RUB = 0,01017294 EUR").assertExists()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("eur").assertExists()
        compose.onNodeWithText("Курсы валют").assertExists()
    }

    @Test fun repeatedTabDoesNotDuplicateScreens() {
        compose.onNodeWithText("Курсы").performClick()
        compose.onNodeWithText("Курсы").performClick()
        compose.onNodeWithText("Избранное").performClick()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Конвертер валют").assertExists()
    }
}
