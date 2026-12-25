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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import com.scamcallguard.R

const val STATE = 120
const val ENTER = 250
const val EXIT = 180
val round = RoundedCornerShape(24.dp)
val dark = staticCompositionLocalOf { true }
val motion = compositionLocalOf { true }
val large = compositionLocalOf { false }
val ink @Composable get() = MaterialTheme.colorScheme.onSurface
val sub @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val primary @Composable get() = MaterialTheme.colorScheme.primary
val secondary @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val low @Composable get() = MaterialTheme.colorScheme.surfaceContainerLow
val high @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
val mono = FontFamily(Font(R.font.splinesansmono))
val jakarta = FontFamily(Font(R.font.plusjakartasans))
val icons = FontFamily(Font(R.font.icons))

@Composable fun GuardTheme(night: Boolean, content: @Composable () -> Unit) {
    val palette = if (night) darkColorScheme(
        primary = Color(0xffb9c3ff), onPrimary = Color(0xff202c60),
        secondaryContainer = Color(0xff44485e), onSecondaryContainer = Color(0xffdee1fd),
        surface = Color(0xff131317), onSurface = Color(0xffe4e1e7),
        surfaceContainerLow = Color(0xff1b1b1f), surfaceContainerHigh = Color(0xff2a2a2e),
        surfaceContainer = Color(0xff1f1f23), onSurfaceVariant = Color(0xffc6c5d1),
        outlineVariant = Color(0xff45464f)
    ) else lightColorScheme(
        primary = Color(0xff061449), onPrimary = Color.White,
        secondaryContainer = Color(0xffdee1fd), onSecondaryContainer = Color(0xff161a2e),
        surface = Color(0xfffbf8fe), onSurface = Color(0xff1b1b1f),
        surfaceContainerLow = Color(0xfff5f2f8), surfaceContainerHigh = Color(0xffeae7ec),
        surfaceContainer = Color(0xffefedf2), onSurfaceVariant = Color(0xff45464f),
        outlineVariant = Color(0xffc6c5d1)
    )
    MaterialTheme(colorScheme = palette, typography = Typography(bodyLarge = TextStyle(
        fontFamily = jakarta, fontSize = 16.sp, lineHeight = 24.sp)), content = content)
}

@Composable fun Risk.colors(): Pair<Color, Color> = if (dark.current) when (this) {
    Risk.Protected -> Color(0xff0f5223) to Color(0xffc4eed0)
    Risk.Alert -> Color(0xff8c1d18) to Color(0xfff9dedc)
    Risk.Review, Risk.Wifi, Risk.Switched -> Color(0xff633900) to Color(0xffffdead)
    else -> high to sub
} else when (this) {
    Risk.Protected -> Color(0xffd8f3dc) to Color(0xff0a3d18)
    Risk.Alert -> Color(0xfff9dedc) to Color(0xff601410)
    Risk.Review, Risk.Wifi, Risk.Switched -> Color(0xfffef0d1) to Color(0xff5c3400)
    else -> high to sub
}

@Composable fun Label(value: String, size: Int = 16, color: Color = ink, bold: Boolean = false,
    mod: Modifier = Modifier, center: Boolean = false, numeric: Boolean = false) {
    Text(value, mod, color, fontSize = size.sp, fontFamily = if (numeric) mono else jakarta,
        lineHeight = (size + if (size >= 16) 8 else 6).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        style = TextStyle(fontFeatureSettings = "tnum"))
}
@Composable fun IconMark(name: String, color: Color = primary, size: Int = 24) {
    Text(glyphs.getValue(name), Modifier.clearAndSetSemantics {}, color, fontFamily = icons,
        fontSize = size.sp, lineHeight = size.sp)
}

fun Modifier.tap(description: String? = null, action: () -> Unit) = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && motion.current) .965f else 1f, tween(STATE))
    graphicsLayer { scaleX = scale; scaleY = scale }.semantics { if (description != null) contentDescription = description }
        .clickable(source, ripple(), role = Role.Button, onClick = action)
}

