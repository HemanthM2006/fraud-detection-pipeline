package phone

enum class Decision(val label: String) {
    EMERGENCY("Emergency · Excluded"), TRUSTED("Trusted number"), SAVED("Saved contact"),
    DISABLED("Excluded in settings"), UNKNOWN("Could not verify · Excluded"),
    UNSAVED("Unsaved number"), PRIVATE("Hidden number");

    val eligible get() = this == UNSAVED || this == PRIVATE
}

object ProtectionDecider {
    fun emergency(number: String, system: Boolean?): Boolean? =
        if (number.filter(Char::isDigit) in setOf("112","100","101","102","108")) true else system

    fun decide(emergency: Boolean?, trusted: Boolean, saved: Boolean?, hidden: Boolean,
               enabled: Boolean, unsavedOn: Boolean, hiddenOn: Boolean): Decision = when {
        emergency == true -> Decision.EMERGENCY
        emergency == null -> Decision.UNKNOWN
        trusted -> Decision.TRUSTED
        saved == true -> Decision.SAVED
        !enabled -> Decision.DISABLED
        hidden -> if (hiddenOn) Decision.PRIVATE else Decision.DISABLED
        saved == null -> Decision.UNKNOWN
        unsavedOn -> Decision.UNSAVED
        else -> Decision.DISABLED
    }
}

interface Leg {
    val ringing: Boolean
    val held: Boolean
    val finished: Boolean
    val active: Boolean
}

fun <T : Leg> List<T>.foreground(): T? = filterNot { it.finished }.minByOrNull {
    when {
        it.ringing -> 0
        !it.active && !it.held -> 1
        it.active -> 2
        else -> 3
    }
}
