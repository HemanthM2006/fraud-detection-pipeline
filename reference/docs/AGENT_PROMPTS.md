# Agent prompts for the Scam Call Guard Android app

These are ready-to-paste prompts for an agentic coding tool (Antigravity, Cursor, Claude Code or similar). They follow the milestones in [BUILD_GUIDE.md](BUILD_GUIDE.md) section 12. Each prompt is one agent session.

## How to use these prompts

1. Do **P0** once to set up the app repo. Every later prompt assumes `docs/BUILD_GUIDE.md` and `AGENTS.md` are in that repo.
2. Run the prompts in order. Start a **new agent session** for each prompt, so old context doesn't leak in.
3. Before pasting, replace the placeholders:
   - `<PACKAGE>`: the app's package name, e.g. `com.yourteam.scamcallguard`
   - `<PHONE>`: the main test phone's model and Android version, e.g. `Redmi Note 13, Android 14`
4. After each prompt, do its **"You, after the agent finishes"** steps yourself before moving on. Agents can't make phone calls. A milestone isn't done until it works on a real phone.
5. Commit after each prompt that works: `git add -A` then `git commit -m "<prompt id>: <what>"`. If the agent breaks something, `git revert` that commit and re-run the prompt with the error added.
6. If something fails, use the **Fix prompt** at the end, not a new milestone prompt.

**What needs files from the model owner (Hemanth)**

| Prompt | Needs | Until it arrives |
| --- | --- | --- |
| P5a | `rules_golden.jsonl` | The agent writes its own small test cases from `reference/scam_rules.py` |
| P4b | `normalize.py` + `normalizer_golden.jsonl` | Skip P4b, or build it and add the golden test later |
| P5c | `caller_model.onnx`, `receiver_model.onnx`, tokenizer, `model_config.json`, `model_golden.jsonl` | Run P5c with the stub option; the app runs on rules alone |
| P7 | `eval_calls/` | Use the web demo's held-out calls |

---

## P0. Repo setup

**You, before the agent:** create an empty Git repo `scam-call-guard-android`. Add `docs/BUILD_GUIDE.md` from this repo, and copy these Python files into a `reference/` folder (read-only reference for porting): `src/scam_rules.py`, `src/fraud_detector.py`, `src/llm_judge.py`, `app/static/app.js`. Install Android Studio (latest stable) and the Android SDK.

```text
Set up a new Android project in this repo for "Scam Call Guard".

Read docs/BUILD_GUIDE.md sections 1, 4, 5 and 11 first.

Do this:
1. Create AGENTS.md at the repo root with exactly the text in BUILD_GUIDE section 11 under
   "AGENTS.md text".
2. Create a multi-module Gradle project (Kotlin DSL) with the modules from BUILD_GUIDE section 4
   "App modules": app, telecom, capture, stt, detect, guard, data. Package <PACKAGE>.
   minSdk 30, targetSdk = latest stable, Kotlin, Jetpack Compose, coroutines.
   Each library module gets an empty placeholder class so the project builds.
3. Add a separate module "testkit" (an application module, debug only) for milestone M1.
4. Create docs/VERSIONS.md listing every library and version you used, and an empty
   docs/ISSUES.md with the heading "# Issues and fixes".
5. Add a .gitignore for Android (local.properties, *.jks, *.keystore, .env, build/, .gradle/).
6. Add JUnit 5 for unit tests in every module.

Do not: write any feature code yet. Do not add libraries not in BUILD_GUIDE section 5.
Done when: ./gradlew assembleDebug and ./gradlew test both succeed.
Finish with: the commands you ran, their results, and the module tree.
```

**You, after the agent finishes:** run `./gradlew assembleDebug` yourself and open the project in Android Studio. Commit.

---

## P1a. Phase 0 test kit: screen, Tests B to E