@Composable fun Pill(title: String, mod: Modifier = Modifier, icon: String = "",
    bg: Color = primary, fg: Color = MaterialTheme.colorScheme.onPrimary,
    size: Int = 16, action: () -> Unit) {
    Row(mod.heightIn(min = 48.dp).clip(CircleShape).background(bg).tap(action = action)
        .padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(
            6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        if (icon.isNotEmpty()) IconMark(icon, fg, 19)
        Label(title, size, fg, true, center = true)
    }
}

@Composable fun Action(title: String, alt: Boolean = false, icon: String = "", action: () -> Unit) {
    Pill(title, Modifier.fillMaxWidth(), icon, if (alt) secondary else primary,
        if (alt) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
        action = action)
}

@Composable fun RoundIcon(icon: String, description: String, bg: Color = high, fg: Color = ink,
    size: Int = 48, action: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg).tap(description, action),
        contentAlignment = Alignment.Center) { IconMark(icon, fg, if (size >= 64) 30 else 22) }
}

@Composable fun Panel(bg: Color = low, pad: Int = 0, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(round).background(bg).padding(pad.dp),
        verticalArrangement = Arrangement.spacedBy(if (pad == 0) 0.dp else 10.dp), content = content)
}

@Composable fun Line(title: String, detail: String = "", icon: String = "", tail: String = "",
    checked: Boolean? = null, compact: Boolean = false, click: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 52.dp else 56.dp).then(if (click == null) Modifier else Modifier.tap(action = click))
        .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != "") IconMark(icon)
        Column(Modifier.weight(1f)) {
            Label(title, 17, bold = true)
            if (detail != "") Label(detail, 14, sub)
        }
        if (checked != null) Switch(checked, null)
        else if (tail != "") IconMark(tail)
    }
}

@Composable fun Choices(items: List<String>, selected: String, center: Boolean = false, onSelect: (String) -> Unit) {
    Row(Modifier.then(if (center) Modifier else Modifier.fillMaxWidth()).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { name ->
            val on = selected == name
            Pill(name, bg = if (on) primary else high,
                fg = if (on) MaterialTheme.colorScheme.onPrimary else ink, size = 14) { onSelect(name) }
        }
    }
}
@Composable fun Options(items: List<Pair<String, String>>, selected: String?, choose: (String) -> Unit) {
    Panel {
        items.forEachIndexed { i, (label, info) ->
            if (i > 0) HorizontalDivider()
            Row(Modifier.fillMaxWidth().background(if (selected == label) secondary else low)
                .tap { choose(label) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { Label(label, 17, bold = true); Label(info, 14, sub) }
                RadioButton(selected == label, null)
            }
        }
    }
}

@Composable fun Field(value: String, title: String, numeric: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Label(title, 14, sub) },
        textStyle = TextStyle(fontFamily = if (numeric) mono else jakarta, color = ink, fontSize = 16.sp),
        singleLine = true, shape = RoundedCornerShape(12.dp))
}

@Composable fun Banner(risk: Risk, title: String = risk.title, detail: String = risk.detail,
    action: (() -> Unit)? = null) {
    val (bg, fg) = risk.colors()
    val duration = if (risk == Risk.Alert || !motion.current) 0 else STATE
    val fill by animateColorAsState(bg, tween(duration))
    val tint by animateColorAsState(fg, tween(duration))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(fill)
        .then(if (action == null) Modifier else Modifier.tap(action = action)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Crossfade(risk.icon, animationSpec = tween(duration)) { IconMark(it, tint, 26) }
        Column { Label(title, 18, tint, true); if (detail.isNotEmpty()) Label(detail, 14, tint) }
    }
}

