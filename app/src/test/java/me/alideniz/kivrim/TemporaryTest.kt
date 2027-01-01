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

    @Test fun manualTaskRequiresReview() {
        compose.onNodeWithContentDescription("Menüyü aç").performClick()
        compose.onNodeWithText("Görevler").performClick()
        compose.onNodeWithText("Takvimde aç").performScrollTo().performClick()
        compose.onNodeWithText("Kısa bir başlık yaz.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Modelle taslak hazırla").assertDoesNotExist()
    }

    @Test fun directClockWithoutModel() {
        compose.onNode(hasSetTextAction()).performTextInput("07:30 alarm kur")
        compose.onNodeWithContentDescription("Gönder").performClick()
        compose.onNodeWithText("Alarm kur").assertIsDisplayed()
        compose.onNodeWithText("07:30").assertIsDisplayed()
        compose.onNodeWithText("Onayla").assertIsEnabled()
        compose.onNodeWithText("Vazgeç").performClick()
        compose.onNodeWithText("07:30 alarm kur").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("alarm kur")
        compose.onNodeWithContentDescription("Gönder").performClick()
        compose.onNodeWithText("Saat seç").assertIsDisplayed()
        compose.onNodeWithText("Onayla").assertIsNotEnabled()
        compose.onNodeWithText("Vazgeç").performClick()
    }

    @Test fun systemIntents() {
        val task=TaskPlan(Tool.EVENT,"Deneme","2027-01-01","14:30","20")
        val zone=java.time.ZoneOffset.UTC
        val event=task.intentFor(zone)
        assertEquals(android.content.Intent.ACTION_INSERT,event.action)
        assertEquals(android.provider.CalendarContract.Events.CONTENT_URI,event.data)
        val timer=task.copy(tool=Tool.TIMER).intentFor(zone)
        assertEquals(1200,timer.getIntExtra(android.provider.AlarmClock.EXTRA_LENGTH,-1))
        val alarm=task.copy(tool=Tool.ALARM).intentFor(zone)
        assertEquals(14,alarm.getIntExtra(android.provider.AlarmClock.EXTRA_HOUR,-1))
        assertFalse(alarm.getBooleanExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,true))
        val direct=task.copy(tool=Tool.ALARM).intentFor(zone,skipClockUi=true)
        assertTrue(direct.getBooleanExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,false))
        assertEquals(14,direct.getIntExtra(android.provider.AlarmClock.EXTRA_HOUR,-1))
        assertTrue(runCatching { task.copy(tool=Tool.REMINDER).intentFor(zone) }.isFailure)
    }

    @Test fun homeToggleAndDiscard() {
        val open=compose.onNodeWithContentDescription("Geçici sohbet aç")
        open.assertIsDisplayed().assertIsOff()
        val screen=compose.onRoot().fetchSemanticsNode().boundsInRoot
        val button=open.fetchSemanticsNode().boundsInRoot
        assertTrue(button.center.x>screen.width*0.75f && button.center.y<screen.height*0.25f)
        compose.onNodeWithText("Hugging Face’ten indir").assertIsDisplayed()
        compose.onNodeWithTag("home-local").assertTextContains("Telefondan GGUF seç").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(1000)
        screenshot("home")
        val code=compose.onNodeWithContentDescription("Kod modu")
        code.assertIsDisplayed().assertIsOff().performClick()
        code.assertIsOn()
        compose.onNodeWithText("Kod yazdır").assertIsDisplayed()
        code.performClick().assertIsOff()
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
