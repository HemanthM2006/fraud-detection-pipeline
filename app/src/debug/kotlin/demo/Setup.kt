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

@Composable fun Demo.Setup(dest: Page) {
    PageBody {
        when (dest) {
            Page.Splash -> {
                Spacer(Modifier.weight(1f))
                Ring("brand", Color(0xff1e2a5e), Color(0xffb9c3ff))
                Label("Scam Call Guard", 32, bold = true, center = true)
                Label("Calm, on-device protection for calls from unsaved numbers.", color = sub, center = true)
                Spacer(Modifier.weight(1f))
                Action("Get started", icon = "arrow_forward") { go(Page.Welcome, true) }
                Label("Research prototype · Demo only", 14, sub)
            }
            Page.Welcome -> {
                var agreed by remember { mutableStateOf(false) }
                Heading("Calm protection for calls from unsaved numbers",
                    "Works as your phone app. Checks unknown calls live in Hindi and English so you can decide safely.")
                Panel {
                    Line("What the app hears", "Only unsaved or hidden numbers. Saved contacts, trusted numbers and emergency calls are never analysed.", "hearing")
                    Line("Data stays on your phone", "Analysis stays on-device by default. An optional online judge requires separate consent.", "smartphone")
                    Line("Research prototype", "A warning is a helpful signal, not proof of fraud. Verify with your bank on its official number.", "info")
                }
                Row(Modifier.fillMaxWidth().clip(round).background(high).tap { agreed = !agreed }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Checkbox(agreed, null)
                    Label("I understand this is a research prototype and agree to the on-device analysis demo.", 14)
                }
                Spacer(Modifier.weight(1f))
                Action("I agree", icon = "arrow_forward") {
                    if (!agreed) notify("Select the consent box or choose Not now")
                    else { consent = true; go(Page.Role) }
                }
                Action("Not now", true) { dialog = "Continue without listening?" }
            }
            Page.Role -> {
                Box(Modifier.fillMaxWidth()) { Box(Modifier.size(56.dp).background(Color(0xff1e2a5e), CircleShape), contentAlignment = Alignment.Center) { IconMark("call", Color(0xffdde1ff), 28) } }
                Heading("Set as your default phone app", "See incoming calls, live warnings and payment app alerts. This demo never changes your dialer.")
                Panel(pad = 16) {
                    Label("Full protection", 20, bold = true)
                    listOf("Live Hindi & English warnings", "Full-screen Alert with End call", "Your contacts and dual SIM stay intact").forEach {
                        Split { IconMark("check_circle"); Label(it, 15) }
                    }
                }
                Panel(pad = 16) {
                    Label("Prefer your current dialer?", 18, bold = true)
                    Label("Lite mode checks incoming numbers. You choose when to use speaker protection.", 14, sub)
                }
                Spacer(Modifier.weight(1f))
                Action("Set as default phone app") { lite = false; go(Page.Permissions) }
                Action("Use Lite mode instead", true) { lite = true; go(Page.Permissions) }
            }
            Page.Permissions -> {
                Heading("Permissions needed", "Each permission has one clear job. Demo choices do not affect Android.")
                var denied by remember { mutableStateOf(false) }
                Choices(listOf("Pending", "All granted", "Denied"), if (denied) "Denied" else if (grants.size == 7) "All granted" else "Pending") {
                    denied = it == "Denied"
                    grants = when (it) {
                        "Pending" -> emptySet()
                        "Denied" -> permissions.toSet() - "Microphone"
                        else -> permissions.toSet()
                    }
                }
                if (denied) Banner(Risk.Review, "Microphone permission denied", "Listening is unavailable. Tap Microphone to restore demo access.")
                val descriptions = listOf("Skips people you know", "Places and answers SIM calls", "Shows recent calls",
                    "Incoming call controls", "Listens on-device", "Warns when a payment app opens", "Shows urgent warnings")
                val symbols = listOf("contacts","call","history","notifications","mic","payments","warning")
                Panel {
                    permissions.forEachIndexed { index, permission ->
                        val granted = permission in grants
                        if (index > 0) HorizontalDivider()
                        Row(Modifier.fillMaxWidth().tap {
                            grants = if (granted) grants - permission else grants + permission
                            if (permission == "Microphone") denied = granted
                        }.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconMark(symbols[index])
                            Column(Modifier.weight(1f)) {
                                Label(permission, 16, bold = true)
                                Label(descriptions[index], 14, sub)
                            }
                            when {
                                granted -> IconMark("check_circle", if (dark.current) Color(0xff6dd58c) else Color(0xff146c2e))
                                denied && index == 4 -> Label("Denied", 14, MaterialTheme.colorScheme.error, true)
                                else -> Label("Allow", 14, primary, true, Modifier.background(secondary, CircleShape).padding(10.dp))
                            }
                        }
                    }
                }
                Action("Grant permissions & continue") { grants = permissions.toSet(); go(Page.Battery) }
                Action("Continue with selected access", true) { go(Page.Battery) }
            }
            Page.Battery -> {
                var brand by remember { mutableStateOf("Xiaomi") }
                var unrestricted by remember { mutableStateOf(false) }
                Heading("Keep protection awake", "Some phones close background apps to save battery.")
                Panel { Line("Battery optimisation", if (unrestricted) "Demo · Unrestricted" else "Set to Unrestricted",
                    "battery_saver", checked = unrestricted) { unrestricted = !unrestricted } }
                val instructions = mapOf(
                    "Xiaomi" to "Xiaomi / Redmi / POCO\nSettings → Apps → Permissions → Background autostart. Enable Scam Call Guard and choose No restrictions in Battery saver.",
                    "Vivo" to "Vivo / iQOO\niManager → App manager → Autostart. Allow high background power usage under Battery.",
                    "Oppo" to "Settings → Apps → App management → Scam Call Guard → Battery usage. Allow background activity and auto-launch.",
                    "Realme" to "App info → Battery usage. Enable foreground activity, background activity and auto launch."
                )
                SectionTitle("Autostart guide by phone brand")
                Choices(instructions.keys.toList(), brand) { brand = it }
                Panel(pad = 16) { Label(instructions.getValue(brand)) }
                Spacer(Modifier.weight(1f))
                Action("Continue to voice test") { go(Page.Voice) }
            }
            Page.Voice -> {
                Heading("Voice self-test", "Preview the three audio methods. No microphone is used. Your audio method is still undecided.")
                Panel { Line("Simulated test call", "Preview a result, then run the test.", "graphic_eq") }
                ProgressDemo("Run voice test", "Demo · Voice test completed", "Silent audio · No usable speech", { tested = it })
                Panel {
                    methods.forEachIndexed { i, title ->
                        val result = when {
                            i == 0 && !paired -> "Not paired"
                            !tested -> "Not verified"
                            else -> "Demo · Passed"
                        }
                        Line(title, result, listOf("verified_user","mic","volume_up")[i])
                    }
                }
                Spacer(Modifier.weight(1f))
                Action("Set up Clean capture") { go(Page.Pair) }
                Action("Skip for now", true) { go(Page.Family) }
            }
            Page.Pair -> {
                var code by remember { mutableStateOf("") }
                Heading("Pair Clean capture", "Optional · Preview pairing without enabling wireless debugging.")
                Panel {
                    Line("1   Connect to Wi-Fi", "Developer options → Wireless debugging")
                    Line("2   Pair device with pairing code", "A notification would request six digits.")
                    Line("3   Enter demo code 123456", "Never enter a real pairing code here.")
                }
                Field(code, "6-digit demo code", true) { code = it.filter(Char::isDigit).take(6) }
                Spacer(Modifier.weight(1f))
                ProgressDemo("Pair", "Demo · Paired", "Wrong pairing code. Try 123456.", { paired = it },
                    valid = code == "123456", chooseResult = false)
                if (paired) Action("Continue") { go(Page.Family) }
                Action("Skip for now", true) { go(Page.Family) }
            }
            Page.Family -> {
                Heading("Trusted family contact", "Optional · One SMS on the first Alert can ask a family member to check on you. This demo sends nothing.")
                FamilyCard()
                Panel(pad = 16) {
                    Label("SMS preview", 18, bold = true)
                    Label("Scam Call Guard: Asha Sharma may be on a scam call now", color = sub)
                }
                Spacer(Modifier.weight(1f))
                Action("Save & finish setup") {
                    if (family == null) notify("Choose a family contact or skip this step")
                    else { sms = true; go(Page.Recents, true) }
                }
                Action("Skip for now", true) { sms = false; go(Page.Recents, true) }
            }
            else -> Unit
        }
    }
}

