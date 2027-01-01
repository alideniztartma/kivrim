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
class ProfileSheetTest {
    @get:Rule val compose=createComposeRule()

    @Test fun editLevelAndSave() {
        var saved:ModelProfile?=null
        val state=Screen(name="Test",active="local",stage=Stage.READY)
        compose.setContent { MaterialTheme { ProfileSheet(state,{}) { saved=it } } }
        compose.onNode(hasSetTextAction()).performTextReplacement("Kısa cevap ver.")
        compose.onNode(hasSetTextAction()).assertTextContains("Kısa cevap ver.")
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Yüksek").performScrollTo().assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Yüksek").assertIsSelected()
        assertNull(saved)
        compose.onNodeWithText("Bu model için kaydet").performScrollTo().assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        compose.runOnIdle { assertEquals(ModelProfile("Kısa cevap ver.",Thinking.HIGH),saved) }
    }
}