```text
Milestone M1, part 1: Phase 0 test kit (everything except Test A).

Read docs/BUILD_GUIDE.md sections 4, 5 and 6 now.

Build in the testkit module only:
1. One Compose screen: buttons "Test B", "Test C", "Test D", "Test E", a scrolling log view,
   and a "Share results" button that exports a JSON report (Android share sheet).
2. A minimal AccessibilityService (no window content, no gestures, no key events, minimal
   event types; honest description text). When Test B is pressed during a call, it records 30 s
   of AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION) at 16 kHz mono PCM16 and saves a WAV
   in the app's external files dir. Test C does the same and logs a reminder to turn on speaker.
3. An automatic WAV check after every recording: peak level, % of all-zero samples,
   AudioRecord.getActiveRecordingConfiguration()?.isClientSilenced, and PASS/FAIL
   (FAIL if more than 99% zeros or client silenced). Log and include it in the JSON report.
4. Test D: pick any saved WAV and transcribe it with
   SpeechRecognizer.createOnDeviceSpeechRecognizer, language hi-IN, EXTRA_PREFER_OFFLINE,
   audio fed through EXTRA_AUDIO_SOURCE (ParcelFileDescriptor pipe) with
   EXTRA_AUDIO_SOURCE_ENCODING / SAMPLING_RATE / CHANNEL_COUNT set. Log
   isOnDeviceRecognitionAvailable(), the text, and the time taken. If the API level or the
   recognizer does not support it, log the exact error. Do not fake text.
5. Test E: show whether Developer options (Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
   USB debugging (ADB_ENABLED) and our accessibility service are on. Buttons to set
   DEVELOPMENT_SETTINGS_ENABLED to 0 or 1; if WRITE_SECURE_SETTINGS is not granted, show the
   exact adb command to grant it:
   adb shell pm grant <PACKAGE>.testkit android.permission.WRITE_SECURE_SETTINGS
6. The JSON report includes phone model, Android version, and every test result.

Do not: touch other modules. Do not use MediaRecorder with VOICE_CALL. No network.
Done when: it builds, installs with adb install, the screen works on an emulator, and Test D
runs on a WAV file pushed to the emulator (or logs a clear unsupported error).
Finish with: summary, build/install commands, and a phone test checklist for Tests B, C, D, E.
```

**You, after the agent finishes:** install on `<PHONE>` with `adb install`. Enable the accessibility service (if greyed out: App info, three-dot menu, Allow restricted settings). Run Tests B to E during a real call, following BUILD_GUIDE section 6 "How to run each test". Fill in the results table. Commit.

## P1b. Phase 0 test kit: Test A (clean capture)

```text
Milestone M1, part 2: Test A in the testkit module (clean capture through wireless debugging).

Read docs/BUILD_GUIDE.md sections 4, 5, 6 and the "Engine 1, clean capture" part of section 7.

Build:
1. Pairing: the user opens Developer options > Wireless debugging > Pair device with pairing
   code. Our app finds the pairing port with NsdManager (service type _adb-tls-pairing._tcp),
   shows a notification with a text-input reply for the 6-digit code, and pairs using Kadb
   (or dadb if Kadb is unavailable). Store the ADB key in the app's private files dir.
   Then connect to the connect port (service type _adb-tls-connect._tcp) on 127.0.0.1.
   Look at how Shizuku does pairing (github.com/RikkaApps/Shizuku) for reference.
2. On first connect, run through the shell: pm grant <PACKAGE>.testkit
   android.permission.WRITE_SECURE_SETTINGS, and log the result.
3. Shell helper: a small class packaged in our APK, launched over the ADB shell with
   CLASSPATH=<our apk path> app_process / <helper class>. It runs as the shell user, opens
   AudioRecord with VOICE_DOWNLINK and VOICE_UPLINK (16 kHz mono PCM16), and streams frames to
   the app over a localhost socket that requires a random token sent by the app. Look at how
   scrcpy's server creates AudioRecord as the shell user (github.com/Genymobile/scrcpy).
   If DOWNLINK/UPLINK fail, try VOICE_CALL and log which sources worked.
4. "Test A" button: during a call, record 30 s of both tracks to two WAV files and run the
   same WAV check as Tests B to E.
5. "Test A: pairing survives Dev options off" button: set DEVELOPMENT_SETTINGS_ENABLED and
   ADB_WIFI_ENABLED to 0, wait 5 s, set them to 1, wait for wireless debugging, reconnect
   without a new pairing code. Log success or the exact failure.
6. Add all Test A results to the JSON report.

Do not: use Shizuku as a required dependency. Do not touch other modules.
Done when: it builds; on an emulator the pairing flow runs up to the point that needs a real
device, and every failure path logs a clear message.
Finish with: summary, commands, and a phone test checklist, including a 1-minute screen-off
check during a call.
```

