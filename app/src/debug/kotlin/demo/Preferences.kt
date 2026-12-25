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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument

@Composable fun Demo.Preferences(dest: Page) {
    PageBody {
        when (dest) {
            Page.Settings -> {
                SectionTitle("Protection mode")
                Split {
                    listOf("Full", "Lite").forEach { name ->
                        val on = (name == "Lite") == lite
                        Column(Modifier.weight(1f).clip(round).background(if (on) Color(0xff1e2a5e) else high)
                            .tap { lite = name == "Lite" }.padding(12.dp)) {
                            Label(name, 18, if (on) Color.White else ink, true)
                            Label(if (name == "Full") "Live audio + alerts" else "Screen numbers only", 14,
                                if (on) Color(0xffdde1ff) else sub)
                        }
                    }
                }
                Panel {
                    if (!consent) {
                        Line("Listening is off", "Review consent to enable the demo.", tail = "chevron_right") { go(Page.Welcome) }
                        HorizontalDivider()
                    }
                    Line("Protect unsaved numbers", "Skip contacts and trusted numbers", checked = unsaved) { unsaved = !unsaved }
                    HorizontalDivider()
                    Line("Protect hidden numbers", "Private or withheld callers", checked = protectHidden) { protectHidden = !protectHidden }
                }
                Panel {
                    val links = listOf(Page.Trusted, Page.Audio, Page.Upi, Page.Speech, Page.Judge, Page.Apps,
                        Page.Privacy, Page.About, Page.Debug, Page.Notifications, Page.Permissions, Page.Battery)
                    links.forEachIndexed { index, item ->
                        if (index != 0) HorizontalDivider()
                        Line(when (item) {
                            Page.Trusted -> "Trusted numbers"
                            Page.Audio -> "Audio method & self-test"
                            Page.Speech -> "Speech engine"
                            Page.About -> "About & research notice"
                            else -> item.title
                        }, tail = "chevron_right", compact = true) { go(item) }
                    }
                }
                Panel {
                    Line("Demo listening", "Simulate consent for on-device analysis", checked = consent) { consent = !consent }
                }
                SectionTitle("Theme")
                Choices(listOf("System", "Light", "Dark"), theme.collectAsState().value) { theme.value = it }
            }
            Page.Trusted -> TrustedNumbers()
            Page.Audio -> {
                Label("No method selected. Try a demo option below.", color = sub)
                Options(listOf("Automatic" to "Try methods verified by the voice test.",
                    "Clean capture" to "Requires wireless debugging pairing.",
                    "Your voice" to "Only your microphone.",
                    "Speaker protection" to "Use speakerphone with your permission."), audio) { audio = it }
                Panel {
                    Line("Last self-test", if (tested) "Demo only · No phone results" else "No results yet", "graphic_eq")
                    methods.forEach { Line(it, if (tested && (it != methods.first() || paired)) "Demo · Passed" else "Unverified") }
                }
                Action("Run self-test", icon = "replay") { go(Page.Voice) }
                Action("Pair Clean capture", true) { go(Page.Pair) }
                Action("Clear demo choice", true) { audio = null; notify("Audio method undecided") }
            }
            Page.Upi -> {
                Label("These examples do not change your phone settings.", color = sub)
                Options(listOf("UPI-safe mode" to "Reconnect on Wi-Fi when a call starts. Turn Developer options off when it ends.",
                    "Always armed" to "Keep wireless debugging and Developer options on."), upi) { upi = it }
                if (upi != "UPI-safe mode") Reveal {
                    Banner(Risk.Review, "Some bank apps may not open",
                        "Banking and UPI apps may detect wireless debugging. No settings are changed in this demo.")
                }
            }
            Page.Speech -> {
                Label("No speech engine selected. Try a demo option below.", color = sub)
                Options(listOf("Automatic" to "Use the method selected after testing.",
                    "System speech" to "Android on-device Hindi recognizer.",
                    "Offline model" to "Hinglish speech recognition on your phone."), speech) { speech = it }
                if (!downloaded) Banner(Risk.Review, "Offline Hindi speech missing", "Demo · Preview a local model installation. No network request.")
                ProgressDemo("Simulate model download", "Demo · Model ready", "Download failed · Check storage", { downloaded = it })
                Action("Clear demo choice", true) { speech = null; notify("Speech engine undecided") }
            }
            Page.Judge -> {
                Options(listOf("Off" to "Default · No AI judge.",
                    "On-device" to "Uses a local model where supported.",
                    "Groq online" to "Requires consent and your own API key."), judge) {
                    if (it == "Groq online") dialog = "Groq consent" else judge = it
                }
                Panel { Line("Privacy notice", "Groq can receive transcript text only if you opt in with your own key. Audio is never uploaded. This demo accepts no real keys and sends nothing.", "lock") }
            }
            Page.Apps -> {
                SectionTitle("Family alert contact")
                FamilyCard()
                Panel { Line("Family SMS", "Preview one SMS per Alert call", checked = sms) {
                    if (family == null) { pickerForTrust = false; go(Page.Picker) } else sms = !sms
                } }
                SectionTitle("Protected payment apps")
                Label("Warn me if I open one of these apps during an unknown call.", 14, sub)
                Panel {
                    (payApps + customApps).forEach { name ->
                        Line(name, checked = name in payments) {
                            payments = if (name in payments) payments - name else payments + name
                        }
                    }
                }
                var name by remember { mutableStateOf("") }
                Field(name, "Payment app name") { name = it }
                Action("Add payment app", true, "add") {
                    val clean = name.trim()
                    if (clean.isEmpty() || clean in payApps + customApps) notify("Enter a new app name")
                    else { customApps = customApps + clean; payments = payments + clean; name = "" }
                }
                Action("Preview payment warning") {
                    if (payments.isEmpty()) notify("Select a payment app first")
                    else { begin(); go(Page.Payment) }
                }
            }
            Page.Privacy -> {
                SectionTitle("Delete transcripts automatically")
                Options(listOf("After 1 day" to "Keep the most recent day.", "After 7 days" to "Default",
                    "Never" to "Keep until you delete them."), retention) { retention = it }
                Label("The demo uses temporary examples only. No call audio or real transcripts are stored.", color = sub)
                Spacer(Modifier.weight(1f))
                Pill("Delete all data", Modifier.fillMaxWidth(), "delete", Color(0xffb3261e), Color.White) { dialog = "Delete all data?" }
            }
            Page.About -> {
                Ring("shield", Color(0xff1e2a5e), Color(0xffdde1ff), false)
                Label("Scam Call Guard", 26, bold = true)
                Label("Version 0.2 · Demo · Android 11+", 14, sub)
                Panel(pad = 20) {
                    Label("Research prototype", 20, bold = true)
                    Label("Scam Call Guard is designed to help people in India spot possible phone scams in Hindi and English.")
                    Label("A warning is never proof of fraud. The app can miss scams or raise false alarms.")
                    Label("Never share OTP, PIN, CVV or remote-access codes. When unsure, hang up and call your bank on its official number.")
                    Label("Demo only. No live detection, phone role or microphone access.", 14, sub)
                }
                Action("Review consent", true) { go(Page.Welcome) }
            }
            Page.Debug -> {
                Panel {
                    Line("Save call audio (WAV)", "Debug preview only · No files created", checked = recording) { recording = !recording }
                }
                Panel(pad = 16) {
                    Label("Live transcript & scores", 20, bold = true)
                    Label("Demo · Rules only · No model scores", 14, sub)
                    Label("Caller [00:41]  SBI KYC update karna hai, account block hoga.", 14, numeric = true)
                    Label("You [00:44]  Kaun bol raha hai?", 14, numeric = true)
                    Label("Caller [01:35]  6-digit OTP jaldi bataiye.", 14, numeric = true)
                }
                SectionTitle("Evaluation log")
                Panel { Line(unknown, "Demo · Review 00:41 · Alert 01:35", "history", "chevron_right") { go(Page.Evaluation) } }
                Action("View all status states", true) { preview(Page.Status) }
            }
            Page.Evaluation -> Evaluation()
            else -> Unit
        }
    }
}

