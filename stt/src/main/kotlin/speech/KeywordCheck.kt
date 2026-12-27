package speech

// Compare two real decodes of the same speech. No phonetic replacement table.
internal object KeywordCheck {
    private val letters = Regex("""\b(?:o ?t ?p|p i n|c ?v ?v|u p i)\b""")
    private val context = Regex("""\b(?:apna|apni|kisi|mat|mut|kabhi|batao|karo|never|share|your)\b""")
    private val credential = Regex("""\b(?:otp|pin|cvv|password|passcode|mpin)\b""")
    private val action = Regex("""\b(?:share|tell|give|send|provide|batao|batana|bataana|bataiye|bhejo|bolo)\b""")
    private val negative = Regex("""\b(?:never|not|dont|no|nobody|mat|nahi|nahin|na|kabhi|bina)\b""")
    private val targets = setOf("otp", "pin", "cvv", "upi pin", "password", "share")
    private val alphabetic = Regex("[a-z]+")

    fun joinLetters(text: String) = letters.replace(text) { it.value.replace(" ", "") }

    // English decoding may lose Hindi words. Never splice its sentence into the
    // original when contexts disagree. Report only a single explicit term.
    fun canSuggestTerm(first: String) = !credential.containsMatchIn(first) &&
        first.none(Char::isDigit) && needsRetry(first)

    fun possibleTerm(first: String, second: String): String? {
        if (!canSuggestTerm(first) || second.any(Char::isDigit)) return null
        val term = credential.findAll(second).singleOrNull()?.value ?: return null
        return term.uppercase()
    }

    fun needsRetry(text: String): Boolean {
        val hasCredential = credential.containsMatchIn(text)
        val hasAction = action.containsMatchIn(text)
        return (!hasCredential && (hasAction || context.findAll(text).take(2).count() == 2)) ||
            (hasCredential && !hasAction && negative.containsMatchIn(text))
    }

    // Both decodes must agree on every token around one small changed span.
    fun choose(first: String, alternative: String): String {
        if (!needsRetry(first) || first == alternative) return first
        val a = first.split(' ')
        val b = alternative.split(' ')
        val limit = minOf(a.size, b.size)
        var prefix = 0
        while (prefix < limit && a[prefix] == b[prefix]) prefix++
        var suffix = 0
        while (prefix + suffix < limit && a[a.lastIndex - suffix] == b[b.lastIndex - suffix]) suffix++
        val same = prefix + suffix
        if (same < 2 || a.size - same !in 1..2 || b.size - same !in 1..2) return first
        val old = a.subList(prefix, a.size - suffix)
        val replacement = b.subList(prefix, b.size - suffix).joinToString(" ")
        if (replacement !in targets || old.any {
                !alphabetic.matches(it) || negative.matches(it) || credential.matches(it) || action.matches(it)
            }) return first
        if (!credential.containsMatchIn(alternative) || !action.containsMatchIn(alternative)) return first
        val source = old.joinToString("")
        val target = replacement.replace(" ", "")
        // Short acronyms are especially easy to confuse with ordinary words.
        // A phonetic rendering can be several letters away from a spelled acronym.
        // Allow the alternate only inside an otherwise identical negated reminder.
        val reminder = negative.containsMatchIn(first) && old.none { it.length == 1 } &&
            (replacement == "otp" && old.size == 2 && source.first() in "ou" && 't' in source ||
                replacement == "share" && source.startsWith("sh") && source.endsWith("r"))
        if (!reminder && !close(source, target)) return first
        return alternative
    }

    private fun close(source: String, target: String): Boolean {
        if (source == target) return true
        if (source.length < 3 || kotlin.math.abs(source.length - target.length) > 1) return false
        val i = source.commonPrefixWith(target).length
        if (source.length != target.length) {
            val longer = if (source.length > target.length) source else target
            return longer.removeRange(i, i+1) == (if (longer == source) target else source)
        }
        if (source.drop(i+1) == target.drop(i+1)) return target.length > 3
        return i+1 < source.length && source[i] == target[i+1] && source[i+1] == target[i] &&
            source.drop(i+2) == target.drop(i+2)
    }
}
