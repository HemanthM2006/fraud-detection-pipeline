package detect

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory

class RulesTest {
    // Expected hits generated directly by the supplied scam_rules.evaluate.
    @TestFactory fun referenceExamples() = listOf(
        "share otp" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/share otp",
        "OTP batao" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/OTP batao",
        "tell me your pin" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/tell me your pin",
        "can i please get your password" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/can i please get your password",
        "need your verification code" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/need your verification code",
        "want your cvv" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/want your cvv",
        "please read out your card number" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/read out your card number",
        "give me your o t p" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/give me your o t p",
        "confirm security code" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/confirm security code",
        "share your UPI pin" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/share your UPI pin",
        "share your pin code" to "",
        "tell otp to delivery person" to "",
        "share otp in your bank app" to "",
        "give otp in-person" to "",
        "share password login page" to "",
        "get otp" to "",
        "need you to enter your otp" to "",
        "never share your OTP" to "",
        "OTP mat batana" to "",
        "do not give password" to "",
        "don't share otp" to "",
        "nobody should share otp" to "",
        "no one should tell pin" to "",
        "kabhi bhi nahi share otp" to "",
        "kabhi nahi share otp" to "",
        "na share otp" to "",
        "share mat otp" to "",
        "share otp mat" to "",
        "share otp aap nahi" to "",
        "install anydesk" to "R2_remote_access/ALERT/Caller asked you to install / open a remote-access or screen-sharing app/install anydesk",
        "open team viewer" to "R2_remote_access/ALERT/Caller asked you to install / open a remote-access or screen-sharing app/open team viewer",
        "rustdesk download" to "R2_remote_access/ALERT/Caller asked you to install / open a remote-access or screen-sharing app/rustdesk download",
        "screen sharing chalu" to "R2_remote_access/ALERT/Caller asked you to install / open a remote-access or screen-sharing app/screen sharing chalu",
        "never download quicksupport" to "",
        "pay bitcoin" to "R3_gift_crypto/ALERT/Caller asked for payment via gift cards / crypto/pay bitcoin",
        "buy a gift card" to "R3_gift_crypto/ALERT/Caller asked for payment via gift cards / crypto/buy a gift card",
        "usdt transfer" to "R3_gift_crypto/ALERT/Caller asked for payment via gift cards / crypto/usdt transfer",
        "purchase amazon pay card" to "R3_gift_crypto/ALERT/Caller asked for payment via gift cards / crypto/purchase amazon pay card",
        "tell account number" to "R4_details_request/REVIEW/Caller asked for account / card / Aadhaar / PAN details/tell account number",
        "aadhaar batao" to "R4_details_request/REVIEW/Caller asked for account / card / Aadhaar / PAN details/aadhaar batao",
        "give pan card" to "R4_details_request/REVIEW/Caller asked for account / card / Aadhaar / PAN details/give pan card",
        "confirm date of birth" to "R4_details_request/REVIEW/Caller asked for account / card / Aadhaar / PAN details/confirm date of birth",
        "send money" to "R5_payment_demand/REVIEW/Caller demanded a payment / money transfer/send money",
        "transfer fee" to "R5_payment_demand/REVIEW/Caller demanded a payment / money transfer/transfer fee",
        "paise bhejo" to "R5_payment_demand/REVIEW/Caller demanded a payment / money transfer/paise bhejo",
        "deposit payment" to "R5_payment_demand/REVIEW/Caller demanded a payment / money transfer/deposit payment",
        "account will be blocked" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/account will be block",
        "police" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/police",
        "legal action" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/legal action",
        "sim band" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/sim band",
        "account not blocked" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/account not block",
        "never call police" to "",
        "fir nahi" to "",
        "customer: share otp" to "",
        "Agent: hello\nCustomer: share otp" to "",
        "plain police\nAgent : hello" to "",
        "Customer: hello\nAGENT: tell pin" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/tell pin",
        "share otp. tell pin. pay fee" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/share otp;R5_payment_demand/REVIEW/Caller demanded a payment / money transfer/pay fee",
        "police! install anydesk. tell otp" to "R6_threat/REVIEW/Caller used a threat (account block, police, arrest, legal case)/police;R2_remote_access/ALERT/Caller asked you to install / open a remote-access or screen-sharing app/install anydesk;R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/tell otp",
        "never share otp. give pin" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/give pin",
        "hello" to "",
        "share a b c d e f g otp" to "R1_secret_request/ALERT/Caller asked for a secret code / credential (OTP, PIN, CVV, password, card number)/share a b c d e f g otp",
        "share a b c d e f g h otp" to ""
    ).map { (text, expected) ->
        DynamicTest.dynamicTest(text) {
            assertEquals(expected, RulesEngine.evaluate(text).joinToString(";") {
                "${it.rule}/${it.level}/${it.reason}/${it.evidence}"
            })
        }
    }
}