**You, after the agent finishes:** run Test A on every team phone during real calls, including the screen-off minute. Play both WAVs: downlink should have only the other person, uplink only you. Fill in the results table and apply the "Decision rules after Phase 0" in BUILD_GUIDE section 6. Write the decisions at the top of `docs/ISSUES.md`. Commit.

---

## P2a. Phone app core: call handling and call screens

```text
Milestone M2, part 1: become the default phone app and handle calls.

Read docs/BUILD_GUIDE.md sections 3, 4 and the "Phone app core" part of section 7.

Build in the telecom and app modules:
1. An InCallService (BIND_INCALL_SERVICE, IN_CALL_SERVICE_UI metadata) that tracks every Call
   and its state as a StateFlow.
2. Incoming call: a Notification.CallStyle notification with answer/decline and a
   full-screen intent to our incoming-call Activity (works on the lock screen).
3. In-call screen (Compose): caller name or number, SIM label on dual SIM, timer, and buttons
   mute, speaker, keypad (DTMF), hold, end. Second incoming call: answer-and-hold, swap, end.
4. Emergency: TelephonyManager.isEmergencyNumber(); never change anything for those calls.
5. Request ROLE_DIALER with RoleManager.createRequestRoleIntent from a temporary setup screen,
   and show whether the role is held.
6. Unit tests for the call state handling with fake Call wrappers.

Do not: add any capture or detection code. Do not use deprecated TelecomManager APIs when a
replacement exists.
Done when: it builds, unit tests pass, and on an emulator the app can take the dialer role and
show an incoming call screen for a call simulated with:
adb emu gsm call 9876543210
Finish with: summary, commands, phone test checklist (incoming, outgoing, decline, hold,
second call). Emergency handling: unit test plus an emulator call only; never call a real
emergency number to test.
```

**You, after the agent finishes:** set the app as the default phone app on `<PHONE>`. Make and take real calls, test a second incoming call, mute, speaker and hold. Commit.

## P2b. Phone app core: dial pad, call log, contacts

```text
Milestone M2, part 2: the screens users need to replace their phone app.

Read docs/BUILD_GUIDE.md section 7 "Phone app core".

Build in the telecom and app modules:
1. Dial pad screen; place calls with TelecomManager.placeCall, with SIM choice on dual SIM.
2. Call log screen from CallLog.Calls (newest first, missed calls marked), tap to call back.
3. Contacts list and search from ContactsContract, tap to call.
4. Bottom navigation: Keypad, Recents, Contacts, Settings (Settings is an empty placeholder).
5. Ask for each permission when its screen first opens, with a one-line reason.

Do not: change the in-call code from P2a except to hook up navigation.
Done when: builds, unit tests pass, all three screens work on an emulator with test contacts.
Finish with: summary, commands, phone test checklist.
```

**You, after the agent finishes:** use the app as your only phone app for 3 days (BUILD_GUIDE section 12, M2 done-check). Write every problem into `docs/ISSUES.md`. Fix them with the Fix prompt. Commit.

## P2c. Protection decision, Lite mode and onboarding

```text
Milestone M2, part 3: decide which calls are protected, Lite mode, and first-run setup.

Read docs/BUILD_GUIDE.md section 3 (user flows 1, 2, 5 and the settings screen) and
section 7 "Protection decision" and "Phone app core" (Lite mode).

Build:
1. ProtectionDecider (telecom): protected = number not in contacts (PhoneLookup) or hidden,
   AND not emergency, AND not on the allow-list, AND protection on. Pure function plus unit tests
   covering every rule.
2. Incoming screen shows "Will be protected" for protected calls.
3. Lite mode: a CallScreeningService (ROLE_CALL_SCREENING) that runs the same decision and,
   when such a call is answered, posts a notification "Tap for speaker protection" (the action
   can be a placeholder until M3).
4. Onboarding flow (Compose), steps 1, 2, 3 and 6 from BUILD_GUIDE section 3 user flow 1:
   consent text, role request (fall back to Lite mode if declined), permissions,
   optional family contact. Steps 4 and 5 are placeholders until M3.
5. Settings screen with: protection mode Full/Lite (opens the system role dialog or the
   Default apps settings), protect unsaved/hidden/all, allow-list, transcript retention.
   Store settings with DataStore. Re-read which role is held every time the app opens.

Done when: builds, unit tests pass, onboarding and settings work on an emulator.
Finish with: summary, commands, phone test checklist (saved vs unsaved caller, hidden number,
switching Full and Lite).
```

