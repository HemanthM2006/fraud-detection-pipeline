package demo

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.compose.setContent
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class GuardScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun rulesRenderWithoutAttributingMixedSpeech() {
        val controller = (ui.activity.application as GuardApp).controller
        val rules = CallRules()
        val line = speech.TranscriptLine(kit.Track.MIXED,"share otp",0,500,true)
        try {
            ui.runOnIdle { ui.activity.setContent { PhoneTheme("Light") { SpeechPreview() } } }
            controller.ruleStatus.value = rules.evaluate(line)
            ui.onNodeWithText("Speaker unknown", substring=true).assertIsDisplayed()
            ui.onNodeWithText("May have missed", substring=true).assertIsDisplayed()
            assertFalse(rules.evaluate(line.copy(text="never share otp")).orEmpty().contains("Possible"))
            controller.ruleStatus.value = rules.evaluate(line.copy(speaker=kit.Track.CALLER))
            ui.onNodeWithText("ALERT", substring=true).assertIsDisplayed()
        } finally {
            controller.ruleStatus.value = null
        }
    }

    @Test fun endCallStaysVisibleWithLongTranscript() {
        ui.runOnIdle { ui.activity.setContent {
            PhoneTheme("Light") {
                ActiveCallLayout({ Label("Mixed speech ".repeat(400)) },
                    { Action("End call") {} })
            }
        } }
        ui.onNodeWithText("End call").assertIsDisplayed()
    }

    @Test fun reviewIsOptInShowsFinalLinesAndCanBeCleared() {
        assertNull(CallReview.start("off"))
        ui.runOnIdle { ui.activity.setContent { PhoneTheme("Dark") { PageBody { ReviewSettings() } } } }
        try {
            ui.onNodeWithText("After-call review · Debug").performClick()
            ui.onNodeWithText("Fast offline trial · Debug").performClick()
            val fast = checkNotNull(CallReview.start("fast"))
            assertTrue(fast.fastTrial)
            assertFalse(fast.checkKeywords)
            ui.onNodeWithText("Check financial terms · Debug").performScrollTo().performClick()
            ui.waitForIdle()
            val review = checkNotNull(CallReview.start("trial"))
            assertFalse(review.fastTrial)
            assertTrue(review.checkKeywords)
            val line = speech.TranscriptLine(kit.Track.MIXED,"fixture",0,500,false)
            review.add(line,50)
            review.add(line.copy(isFinal=true),80,"candidate",true)
            review.add(line.copy(isFinal=true,text="another fixture"),90,null,true,"OTP")
            review.finish()
            ui.onNodeWithText("Review last call · 2 lines").performScrollTo().performClick()
            ui.onNodeWithText("fixture").assertIsDisplayed()
            ui.onNodeWithText("Suggested · candidate").assertIsDisplayed()
            ui.onNodeWithText("Possible OTP · English retry only").assertIsDisplayed()
            ui.onNodeWithText("Clear").performClick()
            ui.runOnIdle { assertNull(CallReview.latest.value) }
            CallReview.start("old")
            CallReview.otherCall("new")
            assertNull(CallReview.latest.value)
        } finally {
            CallReview.enabled.value = false
            CallReview.keywords.value = false
            CallReview.fastTrial.value = false
            CallReview.clear()
        }
    }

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