@Composable fun Demo.FamilyCard() {
    Panel {
        Line(family?.name ?: "Choose a contact", family?.number ?: "Tap to open the contact list", "contacts", "edit") {
            pickerForTrust = false
            go(Page.Picker)
        }
    }
}

@Composable fun ProgressDemo(title: String, success: String, failure: String, done: (Boolean) -> Unit,
    valid: Boolean = true, chooseResult: Boolean = true) {
    var fail by remember { mutableStateOf(false) }
    var run by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var running by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val animate = motion.current
    LaunchedEffect(run) {
        if (run > 0) {
            running = true
            result = null
            val ok = valid && !fail
            progress.snapTo(0f)
            progress.animateTo(1f, tween(if (animate) 1450 else 0))
            result = ok
            running = false
            done(ok)
        }
    }
    if (running) {
        LinearProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxWidth())
        Label("Demo · ${(progress.value * 100).toInt()}%")
    } else {
        if (chooseResult) Choices(listOf("Success", "Failure"), if (fail) "Failure" else "Success") { fail = it == "Failure" }
        Action(title, icon = "replay") { run++ }
        result?.let { ok -> Reveal(scale = true) {
            Banner(if (ok) Risk.Protected else Risk.Review, if (ok) success else failure, "Simulated result only")
        } }
    }
}