**You, after the agent finishes:** call `<PHONE>` from a saved and an unsaved number. Only the unsaved one should show "Will be protected". Switch to Lite mode and back. Commit.

---

## P3a. Capture: interface, selector, watchdog, Engines 2 and 3

```text
Milestone M3, part 1: the capture module, with Engines 2 and 3.

Read docs/BUILD_GUIDE.md section 4 and section 7 "Capture engines". Read docs/ISSUES.md for
the Phase 0 results. Reuse the accessibility and WAV-check code from the testkit module by
moving it into the capture module (do not copy-paste two versions).

Build in the capture module:
1. The CaptureEngine interface and AudioFrame/Track types exactly as in BUILD_GUIDE section 7.
2. EngineSelector: tries engines in order 1, 2, 3 using isAvailable(); Engine 1 is a stub that
   returns false until P3b.
3. SilenceWatchdog: if a track is more than 99% zero samples over its first 3 s of expected
   speech, emit EngineFailed, store it in the self-test results, and switch to the next engine.
4. Engine 2 (OWN_VOICE) and Engine 3 (SPEAKER) as in section 7.
5. ProtectionController (app): when a protected call becomes STATE_ACTIVE, start a foreground
   service of type phoneCall (+ microphone), pick an engine, collect frames, stop at call end.
6. Status chip on the in-call screen showing the engine in use, or "Not protected: <reason>".
7. Debug builds only: a setting to save each track as WAV.
8. Self-test screen (onboarding step 4): guides a short test call and records which engines pass.
9. Unit tests for EngineSelector and SilenceWatchdog with synthetic audio.

Done when: builds, unit tests pass, and on an emulator a protected call starts the service
and shows the status chip (audio will be silent on an emulator, and the watchdog must say so).
Finish with: summary, commands, phone test checklist.
```

**You, after the agent finishes:** on `<PHONE>`, take a call from an unsaved number with debug WAV saving on. Check the WAV has your voice, the chip shows the engine, and the service survives a screen-off minute. Commit.

## P3b. Capture: Engine 1 and UPI-safe mode

```text
Milestone M3, part 2: Engine 1 (clean capture) in the app.

Read docs/BUILD_GUIDE.md section 7 "Engine 1, clean capture" and docs/ISSUES.md (Phase 0
results). Move the pairing client and shell helper from the testkit module into the capture
module; do not keep two copies.

Build:
1. Engine 1 (CLEAN) implementing CaptureEngine, with CALLER = downlink, RECEIVER = uplink.
2. "Clean capture" setup wizard (onboarding step 5): guided pairing, then through the shell
   grant WRITE_SECURE_SETTINGS and run: appops set <PACKAGE> GET_USAGE_STATS allow
3. UPI-safe mode (default): Developer options stay off; when a protected call becomes active
   and Wi-Fi is connected, set development_settings_enabled, adb_enabled and adb_wifi_enabled
   to 1, connect, start the helper; after the call set them back to 0. No Wi-Fi: fall back to
   Engine 2 at once and show "Clean capture needs Wi-Fi".
4. Always-armed mode in settings, with a warning that some UPI and bank apps may refuse to open.
5. A "Pause protection" button on the in-call screen in UPI-safe mode (switches Developer
   options off and stops capture for this call).
6. After a reboot, Engine 1 reports "needs Wi-Fi to re-arm" until it can reconnect.
7. Every failure goes through the watchdog/fallback path and is shown in the status chip.

If Phase 0 showed pairing does NOT survive Developer options off, implement only always-armed
mode and say so in the summary.
Done when: builds, unit tests pass, failure paths are covered by tests with a fake ADB client.
Finish with: summary, commands, phone test checklist including Wi-Fi off at call start,
reboot, and Google Pay opening after a protected call ends.
```

