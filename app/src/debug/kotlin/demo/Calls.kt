package demo

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import com.scamcallguard.R

import android.os.VibrationEffect
import android.os.Vibrator

@Composable private fun endColors(): Pair<Color, Color> = if (dark.current)
    Color(0xfff2b8b5) to Color(0xff601410) else Color(0xffb3261e) to Color.White

@Composable fun Demo.CallPage(dest: Page) {
    val (red, onRed) = endColors()
    val green = if (dark.current) Color(0xff6dd58c) else Color(0xff146c2e)
    val onGreen = if (dark.current) Color(0xff003915) else Color.White
    PageBody {
        when (dest) {
            Page.Incoming -> {
                val variants = linkedMapOf("Unsaved" to unknown, "Hidden" to hidden,
                    "Saved" to contacts.last().number, "Emergency" to emergency)
                Choices(variants.keys.toList(), variants.entries.firstOrNull { it.value == number }?.key ?: "Unsaved") {
                    begin(variants.getValue(it))
                }
                Spacer(Modifier.weight(.6f))
                Label("Incoming call · SIM $sim · ${if (sim == 1) "Jio 5G" else "Airtel"}", color = sub)
                Ring(if (display(number) == number) "person_off" else "person", Color(0xff1e2a5e), Color(0xffdde1ff), false)
                Caller()
                if (isEmergency(number)) {
                    Label("Handled by the system dialer. Protection is excluded.", center = true)
                    Action("Leave preview") { go(Page.Recents, true) }
                } else {
                    Badge(when {
                        !eligible -> "Not analysed"
                        lite -> "Lite · Tap for speaker protection after answering"
                        else -> "Will be protected when answered"
                    }, if (eligible) Risk.Protected else Risk.Paused)
                    Spacer(Modifier.weight(1f))
                    Split {
                        Pill("Decline", Modifier.weight(1f).heightIn(min = 64.dp), "call_end", red, onRed) { finish(true) }
                        Pill("Answer", Modifier.weight(1f).heightIn(min = 64.dp), "call",
                            green, onGreen) {
                            elapsed = 0
                            if (lite && eligible) risk = Risk.Paused
                            go(Page.Live, true)
                        }
                    }
                }
            }
            Page.Outgoing, Page.Live -> {
                val live = dest == Page.Live
                LaunchedEffect(live, hold) {
                    if (live && !hold) while (true) { delay(1000); elapsed++ }
                }
                if (live && large.current) Label(if (hold) "On hold" else
                    "%02d:%02d".format(elapsed / 60, elapsed % 60), 18, sub, numeric = live)
                Spacer(Modifier.weight(1f))
                val visibleRisk = if (eligible) risk else Risk.Paused
                val (bg, fg) = visibleRisk.colors()
                val ring by animateColorAsState(bg, tween(STATE))
                if (live) Ring(visibleRisk.icon, ring, fg, eligible && !hold && risk != Risk.Paused)
                else Ring("call_made", Color(0xff1e2a5e), Color(0xffdde1ff), false)
                Caller(if (!live) "Ringing…" else if (eligible && risk == Risk.Protected) "Unsaved number · Listening on-device" else "")
                if (!eligible) Label("Not analysed · Protection excluded", color = sub)
                else if (!live) Badge("Protection ready · Demo", Risk.Protected)
                else {
                    if (risk == Risk.Protected) Badge("Protected · Demo", risk) { go(Page.Status) }
                    else Banner(risk, if (risk == Risk.Review) "Review · Account block threat" else risk.title,
                        risk.detail) { go(Page.Status) }
                    if (risk != Risk.Alert) {
                        Split {
                            val paused = risk == Risk.Paused
                            Pill(if (paused) "Resume" else "Pause protection", Modifier.weight(1f),
                                if (paused) "mic" else "pause", high, ink, 14) {
                                risk = if (paused) Risk.Protected else Risk.Paused
                            }
                            Pill("Speaker protection", Modifier.weight(1f), "volume_up", secondary, ink, 14) {
                                speaker = true; risk = Risk.Switched
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (waiting != null) {
                    Line("Swap calls", "On hold · ${display(waiting!!)}", "swap_calls", "chevron_right") {
                        val previous = number
                        number = waiting!!
                        waiting = previous
                        sim = 3 - sim
                        hold = false
                    }
                }
                Controls(live)
                if (live) {
                    Split {
                        if (eligible && risk != Risk.Alert && risk != Risk.Paused) {
                            val next = if (risk == Risk.Review) Risk.Alert else Risk.Review
                            Pill("Next · ${next.title}", Modifier.weight(1f), bg = high, fg = ink, size = 14) {
                                risk = next
                                if (next == Risk.Alert) go(Page.Alert, true)
                            }
                        } else Spacer(Modifier.weight(1f))
                        RoundIcon("call_end", "End call", red, onRed, 64) { finish() }
                        if (waiting == null) Pill("2nd call", Modifier.weight(1f), "add_call", high, ink, 14) { go(Page.Second) }
                        else Spacer(Modifier.weight(1f))
                    }
                } else {
                    Action("Demo · Connect call") { elapsed = 0; go(Page.Live, true) }
                    RoundIcon("call_end", "End call", red, onRed, 64) { finish(true) }
                }
            }
            Page.Second -> {
                Panel { Line(display(number), "Active · SIM $sim", "call") }
                Spacer(Modifier.weight(1f))
                Badge("Second incoming call · SIM ${3-sim}")
                val other = if (number == contacts.last().number) contacts.first() else contacts.last()
                Ring("person", secondary, ink, false)
                Label(other.name, 24, bold = true, center = true)
                Label("${other.number} · Saved contact", 14, sub)
                Spacer(Modifier.weight(1f))
                Pill("Answer and hold current call", Modifier.fillMaxWidth(), "phone_paused", green, onGreen) {
                    waiting = number
                    number = other.number
                    sim = 3 - sim
                    hold = false
                    go(Page.Live, true)
                }
                Action("End current & answer", true, "swap_calls") {
                    begin(other.number, 3 - sim)
                    elapsed = 0
                    go(Page.Live, true)
                }
                Pill("Decline incoming", Modifier.fillMaxWidth(), "call_end", red, onRed) { go(Page.Live, true) }
            }
            Page.Status -> {
                Label(display(number), 22, bold = true, numeric = true)
                Label("Choose a simulated call state", 14, sub)
                Risk.entries.forEach { example ->
                    Banner(example) {
                        if (!eligible) notify("This caller is excluded. Choose an unsaved demo caller.")
                        else {
                            risk = example
                            if (risk == Risk.Switched) speaker = true
                            go(if (risk == Risk.Alert) Page.Alert else Page.Live, true)
                        }
                    }
                }
                Action("Preview payment warning", true) { go(Page.Payment) }
            }
            Page.Alert -> {
                val context = LocalContext.current
                @Suppress("DEPRECATION")
                LaunchedEffect(Unit) {
                    context.getSystemService(Vibrator::class.java)?.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 320), -1))
                }
                Spacer(Modifier.weight(1f))
                Ring("warning", Color.White, Color(0xffb3261e), once = true)
                Label("Possible scam:\nhang up", 32, Color.White, true, center = true)
                Label("Reason: Caller asked for your bank OTP.", 20, Color.White, true, center = true)
                Panel(Color(0xff861c16), 24) {
                    Label("Never share OTP, PIN, CVV or passwords. Call your bank on its official number.", 16, Color.White, true)
                }
                Label("Caller · ${display(number)}", 14, Color.White, numeric = true)
                Spacer(Modifier.weight(1f))
            }
            Page.Payment -> {
                Spacer(Modifier.weight(1f))
                Badge("${payments.firstOrNull() ?: "Payment app"} opened during call", symbol = "account_balance_wallet")
                Panel(if (dark.current) high else Color.White, 20) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Ring("warning", Risk.Review.colors().first, Risk.Review.colors().second, false)
                        Label("Hang up first?", 24, bold = true)
                    }
                    Label("You are on a call with an unknown number. Scammers ask you to pay or share OTPs. Hang up first?", center = true)
                    Panel(low, 12) { Label("Active call", 14, sub); PhoneLabel(number) }
                    Pill("Hang up", Modifier.fillMaxWidth(), "call_end", red, onRed) { finish() }
                    Action("Continue", true) { go(Page.Live, true) }
                }
                Spacer(Modifier.weight(1f))
            }
            Page.Notifications -> {
                Label("Demo previews only · No system notifications or messages are sent.", 14, sub)
                Panel(pad = 16) {
                    Label("Scam Call Guard · Incoming call", 16, bold = true)
                    Label("$unknown · Unsaved number")
                    Split {
                        Pill("Decline", Modifier.weight(1f), bg = red, fg = onRed) { finish(true) }
                        Pill("Answer", Modifier.weight(1f), bg = green, fg = onGreen) { go(Page.Live, true) }
                    }
                }
                Banner(Risk.Review, "Tap for speaker protection", "Clean capture is unavailable. Use speakerphone to hear both voices.") {
                    if (eligible) { speaker = true; risk = Risk.Switched; go(Page.Live) }
                    else notify("This caller is excluded")
                }
                Panel { Line("Enter pairing code", "Open the demo code entry screen", "developer_mode", "chevron_right") { go(Page.Pair) } }
                Banner(Risk.Alert, "Family SMS preview", "Scam Call Guard: Asha Sharma may be on a scam call now") { go(Page.Apps) }
            }
            else -> Unit
        }
    }
}

