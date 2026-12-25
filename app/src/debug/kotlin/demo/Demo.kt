package demo

import androidx.compose.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow

enum class Page(val title: String) {
    Splash("Splash"), Welcome("Welcome and consent"), Role("Default phone"), Permissions("Permissions"),
    Battery("Battery and Autostart"), Voice("Voice self-test"), Pair("Pair Clean capture"),
    Family("Trusted family contact"), Keypad("Keypad"), Recents("Recents"), Contacts("Contacts"),
    Summary("Call summary"), Incoming("Incoming call"), Outgoing("Outgoing call"),
    Live("In-call"), Second("Second incoming call"), Status("Protection states"), Alert("Full-screen Alert"),
    Payment("Payment warning"), Notifications("Notifications & SMS"), Settings("Settings"),
    Trusted("Trusted numbers"), Audio("Audio method"), Upi("UPI-safe mode"), Speech("Speech engine"),
    Judge("AI judge"), Apps("Family & payment apps"), Privacy("Transcripts & data"), About("About"),
    Debug("Debug & evaluation"), Picker("Contact picker"), Evaluation("Evaluation")
}

enum class ViewState(val label: String) {
    Normal("Default"), Loading("Loading"), Empty("Empty"), Error("Error"),
    Denied("Permission denied"), Success("Success")
}

enum class Risk(val title: String, val icon: String, val detail: String) {
    Protected("Protected", "verified_user", "Listening on-device. No scam signs so far."),
    Review("Review", "warning", "Suspicious — stay alert. Do not share OTP, PIN, card or bank details."),
    Alert("Alert", "gpp_bad", "Caller asked for your bank OTP."),
    Paused("Not protected", "shield", "Protection paused. Tap Resume to listen again."),
    Wifi("Needs Wi-Fi", "wifi_off", "Clean capture needs Wi-Fi to re-arm after restart."),
    Switched("Method switched", "swap_horiz", "Clean capture disconnected. Speaker protection is active.")
}

data class Person(val name: String, val number: String) {
    val initials get() = name.split(" ").take(2).joinToString("") { it.take(1) }
}
val contacts = listOf(
    Person("Ananya Mehta", "+91 98450 22190"), Person("Dr. Kulkarni Clinic", "+91 22 2640 8812"),
    Person("Priya Nair", "+91 99001 55320"), Person("Rohan Verma (Son)", "+91 98201 44512")
)
const val unknown = "+91 98112 73045"
const val hidden = "Private number"
const val emergency = "Emergency call"
val tabs = listOf(Page.Keypad, Page.Recents, Page.Contacts, Page.Settings)
val payApps = listOf("Google Pay", "PhonePe", "Paytm", "BHIM UPI", "YONO SBI")
val methods = listOf("Clean capture", "Your voice", "Speaker protection")
val permissions = listOf("Contacts", "Phone", "Call log", "Notifications", "Microphone", "Usage access", "Full-screen alerts")

data class Entry(val number: String, val info: String, val verdict: String, val sim: Int = 1)
fun samples() = listOf(
    Entry(unknown, "Today, 10:42 AM · 02:14 · SIM 1", "Alert"),
    Entry("+91 70458 19203", "Yesterday, 4:15 PM · 01:08 · SIM 2", "Review", 2),
    Entry(hidden, "Yesterday, 1:05 PM · SIM 1", "Missed"),
    Entry(contacts.last().number, "23 Dec, 8:20 PM · 05:40 · Saved", "Saved")
)

fun digits(text: String) = text.filter(Char::isDigit).removePrefix("91").takeIf {
    it.length == 10
} ?: text.filter(Char::isDigit)

fun isEmergency(number: String) = number == emergency ||
    digits(number) in setOf("112", "100", "101", "102", "108")

fun display(number: String) = contacts.find { digits(it.number) == digits(number) }?.name ?: number

