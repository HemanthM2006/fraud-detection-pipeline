package demo

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.compose.setContent
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class GuardScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun singleTapKeepsControlsGuardedAndHoldReleases() {
        var unlocked = false
        ui.runOnIdle { ui.activity.setContent {
            PhoneTheme("Dark",true) {
                GuardScreen(180,"Audio active") { unlocked = true }
            }
        } }
        ui.onNodeWithText("03:00").assertIsDisplayed()
        val button = ui.onNodeWithText("Hold for call controls")
        button.performClick()
        ui.runOnIdle { assertFalse(unlocked) }
        button.performTouchInput { longClick() }
        ui.runOnIdle { assertTrue(unlocked) }
    }
}
