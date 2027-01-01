package me.alideniz.kivrim

import android.app.Application
import androidx.work.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

// Robolectric does not run AndroidX Startup's manifest provider here.
// Let the same WorkManager.getInstance(context) initialize on first access.
class UiTestApp : Application(), Configuration.Provider {
    override val workManagerConfiguration=Configuration.Builder().build()
}

@RunWith(RobolectricTestRunner::class)
@Config(application=UiTestApp::class,sdk=[34],qualifiers="w384dp-h824dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TemporaryTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()

    private fun screenshot(name:String) {
        val decor=compose.activity.window.decorView
        compose.runOnIdle {
            val bitmap=Bitmap.createBitmap(decor.width,decor.height,Bitmap.Config.ARGB_8888)
            decor.draw(Canvas(bitmap))
            val out=File("build/ui-checks/$name.png")
            out.parentFile!!.mkdirs()
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            bitmap.recycle()
        }
    }

    @Test fun homeToggleAndDiscard() {
        val open=compose.onNodeWithContentDescription("Geçici sohbet aç")
        open.assertIsDisplayed().assertIsOff()
        val screen=compose.onRoot().fetchSemanticsNode().boundsInRoot
        val button=open.fetchSemanticsNode().boundsInRoot
        assertTrue(button.center.x>screen.width*0.75f && button.center.y<screen.height*0.25f)
        screenshot("home")
        open.performClick()
        val close=compose.onNodeWithContentDescription("Geçici sohbeti kapat")
        close.assertIsDisplayed().assertIsOn()
        compose.onNodeWithText("Bu sohbet geçmişe kaydedilmez.").assertIsDisplayed()
        screenshot("temporary")
        close.performClick()
        open.assertIsOff().performClick()
        compose.onNode(hasSetTextAction()).performTextInput("taslak")
        close.performClick()
        compose.onNodeWithText("Vazgeç").performClick()
        close.assertIsOn()
        compose.onNodeWithText("taslak").assertIsDisplayed()
        close.performClick()
        compose.onNodeWithText("Sohbeti kapat").performClick()
        open.assertIsOff()
        compose.onNodeWithText("taslak").assertDoesNotExist()
    }
}
