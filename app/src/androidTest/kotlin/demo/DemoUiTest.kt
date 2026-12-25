package demo

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class DemoUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun gallerySearchAndAlert() {
        ui.onNodeWithText("Demo").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("17")
        ui.onNodeWithText("17   Full-screen Alert").performClick()
        ui.onNodeWithText("End call").assertIsDisplayed().performClick()
        ui.onNodeWithText("Call summary").assertExists()
    }

    @Test fun reviewThenAlert() {
        ui.runOnIdle { ui.activity.demo.preview(Page.Incoming) }
        ui.onNodeWithText("Answer").performScrollTo().performClick()
        ui.onNodeWithText("Next · Review").performScrollTo().performClick()
        ui.onNodeWithText("Next · Alert").performScrollTo().performClick()
        ui.onNodeWithText("End call").assertIsDisplayed().performClick()
        ui.onNodeWithText("Alert · Possible scam").assertExists()
    }

    @Test fun walkthrough() {
        ui.onNodeWithText("Not now").performScrollTo().performClick()
        ui.onNodeWithText("Continue anyway").performScrollTo().performClick()
        ui.onNodeWithText("Use Lite mode instead").performScrollTo().performClick()
        ui.onNodeWithText("Grant permissions & continue").performScrollTo().performClick()
        ui.onNodeWithText("Continue to voice test").performScrollTo().performClick()
        ui.onNodeWithText("Skip for now").performScrollTo().performClick()
        ui.onNodeWithText("Skip for now").performScrollTo().performClick()
        ui.onNodeWithText("Simulate call").assertExists()
    }

    @Test fun allScreensInBothThemes() {
        for (mode in listOf("Light", "Dark")) {
            ui.runOnIdle { ui.activity.demo.theme.value = mode }
            for (p in Page.entries) {
                ui.runOnIdle {
                    ui.activity.demo.replaying = true
                    ui.activity.demo.preview(p)
                }
                ui.onNodeWithTag(p.name).assertIsDisplayed()
            }
        }
    }
}