@Composable fun Demo.Caller(caption: String = "") {
    Label(display(number), 28, bold = true, center = true, numeric = number == display(number) && number.startsWith("+"))
    Label(when {
        isEmergency(number) -> "Emergency · Preview only"
        number == hidden -> "Hidden number"
        display(number) != number -> "$number · Saved contact"
        trusted.any { digits(it) == digits(number) } -> "Trusted number"
        caption.isNotBlank() -> caption
        else -> "Unsaved number"
    }, 16, sub, center = true)
}

@Composable fun Demo.Controls(live: Boolean) {
    val controls = listOf("Mute", "Keypad", "Speaker", "Hold").take(if (live) 4 else 3)
    controls.chunked(if (large.current) 2 else 4).forEach { group ->
        Split {
            group.forEach { name ->
                val active = when (name) { "Mute" -> mute; "Speaker" -> speaker; "Hold" -> hold; else -> false }
                val icon = when (name) { "Mute" -> "mic_off"; "Keypad" -> "dialpad"; "Speaker" -> "volume_up"; else -> "pause" }
                Column(Modifier.weight(1f).clip(round).background(if (active) secondary else low)
                    .tap {
                        when (name) {
                            "Mute" -> mute = !mute
                            "Keypad" -> dialog = "Keypad"
                            "Speaker" -> { speaker = !speaker; if (!speaker && risk == Risk.Switched) risk = Risk.Paused }
                            "Hold" -> hold = !hold
                        }
                    }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconMark(icon, ink)
                    Label(if (active) when (name) { "Mute" -> "Unmute"; "Hold" -> "Resume"; else -> "Speaker on" } else name,
                        12, bold = true, center = true)
                }
            }
        }
    }
}