**You, after the agent finishes:** run the Engine 1 items from the BUILD_GUIDE section 9 safety list on `<PHONE>`. Commit.

---

## P4a. Speech-to-text: system recognizer

```text
Milestone M4, part 1: live transcription with the on-device system recognizer.

Read docs/BUILD_GUIDE.md section 7 "Speech-to-text" and docs/ISSUES.md (Test D results).
Reuse the Test D code from the testkit module.

Build in the stt module:
1. The Transcriber interface and TranscriptLine type exactly as in BUILD_GUIDE section 7.
2. SystemTranscriber: createOnDeviceSpeechRecognizer, hi-IN, EXTRA_PREFER_OFFLINE,
   EXTRA_AUDIO_SOURCE pipe from our frames, EXTRA_SEGMENTED_SESSION; partial results emitted
   with isFinal=false, final ones with isFinal=true. Restart the session if it ends mid-call.
3. One transcriber per track. If Phase 0 showed two sessions cannot run at once, give the
   CALLER track to SystemTranscriber and log that RECEIVER needs the sherpa fallback (P4c).
4. Live transcript panel on the in-call screen (debug builds only), "Caller:" / "You:" lines.
5. Handle ERROR_LANGUAGE_UNAVAILABLE by prompting to download Hindi offline speech.

Done when: builds, unit tests pass (fake recognizer), and a WAV fixture fed through the
pipeline produces lines on an emulator or a clear "unsupported" error.
Finish with: summary, commands, phone test checklist (live transcript during a real call).
```

## P4b. Normalizer

**Needs:** `normalize.py` and `normalizer_golden.jsonl` from the model owner. Put them in `reference/` and `stt/src/test/resources/`.

```text
Milestone M4, part 2: the Normalizer.

Read docs/BUILD_GUIDE.md section 7 "Speech-to-text" (Normalizer) and section 8 step 1.
Port reference/normalize.py to Kotlin in the stt module:
1. android.icu.text.Transliterator with "Devanagari-Latin; Latin-ASCII".
2. Lower-case, strip punctuation except '?', apply the word table from normalize.py exactly,
   spoken numbers to digits as normalize.py does.
3. A unit test that runs every line of normalizer_golden.jsonl and requires an exact match.
   (ICU on the JVM: use com.ibm.icu:icu4j in tests only if android.icu is not available in
   unit tests; the rules must be identical.)
4. Every TranscriptLine passes through the Normalizer before it reaches detection.

Done when: the golden test passes 100%.
Finish with: summary, commands, and any line that could not match and why.
```

## P4c. Sherpa-onnx fallback (only if needed)

Run this only if Phase 0 showed the system recognizer doesn't work offline on the demo phone, or can't run two sessions.

```text
Milestone M4, part 3: SherpaTranscriber fallback.

Read docs/BUILD_GUIDE.md sections 5 and 7 "Speech-to-text".
Build SherpaTranscriber in the stt module with the sherpa-onnx Android library:
1. Silero VAD cuts speech segments of up to 8 s.
2. Each segment is decoded with the Whisper-Hindi2Hinglish-Swift model (converted for
   sherpa-onnx) or AI4Bharat IndicConformer; one TranscriptLine per segment.
3. Models are downloaded on first use to app-private storage with a progress screen and a
   checksum check; they are not bundled in the APK.
4. A setting "Speech engine: Automatic / System / Offline model".
Done when: builds, a WAV fixture is transcribed in a unit or instrumented test, and the time
per 10 s of audio is logged.
Finish with: summary, commands, model download size, phone test checklist.
```

**You, after P4a to P4c:** during a real call, check that the live transcript is readable and in Roman script (BUILD_GUIDE section 12, M4 done-check). Commit.

---

## P5a. Rules engine