@Composable private fun Demo.TrustedNumbers() {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }
    val animated = motion.current
    Label("These numbers are never analysed, even when they are not saved in Contacts.", color = sub)
    Field(input, "Phone number", true) { input = it; error = "" }
    if (error != "") Label(error, 14, MaterialTheme.colorScheme.error)
    Split {
        Pill("Add", Modifier.weight(1f), "add") {
            error = when {
                digits(input).length !in 7..15 || !input.matches(Regex("[+0-9 ()-]+")) -> "Enter a valid number with 7 to 15 digits."
                trusted.any { digits(it) == digits(input) } -> "Already trusted"
                else -> { trust(input); input = ""; "" }
            }
        }
        Pill("Contacts", Modifier.weight(1f), "contacts", secondary, ink) { pickerForTrust = true; go(Page.Picker) }
    }
    if (trusted.isEmpty()) Label("No trusted numbers yet", 18, bold = true)
    LaunchedEffect(deleting) {
        val target = deleting ?: return@LaunchedEffect
        val index = trusted.indexOf(target)
        if (animated) delay(EXIT.toLong())
        trusted = trusted - target
        deleting = null
        notify("Removed $target") {
            if (trusted.none { digits(it) == digits(target) })
                trusted = trusted.toMutableList().also { it.add(index.coerceIn(0, it.size), target) }
        }
    }
    Panel {
        trusted.forEach { phone ->
            key(phone) {
                AnimatedVisibility(deleting != phone, exit = shrinkVertically(tween(EXIT)) + fadeOut(tween(EXIT))) {
                    Line(phone, display(phone).takeIf { it != phone } ?: "Trusted number", tail = "delete") {
                        deleting = phone
                    }
                }
            }
        }
    }
}

