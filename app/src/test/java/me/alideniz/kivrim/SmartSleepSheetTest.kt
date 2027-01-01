package me.alideniz.kivrim

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=UiTestApp::class,sdk=[34],qualifiers="w360dp-h800dp-xxhdpi")
class SmartSleepSheetTest {
    @get:Rule val compose=createComposeRule()
    // WorkManager drops device-idle on mock SDK 0; verify exact constraints on Android 14.
    @Test fun actualAndroidRoutineConstraints() {
        val rule=routineConstraints()
        assertTrue(rule.requiresCharging())
        assertTrue(rule.requiresDeviceIdle())
        assertTrue(rule.requiresBatteryNotLow())
    }
    @Test fun explicitSmallModelAndPromptRequired() {
        compose.setContent { MaterialTheme {
            SmartSleepSheet(listOf(LocalModel("a","Küçük model",900_000_000L,"Cihaz"),
                LocalModel("b","Büyük model",3_000_000_000L,"Cihaz"))) {}
        } }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Akıllı Uyku").assertIsDisplayed()
        compose.onNodeWithText("Küçük model").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Büyük model").assertDoesNotExist()
        compose.onNodeWithText("Günlük rutini planla").performScrollTo().assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Fizik sorusu üret")
        compose.onNodeWithText("Günlük rutini planla").performScrollTo().assertIsEnabled()
        // Do not actually enqueue work in this UI test.
    }
}
