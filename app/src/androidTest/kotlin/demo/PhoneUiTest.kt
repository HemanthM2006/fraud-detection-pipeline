package demo

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class PhoneUiTest {
    @get:Rule val ui = createAndroidComposeRule<PhoneActivity>()

    @Test fun speechSettingsStartOffAndDiscloseMissingGoldenData() {
        ui.runOnIdle {
            ui.activity.startActivity(Intent(ui.activity, PhoneActivity::class.java)
                .setAction(Intent.ACTION_DIAL).setData(Uri.parse("tel:5550107")))
        }
        ui.waitUntil(10000) { ui.onAllNodesWithText("5550107").fetchSemanticsNodes(atLeastOneRootRequired=false).isNotEmpty() }
        ui.onNodeWithText("Settings").performClick()
        ui.onNodeWithText("Speech engine").performScrollTo().performClick()
        ui.onNodeWithText("No transcription").assertExists()
        ui.onNodeWithText("Offline model").assertExists()
        ui.onNodeWithText("Normalizer unverified",substring=true).assertExists()
    }

    @Test fun dialIntentOnlyPrefills() {
        ui.runOnIdle {
            ui.activity.startActivity(Intent(ui.activity, PhoneActivity::class.java)
                .setAction(Intent.ACTION_DIAL).setData(Uri.parse("tel:5550107")))
        }
        ui.waitUntil(10000) { ui.onAllNodesWithText("5550107").fetchSemanticsNodes(atLeastOneRootRequired=false).isNotEmpty() }
        ui.onNodeWithContentDescription("Backspace").performScrollTo().performClick()
        ui.onNodeWithText("555010").assertExists()
        ui.onNodeWithText("Settings").performClick()
        ui.onNodeWithText("Not protected").assertExists()
        ui.onNodeWithText("Trusted numbers").performScrollTo().performClick()
        ui.onNodeWithText("Add number").assertExists()
    }
}