```text
Milestone M5, part 1: port the safety rules.

Read docs/BUILD_GUIDE.md sections 2 and 7 "Detection", then reference/scam_rules.py fully.
Build RulesEngine in the detect module:
1. Same rule ids (R1-R6), same regexes, same caller-line filtering, same negation handling,
   same levels and messages as reference/scam_rules.py. Translate Python regex syntax to
   Kotlin carefully (flags, \b, Unicode).
2. If detect/src/test/resources/rules_golden.jsonl exists, a test that requires an exact match
   on every transcript. If it does not exist yet, write at least 40 test cases from the
   patterns in scam_rules.py, including every negation example, and say the golden test is
   still pending.
Done when: all rule tests pass.
Finish with: summary, commands, and any regex that behaves differently in Kotlin.
```

## P5b. Policy engine and DigitGuard

```text
Milestone M5, part 2: PolicyEngine and DigitGuard.

Read docs/BUILD_GUIDE.md sections 2 ("How the layers combine") and 7 "Detection", then the
CallSession class in reference/fraud_detector.py.
Build in the detect module:
1. PolicyEngine: a port of CallSession's decision logic: EMA smoothing (alpha), k consecutive
   high scores for ALERT, ALERT latched, rules and judge only raise the level, a judge verdict
   without a decisive red flag needs a second signal. Parameters come from model_config.json
   (use the values in reference/fraud_detector.py as defaults if the file is missing).
2. DigitGuard: ALERT when the receiver says 4+ digits in a row after the caller mentioned OTP,
   code, PIN or CVV in this call.
3. A Detector that takes normalized TranscriptLines and emits (level, reasons, time) as a Flow.
   Models and the judge are interfaces here; P5c and P5d plug them in.
4. Unit tests: every policy rule, plus 10 replayed transcripts where you compute the expected
   levels by hand from the Python logic.
Done when: tests pass.
Finish with: summary, commands.
```

## P5c. On-device models

**Needs:** the model files from the model owner in `detect/src/main/assets/models/`. If they're not ready, add "Use the stub option." to the prompt.

```text
Milestone M5, part 3: run the caller and receiver models on the phone.

Read docs/BUILD_GUIDE.md sections 7 "Detection" and 8 ("Deliverables handed to the app builder").
Build in the detect module:
1. CallerModel and ReceiverModel with ONNX Runtime for Android (+ ONNX Runtime Extensions if
   the tokenizer is in the graph, otherwise a Kotlin tokenizer that matches the tokenizer files).
   Inputs: the last N lines of that speaker (N and max_len from model_config.json).
   Output: probability. Run on a background dispatcher, never the main thread.
2. Run after each final line of that speaker; skip if the previous run is still going.
3. A test that checks every row of model_golden.jsonl within 0.01.
4. Log inference time per run (debug builds).
Stub option: if the model files are missing, implement a StubModel that always returns 0.0,
wire everything else, and mark the golden test as skipped with a clear message.
Done when: golden test passes (or is skipped with the stub), app builds.
Finish with: summary, commands, APK size change, inference time on the emulator.
```

## P5d. AI judge (optional)

```text
Milestone M5, part 4: the optional AI judge.

Read docs/BUILD_GUIDE.md section 7 "Detection" (Judge) and reference/llm_judge.py.
Build in the detect module:
1. Judge interface returning verdict, red flag and reason.
2. GeminiNanoJudge with the ML Kit GenAI Prompt API: check availability with checkStatus();
   only runs while our call screen is in the foreground.
3. GroqJudge with OkHttp: same system prompt, same decisive red flags, same JSON parsing as
   reference/llm_judge.py; model openai/gpt-oss-120b. The API key is typed by the user in
   settings and stored encrypted; never put a key in code or in the repo.
4. Called at most every 9 s, only during protected calls, only if enabled in settings
   (default off). Any error = no verdict; the call continues with the other layers.
Done when: unit tests pass with fake HTTP responses.
Finish with: summary, commands.
```

**You, after P5a to P5d:** replay ICFD calls through the pipeline and compare levels with the Python demo (BUILD_GUIDE section 12, M5 done-check). Commit.

---

## P6a. Alerts and after-call summary

