package com.example.currencyflow

import android.content.res.Configuration
import androidx.compose.ui.test.*
import org.junit.Assert.assertEquals
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "w411dp-h891dp")
class ScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun conversionSurvivesRecreation() {
        compose.onNode(hasSetTextAction()).performTextReplacement("2,5")
        compose.onNodeWithText("226,25").assertExists()
        compose.onNodeWithText("USD").performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("Евро")
        compose.onNodeWithText("EUR").performClick()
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
        compose.onAllNodesWithText("Курсы").assertCountEquals(2)
        compose.onNodeWithText("Конвертер").performClick()
        compose.onNodeWithText("0,03").assertExists()
    }
}
