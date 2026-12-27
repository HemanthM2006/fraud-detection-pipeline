package demo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.flow.*
import phone.Session
import speech.TranscriptLine

internal data class ReviewEntry(val line: TranscriptLine, val delay: Long, val suggestion: String?,
                                val retried: Boolean, val possibleTerm: String?)

internal class DebugReview(val id: String, override val checkKeywords: Boolean,
                           override val fastTrial: Boolean) : ReviewSink {
    val entries = MutableStateFlow<List<ReviewEntry>>(emptyList())
    val finished = MutableStateFlow(false)
    val interrupted = MutableStateFlow(false)
    override fun add(line: TranscriptLine, delay: Long, suggestion: String?, retried: Boolean, possibleTerm: String?) {
        if (line.isFinal) entries.update { it + ReviewEntry(line,delay,suggestion,retried,possibleTerm) }
    }
    override fun finish() { finished.value = true }
    override fun gap() { interrupted.value = true }
}

// Process memory only. Discard on the next call, manual clear or process death.
internal object CallReview {
    val enabled = MutableStateFlow(false)
    val keywords = MutableStateFlow(false)
    val fastTrial = MutableStateFlow(false)
    val latest = MutableStateFlow<DebugReview?>(null)
    @Synchronized fun start(id: String): ReviewSink? {
        if (!enabled.value) return null
        return DebugReview(id,keywords.value && !fastTrial.value,fastTrial.value).also { latest.value = it }
    }
    @Synchronized fun clear() { latest.value = null }
    @Synchronized fun otherCall(id: String) {
        if (latest.value?.id != id) clear()
    }
}

@Composable internal fun ReviewSettings() {
    val enabled by CallReview.enabled.collectAsState()
    val review by CallReview.latest.collectAsState()
    val lines by Session.lines.collectAsState()
    var show by remember(review) { mutableStateOf(false) }
    if (lines.any { !it.finished }) {
        Label("Finish the call to manage transcript review.",14,sub)
        return
    }
    Line("After-call review · Debug","Keep the latest call’s final lines in memory until you clear them, another call starts or the app process exits. Ask both people first.",checked=enabled) {
        val next = !enabled
        CallReview.enabled.value = next
        if (!next) {
            CallReview.keywords.value = false
            CallReview.fastTrial.value = false
            CallReview.clear()
        }
    }
    if (enabled) {
        val keywords by CallReview.keywords.collectAsState()
        val fast by CallReview.fastTrial.collectAsState()
        Line("Fast offline trial · Debug","One pass with shorter padding. May change recognition and rule matches. Turns off financial retries.",checked=fast) {
            val next = !fast
            if (next) CallReview.keywords.value = false
            CallReview.fastTrial.value = next
        }
        Line("Check financial terms · Debug","Live speech uses the original words. Offline suggestions appear only in review and may delay later lines.",checked=keywords) {
            val next = !keywords
            if (next) CallReview.fastTrial.value = false
            CallReview.keywords.value = next
        }
    }
    val data = review ?: return
    val entries by data.entries.collectAsState()
    val finished by data.finished.collectAsState()
    val interrupted by data.interrupted.collectAsState()
    val count = if (entries.size == 1) "1 line" else "${entries.size} lines"
    Action("Review last call · $count",true) { show = true }
    if (show) Dialog(onDismissRequest={show=false},
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn)) {
        Surface(shape=round) {
            Column(Modifier.fillMaxWidth().heightIn(max=630.dp).padding(18.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Label(if (data.fastTrial) "Last call · Fast trial" else "Last call · Debug",20,bold=true)
                Label(if (finished) "$count · Memory only" else "Finishing queued speech…",14,sub)
                if (interrupted) Label("Audio or transcription interrupted. Some words may be missing.",14,MaterialTheme.colorScheme.error)
                if (finished && entries.isEmpty()) Label("No speech returned.")
                LazyColumn(Modifier.weight(1f,fill=false)) {
                    itemsIndexed(entries.sortedBy { it.line.startMs }) { i,entry ->
                        val line = entry.line
                        Label("#${i+1} · ${line.speaker} · ${line.startMs/1000.0}–${line.endMs/1000.0} s",13,primary,true)
                        Label(line.text)
                        if (entry.suggestion != null) Label("Suggested · ${entry.suggestion}",14,primary,true)
                        else if (entry.possibleTerm != null) Label("Possible ${entry.possibleTerm} · English retry only",14,primary,true)
                        else if (entry.retried) Label("Rechecked · No change",13,sub)
                        Label("Review ready in ${entry.delay} ms",13,sub)
                        HorizontalDivider(Modifier.padding(vertical=10.dp))
                    }
                }
                Split {
                    TextButton(onClick={ CallReview.clear(); show=false }) { Label("Clear",color=MaterialTheme.colorScheme.error) }
                    TextButton(onClick={show=false}) { Label("Close") }
                }
            }
        }
    }
}
