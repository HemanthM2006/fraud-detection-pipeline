package demo

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test

class VisualReviewTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun capture(name: String) {
        ui.mainClock.advanceTimeBy(520)
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        val folder = File(ui.activity.getExternalFilesDir(null), "review")
        folder.mkdirs()
        File(folder, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    @Test fun openFromDemo() {
        val screenshots = InstrumentationRegistry.getArguments().getString("screenshots") == "true"
        for (mode in if (screenshots) listOf("Dark", "Light") else listOf("System")) {
            for (p in Page.entries) {
                ui.onNodeWithText("Demo").performClick()
                if (p == Page.Splash) ui.onNodeWithText(mode).performClick()
                val title = "${p.ordinal.toString().padStart(2,'0')}   ${p.title}"
                ui.onNodeWithTag("gallery").performScrollToNode(hasText(title))
                ui.onNodeWithText(title).performClick()
                ui.onNodeWithTag(p.name).assertIsDisplayed()
                if (screenshots) capture("$mode-${p.ordinal}")
                if (p == Page.Live) {
                    ui.onNodeWithText("Next · Review").performScrollTo().performClick()
                    ui.onNodeWithText("Review · Account block threat").assertIsDisplayed()
                    if (screenshots) {
                        // Android draws the press ripple outside the Compose test clock.
                        android.os.SystemClock.sleep(450)
                        capture("$mode-review")
                    }
                }
            }
        }
    }
}