class Demo : androidx.lifecycle.ViewModel() {
    var replaying = false
    val theme = MutableStateFlow("System")
    var page by mutableStateOf(Page.Splash)
    var state by mutableStateOf(ViewState.Normal)
    var dialog by mutableStateOf("")
    var reversing by mutableStateOf(false)
    var notice by mutableStateOf("")
    var undo by mutableStateOf<(() -> Unit)?>(null)
    private val history = mutableListOf<Page>()
    var consent by mutableStateOf(true)
    var lite by mutableStateOf(false)
    var unsaved by mutableStateOf(true)
    var protectHidden by mutableStateOf(true)
    var grants by mutableStateOf(setOf<String>())
    var audio by mutableStateOf<String?>(null)
    var speech by mutableStateOf<String?>(null)
    var upi by mutableStateOf<String?>(null)
    var judge by mutableStateOf("Off")
    var retention by mutableStateOf("After 7 days")
    var family by mutableStateOf<Person?>(null)
    var pickerForTrust by mutableStateOf(false)
    var sms by mutableStateOf(false)
    var payments by mutableStateOf(payApps.toSet())
    var customApps by mutableStateOf(listOf<String>())
    var trusted by mutableStateOf(listOf("1800 11 2211", "+91 22 6160 6161"))
    var entries by mutableStateOf(samples())
    var selected by mutableStateOf(entries.first())
    var recording by mutableStateOf(false)
    var truth by mutableStateOf("Scam")
    var notes by mutableStateOf("Hindi KYC + OTP")
    var paired by mutableStateOf(false)
    var tested by mutableStateOf(false)
    var downloaded by mutableStateOf(false)

    var number by mutableStateOf(unknown)
    var sim by mutableIntStateOf(1)
    var risk by mutableStateOf(Risk.Protected)
    var speaker by mutableStateOf(false)
    var mute by mutableStateOf(false)
    var hold by mutableStateOf(false)
    var waiting by mutableStateOf<String?>(null)
    var tone by mutableStateOf("")
    var elapsed by mutableIntStateOf(42)
    var dial by mutableStateOf("")
    val eligible get() = allowed(number)
    fun allowed(value: String): Boolean {
        if (!consent || isEmergency(value)) return false
        if (value == hidden) return protectHidden
        if (digits(value).isEmpty() || display(value) != value) return false
        return unsaved && trusted.none { digits(it) == digits(value) }
    }
    fun notify(text: String, action: (() -> Unit)? = null) {
        notice = text
        undo = action
    }
    fun go(next: Page, reset: Boolean = false) {
        if (reset) history.clear()
        else if (next != page) history.add(page)
        reversing = false
        dialog = ""
        state = ViewState.Normal
        page = next
    }
    fun back() {
        if (dialog.isNotEmpty()) { dialog = ""; return }
        reversing = true
        state = ViewState.Normal
        page = history.removeLastOrNull() ?: Page.Recents
    }
    fun begin(value: String = unknown, card: Int = 1) {
        number = value
        sim = card
        elapsed = 42
        mute = false
        speaker = false
        hold = false
        waiting = null
        tone = ""
        risk = Risk.Protected
    }
    fun preview(next: Page) {
        if (next in listOf(Page.Live, Page.Incoming, Page.Outgoing, Page.Second, Page.Status,
                Page.Payment, Page.Alert, Page.Notifications)) begin()
        if (next == Page.Alert) risk = Risk.Alert
        if (next == Page.Picker) pickerForTrust = false
        if (next == Page.Summary) selected = samples().first()
        go(next, true)
    }
    fun finish(missed: Boolean = false) {
        if (waiting != null) {
            val other = waiting!!
            begin(other, 3 - sim)
            go(Page.Live, true)
            return
        }
        val verdict = when {
            missed -> "Missed"
            !eligible -> "Skipped"
            else -> risk.title
        }
        selected = Entry(number, "Just now · SIM $sim", verdict, sim)
        entries = listOf(selected) + entries
        go(if (missed || !eligible) Page.Recents else Page.Summary, true)
    }
    fun trust(value: String) {
        if (trusted.none { digits(it) == digits(value) }) trusted = trusted + value
    }
    fun clear() {
        theme.value = "System"
        pickerForTrust = false
        entries = emptyList()
        trusted = emptyList()
        family = null
        sms = false
        notes = ""
        truth = "Unknown"
        grants = emptySet()
        judge = "Off"
        audio = null
        speech = null
        upi = null
        recording = false
        paired = false
        tested = false
        downloaded = false
        customApps = emptyList()
        payments = payApps.toSet()
        consent = false
        unsaved = true
        protectHidden = true
        lite = false
        dial = ""
        retention = "After 7 days"
        begin()
        go(Page.Recents, true)
        notify("Demo data deleted")
    }
}
