package demo

import android.content.Intent
import android.os.Bundle
import android.telecom.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import phone.*

import android.Manifest.permission.*
import android.app.NotificationManager
import android.app.role.RoleManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.lazy.*
import androidx.datastore.preferences.core.*
import com.scamcallguard.BuildConfig
import android.provider.CallLog.Calls

private const val full = RoleManager.ROLE_DIALER
private const val lite = RoleManager.ROLE_CALL_SCREENING
private const val inactive = "Audio is optional. Scam detection is unavailable."

class PhoneActivity : ComponentActivity() {
    private var revision by mutableIntStateOf(0)
    private var dialIntent by mutableStateOf<Intent?>(null)
    override fun onResume() { super.onResume(); revision++ }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_DIAL) dialIntent = intent
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && intent.action == Intent.ACTION_DIAL) dialIntent = intent
        setContent {
            var failed by remember { mutableStateOf(false) }
            val data = remember { settings.data.catch { failed = true } }
            val prefs by data.collectAsState(null)
            PhoneTheme(prefs?.get(Keys.theme) ?: "System") {
                when {
                    failed -> Label("Settings unavailable. Reopen the app or restore your previous phone app.")
                    prefs == null -> CircularProgressIndicator()
                    else -> Home(prefs!!,revision)
                }
            }
        }
    }

    private fun message(text: String) {
        android.util.Log.i("Phone",text)
        android.widget.Toast.makeText(this,text,android.widget.Toast.LENGTH_LONG).show()
    }
    private fun launch(i: Intent) {
        runCatching { startActivity(i) }.onFailure { message("This screen is unavailable on this phone.") }
    }
    @Composable private fun Home(p: Preferences, version: Int) {
        var page by rememberSaveable { mutableStateOf(if (p[Keys.setup] == true) Page.Recents else Page.Welcome) }
        var dial by rememberSaveable { mutableStateOf("") }
        var picker by rememberSaveable { mutableStateOf(Page.Settings) }
        var pending by rememberSaveable { mutableStateOf("") }
        val scope = rememberCoroutineScope()
        fun update(change: (MutablePreferences) -> Unit) {
            scope.launch {
                try { settings.edit { change(it) } } catch (_: java.io.IOException) { message("Settings could not be saved.") }
            }
        }
        LaunchedEffect(dialIntent) {
            dialIntent?.let {
                dial = if (it.data?.scheme == "tel") it.data?.schemeSpecificPart.orEmpty() else ""
                page = Page.Keypad
                dialIntent = null
            }
        }
        val lines by Session.lines.collectAsState()
        val dialer = remember(version) { holds(full) }
        val screening = remember(version) { holds(lite) }
        val mode = if (dialer) "Full · Default phone" else if (screening) "Lite · Call screening" else "No phone role"
        val roles = getSystemService(RoleManager::class.java)!!
        val notification = getSystemService(NotificationManager::class.java)!!
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:" + packageName))
        val permissions = buildMap {
            if (Build.VERSION.SDK_INT >= 33) put(POST_NOTIFICATIONS,"Notifications for incoming calls")
            put(READ_PHONE_STATE,"Phone state for SIMs and Lite mode")
            put(READ_CONTACTS,"Contacts to identify saved callers")
            put(CALL_PHONE,"Phone access to place calls")
            if (dialer) put(READ_CALL_LOG,"Call history for Recents")
        }
        var requested by rememberSaveable { mutableStateOf("") }
        val permission = rememberLauncherForActivityResult(RequestPermission()) {
            revision++
            if (!it) message("Permission denied. Open App settings to allow access.")
        }
        fun ask(key: String) {
            if (requested == key && !shouldShowRequestPermissionRationale(key)) launch(details)
            else { requested = key; permission.launch(key) }
        }
        fun next() { revision++; page = Page.Permissions }
        val requestLite = rememberLauncherForActivityResult(StartActivityForResult()) { next() }
        fun liteMode() {
            if (holds(full)) launch(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            else if (holds(lite)) next()
            else if (roles.isRoleAvailable(lite)) requestLite.launch(roles.createRequestRoleIntent(lite))
            else { message("Call screening unavailable."); next() }
        }
        val requestFull = rememberLauncherForActivityResult(StartActivityForResult()) {
            if (holds(full)) next() else liteMode()
        }
        fun back() {
            page = when(page) {
                Page.Picker -> picker
                Page.Pair -> Page.Voice
                Page.Speech -> Page.Settings
                Page.Voice,Page.Trusted,Page.Permissions,Page.Role,Page.Family -> if (p[Keys.setup] == true) Page.Settings else Page.Welcome
                else -> Page.Recents
            }
        }
        BackHandler(page != Page.Recents && page != Page.Welcome) { back() }
        val accounts = remember(version) { accounts() }
        val labels = accounts.mapIndexed { i, handle -> "SIM " + (i+1) + " · " + simName(handle) }
        var selected by remember(accounts) { mutableIntStateOf(0) }
        fun call(number: String, sim: Int? = null) {
            if (number.none(Char::isDigit)) { message("Enter a phone number."); return }
            val emergency = emergency(number)
            if (emergency != false && !holds(full)) {
                launch(Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",number,null)).setPackage(telecom.defaultDialerPackage))
            } else if (!allowed(CALL_PHONE)) {
                dial = number
                page = Page.Keypad
                message("Allow Phone access, then tap Call.")
            } else if (emergency == false && accounts.size > 1 && sim == null) pending = number
            else runCatching { place(number,if (emergency == false) sim?.let { accounts.getOrNull(it) } else null) }
                .onFailure { message("Unable to place call. Check phone access and SIM.") }
        }
        if (pending.isNotEmpty()) AlertDialog(onDismissRequest = { pending = "" },
            title = { Label("Choose SIM",20,bold=true) }, text = {
                Column { labels.forEachIndexed { i,label -> Line(label,pending,"call") { call(pending,i);pending="" } } }
            },confirmButton = { TextButton({pending=""}) { Label("Cancel") } })
        fun theme(value: String) = update { it[Keys.theme] = value }
        fun trust(number: String) {
            if (number.none(Char::isDigit)) message("Enter a number.")
            else update { it[Keys.trusted] = it[Keys.trusted].orEmpty() + number }
        }
        fun pick(from: Page) { picker = from; page = Page.Picker }
        @Composable fun permissionRow(key: String) {
            val granted = allowed(key)
            Line(permissions[key] ?: "Contacts",if (granted) "Allowed" else "Access missing · Tap to allow",
                if (granted) "check_circle" else "warning") { if (granted) launch(details) else ask(key) }
        }
        @Composable fun access() {
            Panel { permissions.keys.forEach { permissionRow(it) } }
            if (!notification.areNotificationsEnabled()) Action("Open notification settings",true) {
                launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
            }
            if (dialer && Build.VERSION.SDK_INT >= 34 && !notification.canUseFullScreenIntent())
                Action("Allow lock-screen calls",true) {
                    launch(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,details.data))
                }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 720.dp
            Row {
                if (wide && page in tabs) Navigation(true,page) { page = it }
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Row(Modifier.widthIn(max=620.dp).fillMaxWidth().padding(12.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        if (page !in tabs && page != Page.Welcome) RoundIcon("arrow_back","Back",Color.Transparent) { back() }
                        Label(if (page == Page.Welcome) "Scam Call Guard" else page.title,
                            if (page in tabs) 24 else 18,bold=true,mod=Modifier.weight(1f))
                        if (page in tabs && !large.current) {
                            val night = dark.current
                            RoundIcon(if (night) "light_mode" else "dark_mode","Switch theme",Color.Transparent) {
                                theme(if (night) "Light" else "Dark")
                            }
                        }
                        if (BuildConfig.DEBUG) Pill("Demo",icon="grid_view",bg=high,fg=ink,size=14) {
                            launch(Intent().setClassName(this@PhoneActivity,"demo.MainActivity"))
                        }
                    }
                    if (lines.foreground() != null) Action("Return to call",true,"call") { launch(Session.screen(this@PhoneActivity)) }
                    AnimatedContent(page,Modifier.widthIn(max=620.dp).weight(1f),transitionSpec = {
                        (fadeIn(tween(ENTER))+slideInHorizontally(tween(ENTER)){it/6}) togetherWith
                            (fadeOut(tween(EXIT))+slideOutHorizontally(tween(EXIT)){-it/6})
                    }) { dest ->
                        when (dest) {
                            Page.Contacts,Page.Picker,Page.Recents -> {
                                val key = if (dest == Page.Recents) READ_CALL_LOG else READ_CONTACTS
                                if (dest == Page.Recents && !dialer) PageBody {
                                    Banner(Risk.Paused,mode,inactive) { page = Page.Settings }
                                    Label("Your phone app keeps your call history.")
                                    Action("Choose phone role") { page = Page.Role }
                                } else if (!allowed(key)) PageBody { permissionRow(key) }
                                else Directory(dest,version,{ page = Page.Settings }) { record ->
                                    if (dest != Page.Picker) call(record.number)
                                    else {
                                        if (picker == Page.Trusted) trust(record.number)
                                        else update { it[Keys.family] = record.number }
                                        page = picker
                                    }
                                }
                            }
                            else -> PageBody {
                                when(dest) {
                                    Page.Keypad -> {
                                        Spacer(Modifier.weight(1f))
                                        Label(dial.ifEmpty { "Enter number" },28,bold=true,center=true,numeric=true)
                                        if (!allowed(CALL_PHONE)) permissionRow(CALL_PHONE)
                                        if (!allowed(READ_PHONE_STATE)) permissionRow(READ_PHONE_STATE)
                                        if (labels.isNotEmpty()) Choices(labels,labels[selected],true) { selected = labels.indexOf(it) }
                                        NumberGrid { dial += it }
                                        Split {
                                            RoundIcon("add","International prefix",Color.Transparent) {
                                                dial = if (dial.startsWith("+")) dial.drop(1) else "+" + dial
                                            }
                                            Pill("Call",Modifier.weight(1f).heightIn(min=56.dp),"call") { call(dial,selected) }
                                            RoundIcon("backspace","Backspace",Color.Transparent) { dial = dial.dropLast(1) }
                                        }
                                    }

                                    Page.Welcome -> {
                                        Ring("shield",secondary,ink)
                                        Heading("Scam Call Guard","Research prototype · " + inactive)
                                        Panel(pad=16) {
                                            Label("Use this app for calls, or keep your phone app in Lite mode.")
                                            Label("Contacts and call history stay on this phone. Audio is off until you opt in. Warnings are not proof of fraud.")
                                            Label("Change your phone app at any time in Android’s Default apps settings.")
                                        }
                                        Action("Agree and continue") { page = Page.Role }
                                        Action("Keypad only",true) { page = Page.Keypad }
                                    }
                                    Page.Role -> {
                                        Ring("call",secondary,ink,false)
                                        Heading(mode,inactive)
                                        Label("Full mode handles calls. If declined, Android may offer Lite screening instead.")
                                        Action("Set as default phone") {
                                            if (holds(full)) next()
                                            else if (roles.isRoleAvailable(full)) requestFull.launch(roles.createRequestRoleIntent(full))
                                            else liteMode()
                                        }
                                        if (dialer) Label("To use Lite, first restore your previous phone app, then return here.")
                                        Action(if (dialer) "Change default apps" else "Use Lite mode",true) { liteMode() }
                                        Action("Continue with current roles",true) { next() }
                                    }
                                    Page.Permissions -> {
                                        Label(mode)
                                        access()
                                        Action("Continue") { page = if (dialer) Page.Voice else Page.Family }
                                    }
                                    Page.Voice, Page.Pair -> AudioSetup(dest,p,version,::ask,::launch,{page=it},::update)
                                    Page.Speech -> SpeechSetup(p,::update)
                                    Page.Family -> {
                                        Heading("Optional family contact","Stored locally. SMS alerts are unavailable.")
                                        Label(p[Keys.family] ?: "No contact selected")
                                        Action("Choose contact",true) { pick(Page.Family) }
                                        if (p[Keys.family] != null) Action("Remove contact",true) { update { it.remove(Keys.family) } }
                                        Action("Finish") {
                                            update { it[Keys.setup] = true }
                                            page = if (dialer) Page.Recents else Page.Settings
                                        }
                                    }
                                    Page.Settings -> {
                                        Banner(Risk.Paused,"Not protected",inactive)
                                        Panel {
                                            Line(mode,"Choose Full or Lite","call","chevron_right") { page = Page.Role }
                                            Line("Voice self-test","Capture methods and pairing","mic","chevron_right") { page = Page.Voice }
                                            Line("Speech engine",speech.SpeechMode.entries.find { it.name == p[AudioKeys.speech] }?.label ?: "Off","mic","chevron_right") { page = Page.Speech }
                                            Line("Permissions","Review phone access","settings","chevron_right") { page = Page.Permissions }
                                            Line("Android default apps","Restore your previous phone app","call") {
                                                launch(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                                            }
                                        }
                                        SectionTitle("Eligibility only · No analysis")
                                        Panel {
                                            listOf(Keys.enabled to "Enable eligibility checks", Keys.unsaved to "Unsaved numbers",
                                                Keys.hidden to "Hidden numbers").forEach { (key,title) ->
                                                Line(title,checked=p[key] != false) { update { it[key] = it[key] == false } }
                                            }
                                            Line("Trusted numbers","Never analysed","shield","chevron_right") { page = Page.Trusted }
                                            Line("Family contact",p[Keys.family] ?: "Optional","contacts","chevron_right") { page = Page.Family }
                                        }
                                        Label("Live transcripts are not written to disk.",14,sub)
                                        SectionTitle("Theme")
                                        Choices(listOf("System","Light","Dark"),p[Keys.theme] ?: "System") { theme(it) }
                                        Label("Research prototype. Rules only with speech enabled.",14,sub)
                                    }
                                    Page.Trusted -> {
                                        var number by rememberSaveable { mutableStateOf("") }
                                        Field(number,"Phone number",true) { number = it }
                                        Action("Add number") { trust(number); number = "" }
                                        Action("Choose contact",true) { pick(Page.Trusted) }
                                        if (p[Keys.trusted].isNullOrEmpty()) Label("No trusted numbers yet")
                                        p[Keys.trusted].orEmpty().forEach { value ->
                                            Line(value,"Remove","delete") { update { it[Keys.trusted] = it[Keys.trusted].orEmpty() - value } }
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    if (!wide && page in tabs) Navigation(false,page) { page = it }
                }
            }
        }
    }

    @Composable private fun Directory(dest: Page, version: Int, settingsPage: () -> Unit, select: (Record) -> Unit) {
        val history = dest == Page.Recents
        var refresh by remember { mutableIntStateOf(0) }
        var list by remember(dest) { mutableStateOf<List<Record>?>(null) }
        var failed by remember(dest) { mutableStateOf(false) }
        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable { mutableStateOf("All") }
        DisposableEffect(dest,version) {
            val observer = object : android.database.ContentObserver(android.os.Handler(mainLooper)) {
                override fun onChange(selfChange: Boolean) { refresh++ }
            }
            val uri = if (history) Calls.CONTENT_URI else android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            runCatching { contentResolver.registerContentObserver(uri,true,observer) }
                .onFailure { message("Automatic refresh unavailable. Reopen the list to refresh.") }
            onDispose { contentResolver.unregisterContentObserver(observer) }
        }
        LaunchedEffect(dest,version,refresh) {
            failed = false
            try { list = withContext(Dispatchers.IO) { records(history) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true; list = null; message("Could not load phone data.") }
        }
        val rows = remember(list,query,filter) {
            list.orEmpty().filter {
                if (history) filter == "All" || it.type == Calls.MISSED_TYPE
                else it.name.orEmpty().contains(query,true) || (query.any(Char::isDigit) &&
                    it.number.filter(Char::isDigit).contains(query.filter(Char::isDigit)))
            }
        }
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp)) {
            item {
                Column(verticalArrangement=Arrangement.spacedBy(14.dp),modifier=Modifier.padding(bottom=14.dp)) {
                    if (history) {
                        val hour = java.time.LocalTime.now().hour
                        Reveal { Label(when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" },18,bold=true) }
                        Reveal(scale=true) { Banner(Risk.Paused,"Not protected",inactive,settingsPage) }
                        Choices(listOf("All","Missed"),filter) { filter=it }
                    } else {
                        Field(query,"Search name or number") { query=it }
                        Label(if (dest == Page.Picker) "Choose a contact" else "Saved contacts are never analysed.",14,sub)
                    }
                    when {
                        failed -> Action("Could not load · Retry") { refresh++ }
                        list == null -> CircularProgressIndicator()
                        rows.isEmpty() -> Label(if (history) "No recent calls" else "No matching contacts")
                    }
                }
            }
            itemsIndexed(rows) { i,record ->
                Box(Modifier.fillMaxWidth().heightIn(min = 68.dp)) {
                  Reveal(i.coerceAtMost(6)) {
                    Column(Modifier.background(low)) {
                        val missed = record.type == Calls.MISSED_TYPE
                        val type = when (record.type) {
                            Calls.MISSED_TYPE -> "Missed"
                            Calls.OUTGOING_TYPE -> "Outgoing"
                            Calls.REJECTED_TYPE -> "Declined"
                            Calls.BLOCKED_TYPE -> "Blocked"
                            Calls.INCOMING_TYPE -> "Incoming"
                            else -> "Call"
                        }
                        Row(Modifier.fillMaxWidth().tap {
                            if (record.number.isEmpty()) message("No callback number available.") else select(record)
                        }.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            if (history) IconMark(if (missed) "call_missed" else if (record.type == Calls.OUTGOING_TYPE)
                                "call_made" else "call_received",if (missed) MaterialTheme.colorScheme.error else primary,20)
                            else Box(Modifier.size(44.dp).background(secondary,CircleShape),contentAlignment=Alignment.Center) {
                                Label(record.name.orEmpty().split(" ").take(2).joinToString("") { it.take(1) },14,bold=true)
                            }
                            Column(Modifier.weight(1f)) {
                                Label(record.name ?: record.number.ifEmpty { "Hidden number" },17,bold=true)
                                Label(if (history) type + " · " + android.text.format.DateUtils.formatDateTime(this@PhoneActivity,
                                    record.date,android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_SHOW_TIME)
                                    else record.number,14,sub)
                            }
                            if (record.number.isNotEmpty()) IconMark(if (dest == Page.Picker) "chevron_right" else "call",ink,20)
                        }
                        HorizontalDivider()
                    }
                  }
                }
            }
        }
    }
}
