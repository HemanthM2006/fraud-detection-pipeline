# Phase 6 · Local rules trial

Version 0.6 adds local rule checks to eligible live transcription. No new permission, automatic opt-in, stored transcript, model download or network request. The debug review remains opt-in. The app is a research prototype. A match is not proof of fraud.

## Interpreting results

- Speech off or a three-second self-test means no detection. Only final, normalized lines during eligible, active, unlocked speech sessions enter the detector. Queued review results after hang-up are excluded.
- CALLER speech uses R1–R6 from reference/src/scam_rules.py. The policy remembers each rule once and keeps ALERT for the call. A lack of matches does not establish safety.
- RECEIVER speech cannot trigger caller rules. DigitGuard requires a distinct earlier CALLER mention of OTP, code, PIN or CVV, then four or more numeric digits together in one receiver line. It compares speech times even if decoding finishes in reverse order. It discards timing context when capture restarts. Spoken number words and runs spanning multiple lines are unverified.
- MIXED speech may display a possible match for the latest line with “Speaker unknown”. It contributes no caller verdict or DigitGuard evidence. This applies to OnePlus Speaker mode. No speaker identity is inferred.
- A new call gets fresh policy state. The detector retains reasons and timing in memory without evidence text. Partial speech, lock, audio loss and eligibility changes must never present a fresh verdict.

## Evidence and remaining work

The 63 rule examples compare IDs, levels, reasons and evidence with Python. Twelve synthetic policy sequences compare EMA, level and first alert time with Python CallSession using test-only thresholds. These examples do not replace the official evaluation set.

The optional DetectionPipeline accepts caller and receiver model providers and a judge. No providers ship in the live path. The local policy covers decisive flags, weak verdicts requiring independent support and informational notes. No Groq or Gemini client is enabled or bundled. Keep the judge off. No API key is needed.

Missing inputs include the phone ONNX files, tokenizer, model_config.json, normalize.py, normalizer_golden.jsonl, rules_golden.jsonl, model_golden.jsonl and eval_calls/. Verify these against the model owner's handoff before enabling model scores. Do not substitute the desktop ensemble thresholds. Full-screen warnings and family messaging remain outside this phase.

## OnePlus 6T · Android 11 · 0.6 debug

The in-place update launched with the default dialer role, contacts and microphone permissions and a bound accessibility service. The owner verified the offline speech model and VAD.

Test 1 passed for one benign call using the Phase 5 worksheet. The owner saw all four sentences, “Rules only” and “Speaker unknown”, reported no unexpected warnings and rated speed acceptable. Timing and word accuracy were not measured. This checks the mixed display and one negative example. Positive matches, caller attribution and DigitGuard remain untested on this phone.

Test 2 passed the no-warning check for four safety reminders in Speaker mode. All four negations were visible. The displayed recognition delays were 1087, 944, 916 and 809 ms (mean 939 ms). The owner confirmed an OTP substitution in the third result in both live and after-call views. The Hindi negation check remains inconclusive. The reference rule also fails to match the displayed verb spelling even with the correct acronym and no negation.

Test 2B · Hindi safety reminders. The owner spoke all seven lines, including retries. The remote voice was not tested. Speaker identity comes from the owner, since the app used MIXED audio. All seven displayed results preserved the negation and showed no possible match. Mean displayed delay was 1198 ms (879–1413 ms). Two OTP results and one password result retained the keyword and verb. One apparent OTP attempt and three apparent PIN attempts lacked the intended keyword. These counts are based on live screenshots. Python matched each of the four scripted controls after removing the negation and none with it present. The phone evidence supports negation handling for OTP and password. PIN remains inconclusive.

Test 2C · The owner confirmed that only the remote caller read each Hindi reminder once. Speaker mode with Wi-Fi off showed four MIXED results. All preserved the negation and none showed a warning. Displayed delays were 1065, 1254, 1252 and 1183 ms (mean 1188.5 ms). Exact keyword counts were OTP 1/2, PIN 0/1 and password 1/1. The last result lost the request verb. Removing only the negation in a local Python control triggered R1 for the second line alone. The other three lines cannot establish negation handling.

### 0.6.1 live retest

Assuming the same four Test 2C prompts in order on each of two calls, eight live MIXED screenshots show OTP 1/4, PIN 0/2 and password 0/2. The intended action appeared in 7/8. The explicit negation appeared in 6/8 and was missing on both apparent PIN turns. None showed a possible match or a suggestion. This cannot validate R1 negation handling. Speaker identity, individual retry status and final review results cannot be inferred from these screens.

### 0.6.2 · Test 3A

Six live MIXED screenshots showed one of two exact credential targets in English (password) and one of two in Hinglish (OTP). Only three of six reminders retained explicit negation. The English password turn changed the verb. The Hinglish OTP turn lost negation and displayed an unexpected possible secret request without a caller verdict. The owner confirmed four unchanged rechecks, zero suggested lines and zero possible terms in review. Code switching alone cannot explain errors on English and Hindi controls.

In 0.6.3 a mixed R1 match calls out possible loss of negation. This is an uncertainty notice. It neither infers the missing word nor changes the rule, caller attribution or policy. Recheck false matches on device.

## Phone checklist

1. With the phone idle, install the debug update in place. Recheck the default dialer, permissions, accessibility binding and local speech model. Keep debug WAV saving off.
2. Use the previously confirmed OnePlus speaker setup only with consenting adults in private. Use an ordinary unsaved, untrusted number. Disconnect USB, disable debugging and Wi-Fi and keep the screen awake. Never call emergency or financial services.
3. Use the benign Phase 5 worksheet. Verify the rules-only label, mixed speaker notice, call controls and dim guard. Check speech off and manual self-test separately. Record only aggregate results. Use only supplied held-out scripts for scam evaluation. Never use real credentials.
4. Verify that pause, screen lock, microphone loss and call end clear visible results. Check that the next call starts fresh. Confirm saved and trusted numbers never start capture. Use an emulator only for emergency checks.
5. A device with verified separate tracks is required to test real caller alerts and DigitGuard. Check negation, escalation and latching against supplied scripts. Restore trial settings after testing.
