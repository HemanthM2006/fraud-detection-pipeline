package detect

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReplayTest {
    // 12 synthetic sequences evaluated with the supplied Python CallSession.
    // These thresholds exercise branches only. They are not product defaults.
    @Test fun pythonParity() {
        val config = PolicyConfig(0.5, 2, 0.8, 0.4)
        var policy = PolicyEngine(config)
        var index = 0L
        fun reset() {
            policy = PolicyEngine(config)
            index = 0
        }
        fun step(text: String, score: Double, level: Level, ema: Double, first: Long?) {
            val state = policy.update(index++, RulesEngine.evaluate(text), score)
            assertEquals(level, state.level)
            assertEquals(ema, state.smoothedScore!!, 1e-10)
            assertEquals(first, state.firstAlertMs)
        }
        step("hello", 0.1, Level.NORMAL, 0.1, null)
        step("fine", 0.2, Level.NORMAL, 0.15000000000000002, null)
        reset()
        step("police", 0.0, Level.REVIEW, 0.0, null)
        step("hello", 0.0, Level.REVIEW, 0.0, null)
        reset()
        step("share otp", 0.0, Level.ALERT, 0.0, 0L)
        step("hello", 0.0, Level.ALERT, 0.0, 0L)
        reset()
        step("never share otp", 0.5, Level.REVIEW, 0.5, null)
        step("thank you", 0.1, Level.NORMAL, 0.3, null)
        reset()
        step("hello", 0.95, Level.REVIEW, 0.95, null)
        step("hello", 0.95, Level.ALERT, 0.95, 1L)
        step("hello", 0.0, Level.ALERT, 0.475, 1L)
        reset()
        step("hello", 1.0, Level.REVIEW, 1.0, null)
        step("hello", 0.0, Level.REVIEW, 0.5, null)
        step("hello", 1.0, Level.REVIEW, 0.75, null)
        step("hello", 1.0, Level.REVIEW, 0.875, null)
        reset()
        step("install anydesk", 0.1, Level.ALERT, 0.1, 0L)
        step("open app", 0.9, Level.ALERT, 0.5, 0L)
        reset()
        step("account blocked", 0.0, Level.REVIEW, 0.0, null)
        step("send bitcoin", 0.0, Level.ALERT, 0.0, 1L)
        reset()
        step("Customer: tell pin", 0.0, Level.NORMAL, 0.0, null)
        step("hello", 0.0, Level.NORMAL, 0.0, null)
        reset()
        step("send money", 0.1, Level.REVIEW, 0.1, null)
        step("give cvv", 0.1, Level.ALERT, 0.1, 1L)
        step("hello", 0.1, Level.ALERT, 0.1, 1L)
        reset()
        step("hello", 0.4, Level.REVIEW, 0.4, null)
        step("hello", 0.8, Level.REVIEW, 0.6000000000000001, null)
        step("hello", 1.0, Level.REVIEW, 0.8, null)
        step("hello", 1.0, Level.ALERT, 0.9, 3L)
        reset()
        step("pay fee", 0.95, Level.REVIEW, 0.95, null)
        step("hello", 0.95, Level.ALERT, 0.95, 1L)
    }
}