@Composable fun Reveal(index: Int = 0, scale: Boolean = false, content: @Composable () -> Unit) {
    val enabled = motion.current
    var visible by remember { mutableStateOf(!enabled) }
    LaunchedEffect(enabled) { if (enabled) delay(index * 40L); visible = true }
    AnimatedVisibility(visible, enter = fadeIn(tween(ENTER)) + if (scale) scaleIn(tween(ENTER), .94f)
        else slideInVertically(tween(ENTER)) { it / 4 }) { content() }
}

@Composable fun Ring(icon: String, bg: Color, fg: Color, breathe: Boolean = true, once: Boolean = false) {
    val enabled = motion.current && breathe
    val pulse = when {
        !enabled -> remember { mutableFloatStateOf(1f) }
        once -> {
            val value = remember { Animatable(1f) }
            LaunchedEffect(Unit) {
                value.animateTo(1.08f, tween(STATE))
                value.animateTo(1f, tween(EXIT))
            }
            value.asState()
        }
        else -> rememberInfiniteTransition(label = "Breathing ring")
            .animateFloat(1f, 1.16f, infiniteRepeatable(tween(1200), RepeatMode.Reverse),
                label = "Listening")
    }
    val splash = icon == "brand"
    Box(Modifier.size(if (splash) 184.dp else 128.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(if (splash) 152.dp else 110.dp)
            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
            .then(if (splash) Modifier.border(1.5.dp, primary, CircleShape)
            else Modifier.background(bg.copy(alpha = .18f), CircleShape)))
        if (splash) Box(Modifier.size(128.dp).background(bg.copy(alpha = .4f), CircleShape))
        Box(Modifier.size(if (once) 96.dp else 80.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
            if (splash) IconMark("verified_user", fg, 42) else IconMark(icon, fg, 40)
        }
    }
}

@Composable fun Split(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable fun PageBody(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = height)
            .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}
@Composable fun Heading(title: String, info: String = "") {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label(title, 26, bold = true)
        if (info.isNotEmpty()) Label(info, 16, sub)
    }
}

@Composable fun Badge(text: String, risk: Risk? = null, symbol: String? = risk?.icon, click: (() -> Unit)? = null) {
    val (fill, tint) = risk?.colors() ?: (high to ink)
    Row(Modifier.clip(CircleShape).background(fill)
        .then(if (click != null) Modifier.heightIn(min = 48.dp).tap(action = click) else Modifier)
        .padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        if (symbol != null) IconMark(symbol, tint, 18)
        Label(text, 14, tint, true, center = true)
    }
}

@Composable fun SectionTitle(text: String) {
    Label(text, 18, bold = true, mod = Modifier.fillMaxWidth())
}

@Composable fun PhoneLabel(text: String, size: Int = 18, color: Color = ink) {
    Label(text, size, color, true, numeric = true, center = true)
}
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

val tabs = listOf(Page.Keypad, Page.Recents, Page.Contacts, Page.Settings)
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

@Composable fun Navigation(rail: Boolean, page: Page, select: (Page) -> Unit) {
    val items = @Composable { dest: Page ->
        val active = page == dest
        val icon = listOf("dialpad", "history", "contacts", "settings")[tabs.indexOf(dest)]
        Column(Modifier.widthIn(min = 64.dp).clip(round).tap { select(dest) }.padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.width(64.dp).height(32.dp).background(if (active) secondary else Color.Transparent,
                CircleShape), contentAlignment = Alignment.Center) { IconMark(icon, if (active) primary else sub, 22) }
            Label(dest.title, 12, if (active) primary else sub, true)
        }
    }
    val bg = MaterialTheme.colorScheme.surfaceContainer
    if (rail) Column(Modifier.fillMaxHeight().background(bg).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) { tabs.forEach { items(it) } }
    else Row(Modifier.fillMaxWidth().background(bg).then(if (large.current)
        Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.SpaceEvenly) { tabs.forEach { items(it) } }
}
