package phone

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog.Calls
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.PhoneLookup
import android.telecom.*
import android.telephony.*
import android.util.Log
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

val Context.settings by preferencesDataStore("phone")
object Keys {
    val setup = booleanPreferencesKey("setup")
    val enabled = booleanPreferencesKey("enabled")
    val unsaved = booleanPreferencesKey("unsaved")
    val hidden = booleanPreferencesKey("hidden")
    val trusted = stringSetPreferencesKey("trusted")
    val family = stringPreferencesKey("family")
    val retention = stringPreferencesKey("retention")
    val theme = stringPreferencesKey("theme")
}
fun Context.allowed(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
val Context.telecom get() = getSystemService(TelecomManager::class.java)!!
fun Context.emergency(number: String): Boolean? {
    val network = PhoneNumberUtils.extractNetworkPortion(number)
    return ProtectionDecider.emergency(network, runCatching {
        getSystemService(TelephonyManager::class.java)!!.isEmergencyNumber(network)
    }.onFailure { Log.w("Phone","Emergency check unavailable") }.getOrNull())
}

data class Identity(val name: String? = null, val decision: Decision = Decision.UNKNOWN)
fun Call.Details.number() = if (handlePresentation == TelecomManager.PRESENTATION_ALLOWED)
    handle?.schemeSpecificPart.orEmpty() else ""

@Suppress("DEPRECATION")
suspend fun Context.identify(details: Call.Details): Identity {
    val number = details.number()
    val hidden = number.isBlank()
    val emergency = when {
        details.hasProperty(Call.Details.PROPERTY_NETWORK_IDENTIFIED_EMERGENCY_CALL) -> true
        hidden && details.callDirection == Call.Details.DIRECTION_INCOMING -> false
        hidden || details.handle?.scheme != "tel" -> null
        else -> emergency(number)
    }
    if (emergency != false) return Identity(decision = if (emergency == true) Decision.EMERGENCY else Decision.UNKNOWN)
    val prefs = settings.data.first()
    val trusted = !hidden && prefs[Keys.trusted].orEmpty().any { PhoneNumberUtils.compare(this, number, it) }
    var name: String? = null
    val saved = if (hidden || trusted) null else runCatching {
        val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        contentResolver.query(uri, arrayOf(PhoneLookup.DISPLAY_NAME), null,null,null)?.use {
            if (it.moveToFirst()) { name = it.getString(0); true } else false
        }
    }.onFailure { Log.w("Phone","Contact lookup unavailable") }.getOrNull()
    return Identity(name, ProtectionDecider.decide(emergency, trusted, saved, hidden,
        prefs[Keys.enabled] != false, prefs[Keys.unsaved] != false, prefs[Keys.hidden] != false))
}

data class Record(val name: String?, val number: String, val type: Int = 0, val date: Long = 0)
fun Context.records(history: Boolean): List<Record> {
    val uri = if (history) Calls.CONTENT_URI else Phone.CONTENT_URI
    val fields = if (history) arrayOf(Calls.CACHED_NAME, Calls.NUMBER, Calls.TYPE, Calls.DATE, Calls.NUMBER_PRESENTATION)
        else arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER)
    val sort = if (history) Calls.DEFAULT_SORT_ORDER else Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC"
    return checkNotNull(contentResolver.query(uri, fields, null, null, sort)).use { c ->
        buildList {
            while (c.moveToNext()) {
                if (history) {
                    val visible = c.getInt(4) == Calls.PRESENTATION_ALLOWED
                    add(Record(if (visible) c.getString(0) else null, if (visible) c.getString(1).orEmpty() else "",
                        c.getInt(2), c.getLong(3)))
                } else if (!c.getString(1).isNullOrBlank()) add(Record(c.getString(0), c.getString(1)))
            }
        }
    }
}

fun Context.simName(handle: PhoneAccountHandle?) = runCatching {
    handle?.let { telecom.getPhoneAccount(it)?.label?.toString() }
}.getOrNull() ?: "Phone"

fun Context.accounts() = runCatching { telecom.callCapablePhoneAccounts }.getOrDefault(emptyList())

fun Context.place(number: String, account: PhoneAccountHandle?) {
    val uri = Uri.fromParts("tel", number, null)
    val extras = android.os.Bundle()
    if (account != null && emergency(number) == false)
        extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, account)
    telecom.placeCall(uri, extras)
}
