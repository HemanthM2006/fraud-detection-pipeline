package detect

enum class Level { NORMAL, REVIEW, ALERT }
data class Hit(val rule: String, val level: Level, val reason: String, val evidence: String)

// Pattern fragments and reason strings follow reference/src/scam_rules.py.
object RulesEngine {
    private fun pattern(source: String) = Regex(source, RegexOption.IGNORE_CASE)
    private data class Rule(val id: String, val level: Level, val reason: String, val regex: Regex)
    private const val STRONG_REQ = """(?:(?:share|tell|give|send|provide|read\s+out|read|confirm|forward|say|spell|bata(?:o|iye|ye|yein|na|do|dijiye)?|bhej(?:o|iye|do|na|dijiye)?|de\s*do|dijiye|likh(?:o|iye)|bol(?:o|iye))|(?:can|could|may)\s+(?:i|we)\s+(?:please\s+)?(?:get|have|know|take|note))"""
    private const val WEAK_REQ = """(?:get|need|want|require|chahiye|chaiye|chahie)(?!\s+(?:you\s+)?to\s+(?:enter|change|reset|update|create|set|log))"""
    private const val POSS = """(?:your|ur|aapk[aei]|apn[aei]|tumhar[aei])"""
    private const val SECRET = """(?:otp|o\s?t\s?p|one[\s-]?time[\s-]?password|verification\s+code|security\s+code|6[\s-]?digit\s+code|\bpin\b|mpin|upi\s+pin|atm\s+pin|cvv|cvc|password|passcode|net\s?banking\s+(?:password|login)|card\s+(?:number|no\.?|details)|(?:debit|credit|atm)\s+card\s+(?:number|no\.?|details)|card\s+ke\s+(?:number|digit))"""
    private const val INSTALL = """(?:install|download|open|kholo|khol|chalu|start|use|daal|dalo)"""
    private const val REMOTE = """(?:any\s?desk|team\s?viewer|quick\s?support|rust\s?desk|screen\s?shar\w*|remote\s+(?:access|app|support))"""
    private const val PAY = """(?:transfer|pay|send|deposit|jama|bhej\w*|de\s*do|dijiye)"""
    private const val GIFT = """(?:gift\s+card|google\s+play\s+card|amazon\s+(?:pay\s+)?card|itunes\s+card|bitcoin|crypto\w*|usdt)"""
    private const val DETAILS = """(?:account\s+(?:number|no\.?|details)|bank\s+(?:account|details)|aadhaa?r|pan\s+(?:card|number)|(?:debit|credit|atm)\s+card|date\s+of\s+birth|expiry)"""
    private const val MONEY = """(?:money|amount|rupees?|rs\.?|inr|paise|paisa|payment|fee|fees|charges?|fine|penalty|safe\s+account|security\s+deposit)"""
    private const val THREAT = """(?:(?:account|card|sim|number|kyc|upi)\s+(?:\w+\s+){0,3}(?:block|blocked|suspend\w*|freeze|frozen|band|deactivat\w*|close\w*|ho\s+jayega)|\bpolice\b|\barrest\w*|\bfir\b|\bwarrant\b|\bjail\b|\bcbi\b|\bnarcotics\b|\bcustoms\b|legal\s+action|court\s+case|money\s+laundering)"""
    private const val NEGATION = """(?:never|don'?t|do\s+not|dont|not|no\s+one|nobody|mat|kabhi\s+nahi|kabhi\s+bhi\s+nahi|na)"""
    private const val _W = """[\w']+"""
    private val safe = pattern("""pin\s*code|delivery\s+(?:person|agent|boy|executive|partner)|in[\s-]?person|\b(?:in|on)\s+(?:the|your)\s+(?:\w+\s+){0,2}app\b|log\s?in\s+(?:page|screen)""")
    private val before = pattern("""\b$NEGATION\b(?:\W+$_W){0,4}\W*$""")
    private val after = pattern("""^\W*(?:$_W\W+){0,2}?(?:mat|nahi|na|never)\b""")
    private val inside = pattern("""\b$NEGATION\b""")
    private val rules = listOf(
        Rule("R1_secret_request", Level.ALERT, "Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)",
            pattern("""\b$STRONG_REQ\b(?:\W+$_W){0,7}?\W+$SECRET|$SECRET(?:\W+$_W){0,6}?\W+$STRONG_REQ\b|\b$WEAK_REQ\b(?:\W+$_W){0,3}?\W+$POSS(?:\W+$_W){0,3}?\W+$SECRET""")),
        Rule("R2_remote_access", Level.ALERT, "Caller asked you to install / open a remote-access or screen-sharing app",
            pattern("""\b$INSTALL\b(?:\W+$_W){0,6}?\W+$REMOTE|$REMOTE(?:\W+$_W){0,6}?\W+$INSTALL\b""")),
        Rule("R3_gift_crypto", Level.ALERT, "Caller asked for payment via gift cards / crypto",
            pattern("""\b$PAY\b(?:\W+$_W){0,6}?\W+$GIFT|\b$GIFT\b(?:\W+$_W){0,6}?\W+$PAY\b|\b(?:buy|purchase|kharid\w*)\b(?:\W+$_W){0,4}?\W+$GIFT""")),
        Rule("R4_details_request", Level.REVIEW, "Caller asked for account / card / Aadhaar / PAN details",
            pattern("""\b$STRONG_REQ\b(?:\W+$_W){0,7}?\W+$DETAILS|$DETAILS(?:\W+$_W){0,6}?\W+$STRONG_REQ\b""")),
        Rule("R5_payment_demand", Level.REVIEW, "Caller demanded a payment / money transfer",
            pattern("""\b$PAY\b(?:\W+$_W){0,6}?\W+$MONEY\b|\b$MONEY\b(?:\W+$_W){0,6}?\W+$PAY\b""")),
        Rule("R6_threat", Level.REVIEW, "Caller used a threat (account block, police, arrest, legal case)",
            pattern("""$THREAT""")),
    )
    private val tagged = pattern("""^(agent|customer)\s*:""")
    private val agent = pattern("""^agent\s*:\s*""")
    private val boundary = Regex("""(?<=[.!?|])\s+""")

    fun evaluate(transcript: String): List<Hit> {
        val lines = transcript.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val caller = if (lines.none(tagged::containsMatchIn)) lines else
            lines.filter(agent::containsMatchIn).map { agent.replaceFirst(it, "") }
        return caller.flatMap(::matchLine).distinctBy { it.rule }
    }

    fun matchLine(line: String): List<Hit> {
        val hits = linkedMapOf<String, Hit>()
        for (sentence in boundary.split(line)) {
            for (rule in rules) {
                if (rule.id in hits || (rule.id == "R1_secret_request" && safe.containsMatchIn(sentence))) continue
                for (match in rule.regex.findAll(sentence)) {
                    if (before.containsMatchIn(sentence.substring(0, match.range.first)) ||
                        after.containsMatchIn(sentence.substring(match.range.last + 1)) ||
                        (rule.id != "R6_threat" && inside.containsMatchIn(match.value))) continue
                    val text = match.value.trim()
                    val end = text.offsetByCodePoints(0, minOf(80, text.codePointCount(0, text.length)))
                    hits[rule.id] = Hit(rule.id, rule.level, rule.reason, text.substring(0, end))
                    break
                }
            }
        }
        return hits.values.toList()
    }
}
