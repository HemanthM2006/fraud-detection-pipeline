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

@Composable fun Demo.Dashboard() {
    val hour = java.time.LocalTime.now().hour
    val greeting = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    var filter by remember { mutableStateOf("All") }
    PageBody {
        Reveal {
            Split {
                Label("$greeting, Asha", 18, bold = true, mod = Modifier.weight(1f))
                Pill("Simulate call", icon = "ring_volume", bg = secondary, fg = ink, size = 14) {
                    begin()
                    go(Page.Incoming)
                }
            }
        }
        Reveal(scale = true) {
            val active = consent && (unsaved || protectHidden)
            Banner(if (active) Risk.Protected else Risk.Paused,
                if (!active) "Not protected" else if (lite) "Lite mode" else "Protected · Demo",
                if (active) "Shows how warnings look for unknown callers. No live listening." else "Listening is off. Tap to review settings.") {
                go(Page.Settings, true)
            }
        }
        Choices(listOf("All", "Missed", "Flagged"), filter) {
            filter = it
        }
        val visible = entries.filter {
            when (filter) {
                "Missed" -> it.verdict == "Missed"
                "Flagged" -> it.verdict in listOf("Review", "Alert", "Scam")
                else -> true
            }
        }
        when {
            visible.isEmpty() -> {
                IconMark("history", size = 48)
                Label("No recent calls yet", 20, bold = true)
                Label("Incoming and outgoing calls will appear here with their protection status.", color = sub, center = true)
            }
            else -> Panel {
                visible.forEachIndexed { index, entry ->
                    key(entry, index) {
                        Reveal(index) {
                            Column {
                                if (index != 0) HorizontalDivider()
                                CallRow(entry) { selected = entry; go(Page.Summary) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun CallRow(entry: Entry, open: () -> Unit) {
    val risk = when (entry.verdict) {
        "Review" -> Risk.Review
        "Alert", "Scam" -> Risk.Alert
        "Protected", "Safe" -> Risk.Protected
        else -> Risk.Paused
    }
    val (bg, fg) = risk.colors()
    val missed = entry.verdict == "Missed"
    val name = display(entry.number)
    Row(Modifier.fillMaxWidth().tap(action = open).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconMark(if (missed) "call_missed" else if (name != entry.number) "call_made" else "call_received",
            if (missed || risk == Risk.Alert) MaterialTheme.colorScheme.error else primary, 20)
        Column(Modifier.weight(1f)) {
            Label(name, 17, bold = true, numeric = name.startsWith("+"))
            Label(entry.info.replace(" · ", "  ·\u00a0").replace("SIM ", "SIM\u00a0"), 14, sub)
            if (large.current) Row(Modifier.background(bg, CircleShape).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconMark(risk.icon, fg, 16)
                Label(" ${entry.verdict}", 14, fg, true)
            }
        }
        if (!large.current) Row(Modifier.background(bg, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (risk != Risk.Paused) IconMark(risk.icon, fg, 14)
            Label(entry.verdict, 12, fg, true)
        }
    }
}

@Composable fun Demo.People(picker: Boolean) {
    var query by remember { mutableStateOf("") }
    PageBody {
        TextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
            placeholder = { Label("Search name or number", 15, sub) },
            leadingIcon = { IconMark("search", sub) }, colors = TextFieldDefaults.colors(
                focusedContainerColor = high, unfocusedContainerColor = high,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
        if (picker) Label(if (pickerForTrust) "Choose a trusted number" else "Choose a family contact", color = sub)
        else Split { IconMark("shield"); Label("Saved contacts, trusted numbers and emergency calls are never analysed.", 14, sub) }
        val matches = contacts.filter { it.name.contains(query, true) ||
            (query.any(Char::isDigit) && it.number.filter(Char::isDigit).contains(query.filter(Char::isDigit))) }
        if (matches.isEmpty()) {
            Label("No matching contacts", 20, bold = true)
            Label("Try another name or phone number.", color = sub)
        }
        Panel {
            matches.forEachIndexed { i, person ->
                if (i != 0) HorizontalDivider()
                Row(Modifier.fillMaxWidth().tap {
                    if (picker) {
                        if (pickerForTrust) trust(person.number) else family = person
                        back()
                        notify("Selected ${person.name}")
                    } else {
                        begin(person.number)
                        go(Page.Outgoing)
                    }
                }.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(44.dp).background(secondary, CircleShape), contentAlignment = Alignment.Center) {
                        Label(person.initials, 14, bold = true)
                    }
                    Column(Modifier.weight(1f)) {
                        Label(person.name, 17, bold = true)
                        Label(person.number, 14, sub, numeric = true)
                    }
                    Box(Modifier.size(44.dp).background(if (picker) Color.Transparent else secondary, CircleShape),
                        contentAlignment = Alignment.Center) { IconMark(if (picker) "chevron_right" else "call", ink, 20) }
                }
            }
        }
        if (picker) Action("Cancel", true) { back() }
    }
}

@Composable fun Demo.Dialer() {
    PageBody {
        Spacer(Modifier.weight(1f))
        Label(dial.ifEmpty { "Enter number" }, 28, if (dial == "") sub else ink, true, center = true, numeric = true)
        if (dial.isNotBlank()) Label(when {
            isEmergency(dial) -> "Emergency number · Demo dialing disabled"
            display(dial) != dial -> display(dial)
            allowed(dial) -> "Unsaved number · Will be protected"
            else -> "Not analysed"
        }, 14, sub)
        val sims = listOf("SIM 1 · Jio 5G", "SIM 2 · Airtel")
        Choices(sims, sims[sim - 1], center = true) { sim = sims.indexOf(it) + 1 }
        NumberGrid { if (dial.length < 30) dial += it else notify("Number is full") }
        Split {
            RoundIcon("add", "International prefix", Color.Transparent) {
                dial = if (dial.startsWith("+")) dial.drop(1) else "+$dial"
            }
            Spacer(Modifier.weight(1f))
            Pill("Call", Modifier.widthIn(min = 136.dp).heightIn(min = 56.dp), "call") {
                when {
                    digits(dial).isEmpty() -> notify("Enter a phone number")
                    isEmergency(dial) -> notify("Emergency calls are excluded")
                    else -> { begin(dial, sim); go(Page.Outgoing) }
                }
            }
            Spacer(Modifier.weight(1f))
            RoundIcon("backspace", "Backspace", Color.Transparent) {
                if (dial.isEmpty()) notify("Number is empty") else dial = dial.dropLast(1)
            }
        }
    }
}

@Composable fun NumberGrid(press: (String) -> Unit) {
    val groups = listOf("", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ", "", "+", "")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        "123456789*0#".chunked(3).forEachIndexed { i, keys ->
            Split {
                keys.forEachIndexed { j, key ->
                    Column(Modifier.weight(1f).heightIn(min = 64.dp).clip(round).background(low)
                        .tap { press(key.toString()) }.padding(4.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Label(key.toString(), 24, bold = true, numeric = true)
                        if (groups[3*i+j].isNotEmpty()) Label(groups[3*i+j], 12, sub, true)
                    }
                }
            }
        }
    }
}

@Composable fun Demo.Summary() {
    val entry = selected
    val alert = entry.verdict in listOf("Alert", "Scam")
    val review = entry.verdict == "Review"
    val r = if (alert) Risk.Alert else if (review) Risk.Review else if (entry.verdict in listOf("Safe", "Protected")) Risk.Protected else Risk.Paused
    PageBody {
        val (bg, fg) = r.colors()
        Panel(bg, 16) {
            Split {
                IconMark(r.icon, fg, 22)
                Label(if (alert) "Alert · Possible scam" else entry.verdict, 18, fg, true)
            }
            Label(display(entry.number), 23, fg, true, numeric = entry.number.startsWith("+"))
            Label(entry.info, 14, fg)
            if (alert || review) Label("A warning is not proof of fraud. Never share OTP, PIN, CVV or passwords.", 15, fg)
        }
        if (alert || review) {
            SectionTitle("Timestamped reasons")
            Panel(pad = 16) {
                Reason(Risk.Review, "Account block threat", "00:41")
                if (alert) Reason(Risk.Alert, "Asked for your OTP", "01:35")
            }
            SectionTitle("Short transcript excerpts")
            Panel(pad = 16) {
                Label("Caller · 00:41", 14, primary, true)
                Label("Aapka SBI account aaj block ho jayega, abhi KYC update karna hai.", 15)
                if (alert) {
                    Label("Caller · 01:35", 14, primary, true)
                    Label("Phone par ek 6-digit OTP aaya hoga, jaldi bataiye verify karne ke liye.", 15)
                }
            }
        } else Label("No warning excerpts for this call.", color = sub)
        if (entry.number != hidden && display(entry.number) == entry.number) {
            Panel(pad = 14) {
                Label("Confirm what happened", 17, bold = true)
                @Composable fun Verdict(safe: Boolean, modifier: Modifier) {
                    val result = if (safe) "Safe" else "Scam"
                    Pill(if (safe) "Mark as safe" else "Mark as scam", modifier,
                        if (safe) "check_circle" else "gpp_bad",
                        if (safe) Color(0xff146c2e) else Color(0xffb3261e), Color.White, 14) {
                        if (safe) trust(entry.number)
                        val updated = entry.copy(verdict = result)
                        entries = if (entry in entries) entries.map { if (it == entry) updated else it }
                            else listOf(updated) + entries
                        go(Page.Recents, true)
                        notify(if (safe) "Demo · Added to trusted numbers" else "Demo · Marked as scam")
                    }
                }
                if (large.current) {
                    Verdict(false, Modifier.fillMaxWidth())
                    Verdict(true, Modifier.fillMaxWidth())
                } else Split {
                    Verdict(false, Modifier.weight(1f))
                    Verdict(true, Modifier.weight(1f))
                }
            }
        }
        if (entry.number != hidden && !alert && !review)
            Action("Call back", true, "call") { begin(entry.number, entry.sim); go(Page.Outgoing) }
        Action("Back to Recents", true) { go(Page.Recents, true) }
    }
}

@Composable private fun Reason(risk: Risk, label: String, time: String) {
    val color = if (risk == Risk.Alert) MaterialTheme.colorScheme.error
        else if (dark.current) Color(0xffffb951) else Color(0xff905300)
    Split {
        IconMark(risk.icon, color, 20)
        Label("${risk.title} · $label", 14, mod = Modifier.weight(1f))
        Label(time, 14, sub, numeric = true)
    }
}
