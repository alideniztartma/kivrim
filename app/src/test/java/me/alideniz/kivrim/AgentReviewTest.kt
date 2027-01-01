package me.alideniz.kivrim

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=UiTestApp::class,sdk=[34],qualifiers="w360dp-h800dp-xxhdpi")
class AgentReviewTest {
    @get:Rule val compose=createComposeRule()
    @Test fun explicitReviewAndCancel() {
        var completed=false
        var closed=false
        val plan=TaskPlan(Tool.ALARM,"Sabah",clock="07:30")
        compose.setContent { MaterialTheme {
            TaskSheet("Örnek istek",false,{error("No model call")},initialPlan=plan,
                completed={completed=true},close={closed=true})
        } }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Ajan önerisi").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performScrollTo().assertTextContains("Sabah").assertIsDisplayed()
        compose.onNodeWithText("07:30").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Saat uygulamasına gönder").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Modelle taslak hazırla").assertDoesNotExist()
        compose.runOnIdle {assertFalse(completed);assertFalse(closed)}
        compose.onNodeWithText("Vazgeç").performScrollTo().assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle {assertFalse(completed);assertTrue(closed)}
    }
}