```text
Milestone M6, part 1: alerts and the call summary.

Read docs/BUILD_GUIDE.md section 3 (user flows 2 and 4) and section 7 "Alerts" and "Data".
Use the messages in reference/app.js for the level texts.
Build in the guard, data and app modules:
1. Status chip states: green Protected, amber REVIEW + reason, red ALERT.
2. ALERT: full-screen red panel in the in-call screen, large End call button, the reason in
   one line, a vibration pattern distinct from ringing. Fires once and stays (latched).
3. Room database: calls, lines, selftest tables as in section 7; transcript retention from
   settings (delete old lines on app start and daily with WorkManager).
4. After-call summary screen: verdict, reasons with timestamps, short transcript excerpts,
   buttons "Mark as scam" and "Mark as safe" (safe adds to the allow-list).
5. No audio stored anywhere outside debug builds.
Done when: builds, tests pass, a replayed scam transcript drives the UI to ALERT in a UI test.
Finish with: summary, commands, phone test checklist.
```

## P6b. Payment-app warning and family message

```text
Milestone M6, part 2: payment-app warning and family alert.

Read docs/BUILD_GUIDE.md section 3 (user flow 3) and section 7 "Alerts and payment-app warning".
Build in the guard module:
1. PaymentAppWatcher: during a protected call only, poll UsageStatsManager.queryEvents every
   second for ACTIVITY_RESUMED of the package list in section 7 plus user-added packages.
   Needs PACKAGE_USAGE_STATS (granted by appops in P3b, or the usage-access screen).
2. On a match: full-screen-intent warning "You are on a call with an unknown number. Scammers
   ask you to pay or share OTPs. Hang up first?" with buttons Hang up / Continue.
3. Family message: on the first ALERT of a call, send one SMS to the family contact if enabled.
4. Settings: edit the payment app list, family contact on/off.
Done when: builds, unit tests for the watcher with fake events pass.
Finish with: summary, commands, phone test checklist (open Google Pay during an unknown call;
do not make any payment).
```

**You, after P6a and P6b:** run all user flows in BUILD_GUIDE section 3 on `<PHONE>` (M6 done-check). Commit.

---

## P7. Evaluation helpers and fixes

```text
Milestone M7: tools for the real-call evaluation.

Read docs/BUILD_GUIDE.md section 9.
Build (debug builds only):
1. An "Evaluation" screen that lists past protected calls with: engine, first REVIEW time,
   first ALERT time, final level, battery drop during the call, and a field to type the
   ground truth (scam/normal) and notes.
2. Export all of it plus the transcripts as one CSV via the share sheet.
3. A pipeline test that feeds every WAV in a fixtures folder through Transcriber, Normalizer
   and Detector and prints the levels, so a fixed set of recordings can be re-run after changes.
Do not: change detection logic in this task.
Done when: builds, the export opens in a spreadsheet.
Finish with: summary, commands.
```

**You, after the agent finishes:** run the real-call test script from BUILD_GUIDE section 9 (10 scam + 10 normal calls), fill in the acceptance table, and fix problems with the Fix prompt.

---

## Fix prompt (use whenever something breaks)

```text
Bug fix. Do not start new features.

Read AGENTS.md and docs/ISSUES.md first. Relevant guide section: docs/BUILD_GUIDE.md
section <N> (and section 10, "When something fails").

What I did: <steps on the phone>
What I expected: <...>
What happened: <...>
Phone: <PHONE>
Logcat (filtered to our package):
<paste the relevant lines>

Find the root cause before changing code. Fix the earliest stage that fails (capture, STT,
normalizer, detection, UI). Add a test that would have caught this. Add one line to
docs/ISSUES.md: date, symptom, cause, fix.
Finish with: the cause, the change, and how I should verify it on the phone.
```

## Review prompt (optional, before you commit a big change)

```text
Review the uncommitted changes against AGENTS.md and docs/BUILD_GUIDE.md.
List, most serious first: anything that breaks the rules in AGENTS.md, uses an API that does
not exist or is deprecated, runs heavy work on the main thread, could break normal calls or
emergency calls, stores audio, sends data off the phone, or deletes/weakens tests.
Do not change code; only report.
```