@Composable private fun Demo.Evaluation() {
    val ctx = LocalContext.current
    val save = rememberLauncherForActivityResult(CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                checkNotNull(ctx.contentResolver.openOutputStream(uri)).bufferedWriter().use { file ->
                    file.write("source,caller,engine,review,alert,battery,truth,notes\n")
                    val safe = notes.replace("\"", "\"\"").let { if (it.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$it" else it }
                    file.write("Demo,9811273045,Clean capture,00:41,01:35,1.4,$truth,\"$safe\"\n")
                }
            }.onSuccess { notify("Demo CSV saved") }.onFailure { notify("Export failed · ${it.message}") }
        }
    }
    Label("Demo evaluation · Example values only. No phone measurements.", color = sub)
    if (entries.isEmpty()) Label("No evaluation records", 20, bold = true)
    else {
        Banner(Risk.Alert, unknown, "Demo · Clean capture · Alert")
        Panel(pad = 16) {
            Label("Review 00:41   Alert 01:35", 14, numeric = true)
            Label("Battery drop · 1.4%", 14, numeric = true)
            Choices(listOf("Scam", "Normal", "Unknown"), truth) { truth = it }
            Field(notes, "Demo notes") { notes = it }
        }
        Action("Export demo CSV", icon = "download") { save.launch("guard-demo.csv") }
    }
}

@Composable fun Demo.DialogBody() {
    when (dialog) {
        "Continue without listening?" -> {
            Label("You can use the phone demo and enable listening later in Settings.")
            Action("Continue anyway") { consent = false; go(Page.Role) }
        }
        "Keypad" -> {
            Label(tone.ifBlank { "Demo tones" }, 24, numeric = true)
            NumberGrid { tone = (tone + it).takeLast(18) }
            Action("Done") { dialog = "" }
        }
        "Groq consent" -> {
            var accepted by remember { mutableStateOf(false) }
            var key by remember { mutableStateOf(false) }
            Label("The planned Groq judge sends short transcript text to Groq for a second opinion, never audio. It needs your own API key. This preview sends nothing.")
            Line("I consent to this demo", checked = accepted) { accepted = !accepted }
            Line("Use a simulated key", "Do not enter a real key.", checked = key) { key = !key }
            if (accepted && key) Action("Enable Groq demo") { judge = "Groq online"; dialog = "" }
        }
        "Delete all data?" -> {
            Label("Remove demo call history, notes, trusted numbers, family contact and settings? This does not affect your phone or exported files.")
            Action("Delete all") { clear() }
        }
        "Exit alert" -> {
            Label("The Alert remains active until this simulated call ends.")
            Action("End call") { finish() }
        }
    }
    if (dialog != "Keypad") Action("Cancel", true) { dialog = "" }
}
