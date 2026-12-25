# Scam Call Guard Android app: build guide

As of 16 Dec 2026 · exported from the shared Claude Docs guide

Build a native Android phone app that protects calls from unsaved numbers entirely on the phone: it captures the call audio with the best engine that works, transcribes it, runs the existing scam detectors and warns the user live. Start with the Phase 0 test kit; its results decide the defaults.

## 1. How to use this guide

This guide is the single specification for building the Scam Call Guard Android app. Give it to your coding agent one milestone at a time, never all at once.

**Who does what**

- **App builder (Harsh Yadav):** builds the Android app with an agentic coding tool (Antigravity, Cursor, Claude Code or similar). Owns sections 4–7 and 9–11.
- **Model owner (Hemanth):** produces the phone-sized models, thresholds and test files from the Python repo. Owns section 8.
- **Both:** run the Phase 0 test kit (section 6) together before any full app code is written.

**How to feed it to an agent**

1. Export this doc as Markdown and save it in the app repo as `docs/BUILD_GUIDE.md`.
2. Create `AGENTS.md` at the repo root with the ground rules below (section 11 has the exact text).
3. Start each agent session with: read `docs/BUILD_GUIDE.md` sections 1–5, then the milestone you are working on.
4. One milestone per session. Review and test before starting the next one.

**Ground rules (non-negotiable)**

1. Build and run the Phase 0 test kit first. Do not write the full app until its results are recorded.
2. Never fake a result. If audio capture returns silence, the app and the agent must say so, not hide it.
3. Everything runs on the phone. The only optional network call is the LLM judge, and it is off by default.
4. No call audio is ever saved to disk in release builds. Transcripts are kept on the phone only, and deleted after 7 days by default.
5. Emergency numbers (112, 100, 101, 102, 108 and anything Android marks as emergency) are never touched by the app.
6. The app shows a clear notice that it is a research prototype and that a warning is not proof of fraud.

**Words used in this guide**

| Term | Meaning |
| --- | --- |
| Caller | The person who phoned the user. In the training data this is the `Agent:` speaker. |
| Receiver | The user of our app. In the training data this is the `Customer:` speaker. |
| Downlink / uplink | Call audio coming in (caller's voice) / going out (user's voice). |
| Engine | One way of getting call audio on the phone (section 4). |
| Default phone app | Our app holding Android's `ROLE_DIALER`: it shows the call screens and controls calls. |
| Lite mode | Our app holding only `ROLE_CALL_SCREENING`; the user keeps their own phone app. |
| Unsaved number | A number not in the phone's contacts, or a hidden/private number. |
| Turn | One continuous stretch of speech by one speaker. |
| STT | Speech-to-text. |
| VAD | Voice activity detection: finds where speech starts and stops. |
| NORMAL / REVIEW / ALERT | The three warning levels, same as the existing web demo. |

## 2. The detection system that already exists

The repo `HemanthM2006/fraud-detection-pipeline` already contains a working four-layer scam detector in Python. The phone app reuses its logic and its trained knowledge, not its Python code.

| Layer | File | What it does | Plan for the phone |
| --- | --- | --- | --- |
| Ensemble | `src/fraud_detector.py` | 3 fine-tuned HingRoBERTa models (`l3cube-pune/hing-roberta`) + PCA + logistic regression, scoring the whole transcript every 3 s. Chunk ROC-AUC 0.936; strict policy catches 97.0 % of test scam calls with 5.6 % of normal calls false-alerted. | Too big (3 × 557 MB). Distilled into one small "caller model" (section 8). |
| Safety rules | `src/scam_rules.py` | Transparent regex rules on caller lines. ALERT for OTP / PIN / CVV / password, remote-access apps, gift cards / crypto; REVIEW for account details, payment demands, threats. Negation-aware ("OTP mat batana" does not fire). | Ported to Kotlin line by line, checked with golden test files. |
| Turn model | `src/turn_model.py` | HingRoBERTa fine-tuned on single caller sentences, robust to rewording. ALERT on 1.2 % of normal calls and 37 % of scam calls. | Merged into the caller model by distillation. |
| LLM judge | `src/llm_judge.py` | Groq LLM reads the last \~14 lines and returns SCAM / SUSPICIOUS / NORMAL plus a red flag. Only secret codes, remote access, money or an admission can raise ALERT alone. | Optional: Gemini Nano on the phone where supported, Groq when online and enabled. |

**How the layers combine** (`CallSession` in `src/fraud_detector.py`, to be ported as the policy engine):

- Model score is smoothed with an exponential moving average; ALERT needs k consecutive high chunks and then stays on for the rest of the call ("latched").
- Rules, the turn model and the judge can only raise the level, never lower it.
- A judge verdict without a decisive red flag needs a second layer to agree before it becomes ALERT.

**Transcript format the models expect:** cumulative lines, `Agent: …` for the caller and `Customer: …` for the receiver, written in Roman-script Hinglish (for example `aapka account block ho jayega`). Matching this format on the phone is the single biggest accuracy risk (section 8).

**Training data:** ICFD-31k, a synthetic dataset of 31,000 English / Hinglish calls cut into 1.11 million cumulative 3-second chunks, with 10 scam domains plus a cross-domain split of unseen scam types. Responsible-use terms apply: defensive research only.

**Known limits to remember while building:**

- All evaluation so far is on synthetic text. Real-call accuracy is unknown; the phone app is the first chance to measure it.
- The ensemble used audio features (emotion, pace) from the dataset that the phone cannot produce. The distilled model is text-only.
- The web demo (`app/server.py`, `app/static/`) shows the intended warning levels, messages and replay of held-out calls. Use its texts and states as the reference UI.

## 3. What we are building

An Android app that becomes the user's phone app, notices calls from unsaved numbers, listens to those calls on the phone itself and warns the user live with NORMAL, REVIEW or ALERT plus the reason.

**Goals**

- Protection starts automatically when the user answers a call from an unsaved number. Saved contacts are never analysed.
- Works with no laptop, no server and no paid service. All audio stays on the phone.
- Warns within about 3 seconds of the scam request being spoken (target, measured in section 9).
- Keeps UPI and banking apps working in daily use (see the UPI-safe mode in section 7).
- Falls back gracefully: if the best audio method does not work on a phone, the next one is used, and the user is told which one is active.

**Out of scope for this project**

- iPhone. Apple gives apps no access to call audio; it is a later, separate design.
- Google Play publication. Play policy forbids apps that capture call audio this way, so the app is installed directly (section 12).
- A cloud "Guardian line" that joins calls through a paid telephony provider. It stays a future option.
- Storing call recordings.

**User flows**

1. **First-run setup (about 3 minutes).**
   1. Welcome and consent: what the app hears, that nothing leaves the phone, how to turn it off.
   2. Android's dialog "Set as default phone app" (`RoleManager.createRequestRoleIntent(ROLE_DIALER)`). If declined, request `ROLE_CALL_SCREENING` instead and continue in Lite mode.
   3. Permissions: contacts, phone, call log, notifications, microphone, usage access.
   4. Voice self-test: the app asks the user to make a short test call to a friend and picks the best working engine (section 4).
   5. Optional "Clean capture" pairing for Engine 1 (wireless debugging, guided).
   6. Optional family contact for ALERT messages.
2. **Call from an unsaved number.** The incoming screen shows "Will be protected". The user answers. The chosen engine starts, a status chip shows green, amber or red, and ALERT takes over the screen with a large End call button, strong vibration and the reason.
3. **Payment app opened during an unsaved call.** If the user opens Google Pay, PhonePe, Paytm, BHIM or a bank app while on that call, a full-screen warning appears: "You are on a call with an unknown number. Scammers ask you to pay or share OTPs. Hang up first?"
4. **After the call.** A summary shows the verdict, the reasons with timestamps and short transcript excerpts. The user can mark the number as scam or safe.
5. **Call from a saved contact.** Normal call. Nothing is captured.

**Settings screen**

- Protection mode: Full (default phone app, default) or Lite (call screening only). Switching opens Android's own role dialogs; the app re-reads which role it holds every time it opens.
- Protect: unsaved numbers (on), hidden / private numbers (on), all calls (off).
- Never protect: allow-list of numbers.
- Audio engine: Automatic (default) or a fixed engine, with the self-test results shown.
- UPI-safe mode for Engine 1: on (default) or always armed.
- AI judge: off (default), on-device Gemini Nano when available, or Groq online.
- Family contact for ALERT.
- Delete transcripts after: 1 day, 7 days (default), never.
- Debug (debug builds only): save audio WAV files, show raw transcripts and scores.

## 4. Architecture

The app is a phone app with a protection pipeline attached: a capture engine produces audio, speech-to-text turns it into labelled lines, and the detection layers turn lines into a warning level.

**Why there are three capture engines.** Android does not let ordinary apps hear calls. Each workaround works on some phones and costs the user something, so the app tries them in order and uses the best one that passed the self-test.

| Engine | How it gets audio | What it hears | Cost to the user | Used when |
| --- | --- | --- | --- | --- |
| 1. Clean capture | A helper process with ADB-shell rights records `VOICE_DOWNLINK` and `VOICE_UPLINK` (the shell user holds `CAPTURE_AUDIO_OUTPUT` since Android 11). Started by our app through its own wireless-debugging pairing. | Both voices, clean, on separate tracks. No speakerphone. | One-time Developer options setup. Needs Wi-Fi when a call starts (UPI-safe mode) or Developer options left on (always armed). | It passed the self-test and the phone is on Wi-Fi (or always armed is chosen). |
| 2. Your voice | An accessibility service, which Android allows to use the microphone during calls, records `VOICE_RECOGNITION`. | The user's own voice only. | Accessibility switch plus "Allow restricted settings" once. | Engine 1 unavailable. |
| 3. Speaker mode | Engine 2 while the call is on speakerphone. | Both voices, mixed, with room noise. | Speakerphone. | The user taps "Speaker protection" or chooses it in settings. |

Protection that needs no audio always runs: unsaved-number detection, the payment-app warning, and the after-call summary.

**Pipeline for one call**

1. `InCallService` reports a call from an unsaved number reaching `STATE_ACTIVE`.
2. `ProtectionController` picks an engine and starts it. Audio arrives as 16 kHz, mono, 16-bit PCM frames, each tagged CALLER, RECEIVER or MIXED.
3. A silence watchdog checks the first 3 seconds of speech. All-zero audio means the engine failed: it is marked failed for this phone and the next engine starts.
4. `Transcriber` (one per track) turns speech into lines with start and end times.
5. `Normalizer` converts each line to the Roman-script Hinglish the models were trained on.
6. `Detector` runs the rules, the caller model, the receiver model and (optionally) the judge, and the `PolicyEngine` decides the level exactly like `CallSession`.
7. `AlertUi` updates the status chip, shows ALERT full screen, vibrates, and optionally messages the family contact.
8. When the call ends, the engine stops, the summary is saved, and in UPI-safe mode Developer options are switched off again.

**App modules (Gradle)**

| Module | Contents |
| --- | --- |
| `app` | Application class, navigation, onboarding, settings, dependency wiring |
| `telecom` | `InCallService`, call screens, `CallScreeningService`, contact lookup, emergency checks |
| `capture` | `CaptureEngine` interface, the three engines, the shell helper, the ADB pairing client, self-test |
| `stt` | `Transcriber` interface, system recognizer and sherpa-onnx implementations, `Normalizer` |
| `detect` | Rules engine, ONNX models, judge clients, `PolicyEngine` |
| `guard` | Payment-app watcher, alerts, family messaging |
| `data` | Room database for call summaries and settings |

The diagram below shows how these parts connect during a protected call.

```text
An unsaved-number call goes from capture to alert without leaving the phone

  Call answered --> Unsaved number? --no--> Normal call (saved contact: no capture)
                         |
                        yes
                         v
  +-- Capture engine: the first one that passed the self-test -----------------+
  |  1. Clean capture        -->  2. Your voice            -->  3. Speaker mode |
  |  shell helper, ADB pairing    accessibility microphone      Engine 2 on    |
  |  both voices, two tracks      only the user's voice         speakerphone   |
  |  Silence watchdog: a track silent for 3 s hands over to the next engine    |
  +----------------------------------------------------------------------------+
                         |  16 kHz audio frames, tagged caller or receiver
                         v
  Speech-to-text  -->  Normalizer           -->  Detector
  (system hi-IN,       (Devanagari to Roman      (rules, caller model,
   fallback sherpa)     Hinglish, as in ICFD)     receiver model, AI judge)
                                                       |
                                                       v
  Payment-app watcher  -->  Alert screen  <--  Policy engine
  (UPI/bank app opened      (status chip,      (port of CallSession: only
   during call, no audio)    full-screen        raises, ALERT latched)
                             ALERT, family SMS)
```

Engine 1 is tried first; if a track stays silent, the watchdog hands over to Engine 2, then 3. The payment-app watcher feeds the same alert screen without any audio.

## 5. Tech stack

Native Android in Kotlin, because every key feature (phone role, call screens, audio sources, accessibility, settings toggles) is a platform API. Use the latest stable version of each library unless a row says otherwise, and record the versions used in `docs/VERSIONS.md`.

| Area | Choice | Why | Fallback |
| --- | --- | --- | --- |
| Language and UI | Kotlin, Jetpack Compose, coroutines and Flow | Standard modern Android; agents know it well | — |
| Android versions | `minSdk 30` (Android 11), `targetSdk` = latest stable | Wireless debugging and shell call-audio rights start at Android 11 | Phones below 11: Engines 2–3 only (out of scope for the demo) |
| Phone role and calls | `RoleManager`, `InCallService`, `Call`, `CallScreeningService`, `TelecomManager` | Required to be the default phone app and to see call states and numbers | Lite mode with `ROLE_CALL_SCREENING` |
| Call notifications | `Notification.CallStyle` with a full-screen intent | Reliable incoming-call and ALERT screens; allowed for calling apps | Heads-up notification |
| ADB pairing and shell helper (Engine 1) | Kadb (Kotlin ADB client with pairing support) or dadb | Our app pairs with the phone's own wireless debugging; no separate Shizuku app for users | Shizuku API, if Kadb pairing fails on a phone |
| Shell audio capture | `AudioRecord` with `VOICE_DOWNLINK` / `VOICE_UPLINK` (or `VOICE_CALL`) inside an `app_process` helper | Study the open-source ShizuCallRecorder and scrcpy server code for how a shell process creates an `AudioRecord` | `VOICE_CALL` mixed track |
| Accessibility capture (Engines 2–3) | Minimal `AccessibilityService` + `AudioRecord(VOICE_RECOGNITION)` | Android allows accessibility services to capture during calls | — |
| Speech-to-text, first choice | Android `SpeechRecognizer.createOnDeviceSpeechRecognizer` fed our audio through `EXTRA_AUDIO_SOURCE` with `EXTRA_SEGMENTED_SESSION` (Android 13+), language `hi-IN` | No model download, streaming partial results, uses the phone's own Hindi model | sherpa-onnx (next row) |
| Speech-to-text, fallback | sherpa-onnx Android library with Silero VAD and a Hinglish Whisper model (Oriserve Whisper-Hindi2Hinglish-Swift, about 150 MB) or AI4Bharat IndicConformer | Fully offline; Whisper-Hinglish outputs Roman script directly | Lower-quality smaller model on weak phones |
| Script conversion | `android.icu.text.Transliterator` with `Devanagari-Latin; Latin-ASCII` | Built into Android; turns Devanagari STT output into Roman script | A small word-replacement table in the Normalizer |
| Model inference | ONNX Runtime for Android, with ONNX Runtime Extensions for the tokenizer | Runs the INT8 caller and receiver models on CPU | — |
| On-device LLM judge (optional) | ML Kit GenAI Prompt API (Gemini Nano) | Free and offline on supported phones; works only while our app is on screen, which our call screen is | Groq over HTTPS, or no judge |
| Online LLM judge (optional) | OkHttp to the Groq API, same prompt as `src/llm_judge.py` | Matches the tested Python judge | No judge |
| Storage | Room | Call summaries, self-test results, settings | DataStore for settings |
| Background work | Foreground service of type `phoneCall` during protected calls | Keeps capture alive with the screen off | — |
| Build and test | Gradle Kotlin DSL, JUnit 5, Compose UI tests, Android Studio | Standard | — |
| Python side (section 8) | PyTorch, Hugging Face Transformers, Optimum ONNX export, ONNX Runtime quantization, PyICU | Same stack as the existing notebooks | — |

**Libraries to avoid**

- Cross-platform frameworks (Flutter, React Native). They would need native bridges for every feature above.
- Any call-recorder library that relies on the accessibility service for recording and uploads audio. We never upload audio.
- Cloud speech-to-text services in the default path. They would send call audio off the phone.

## 6. Phase 0: phone test kit

Before building the app, a small debug app proves which engines and which speech-to-text path work on each team phone. Budget 4–6 days. Its results decide what the full app defaults to.

**What the test kit app contains**

- A single screen with one button per test, a log view, and a "Share results" button that exports a JSON report.
- Test A, Engine 1: pair with wireless debugging, start the shell helper, record 30 s of `VOICE_DOWNLINK` and `VOICE_UPLINK` during a real call, save two WAV files.
- Test B, Engine 2: enable the minimal accessibility service, record 30 s of `VOICE_RECOGNITION` during a real call (earpiece), save a WAV.
- Test C, Engine 3: same as B with speakerphone on.
- Test D, speech-to-text: feed each WAV to the system on-device recognizer (`hi-IN`) and to sherpa-onnx; show text and the time taken.
- Test E, UPI check: show the current Developer options, USB debugging and accessibility state, and buttons to switch Developer options on and off using `WRITE_SECURE_SETTINGS`.
- Every WAV gets an automatic check: peak level, percentage of all-zero samples, and a pass/fail verdict.

**How to run each test**

1. Test A. On the phone: Settings > About > tap Build number 7 times; Developer options > Wireless debugging > on > Pair device with pairing code. Enter the code in the test kit's notification. Then call a teammate's phone, answer, press Test A, and both talk for 30 s. Play back both WAV files: downlink must contain only the teammate, uplink only the tester.
2. Test A, UPI-safe variant. After pairing, switch Developer options off from the test kit, then on again, and check whether pairing still works without re-entering a code. Record the answer; section 7's UPI-safe mode depends on it.
3. Test B. Settings > Accessibility > Test kit > on. If greyed out: App info > three-dot menu > Allow restricted settings, then try again. Call, press Test B, talk 30 s on the earpiece.
4. Test C. Repeat B with speakerphone on.
5. Test D. Run on every WAV that passed. Note whether `SpeechRecognizer.isOnDeviceRecognitionAvailable()` is true and whether Hindi is installed for offline use.
6. Test E. With Developer options on, open Google Pay, PhonePe, Paytm and the team's bank apps up to their home screen only. Repeat with Developer options off, and with the accessibility service on. Never make a payment during testing.

**Results table (one row per phone)**

| Phone model | Android version | Carrier | A: downlink OK | A: uplink OK | A: pairing survives Dev options off | B: own voice OK | C: both voices OK | D: system STT works offline | D: sherpa time per 10 s audio | E: UPI apps OK with Dev options on | E: UPI apps OK with accessibility on | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
|  |  |  |  |  |  |  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |  |  |  |  |  |  |
|  |  |  |  |  |  |  |  |  |  |  |  |  |

**Decision rules after Phase 0**

- Engine 1 passes on at least 2 phones: build the full app with Engine 1 as the default and Engines 2–3 as fallbacks.
- Engine 1 fails everywhere: build with Engine 2 as the default, Engine 3 as the fallback, and put the receiver model (section 8) first in priority.
- System STT works offline on the main demo phone: use it as the default; otherwise sherpa-onnx.
- UPI apps refuse to open with Developer options on: UPI-safe mode is the default. If pairing does not survive Developer options off (Test A step 2), UPI-safe mode is unavailable and the user chooses between always armed and Engine 2.

Test on as many brands as the team has: Samsung, Xiaomi / Redmi / POCO, Vivo / iQOO, Oppo / Realme / OnePlus, Motorola, Pixel. Use calls on Jio, Airtel and Vi where possible, with Wi-Fi calling off.

## 7. Android app specification

Each part below is one or two milestones for the agent. Build them in this order; every part has its own done-check in section 9.

### Phone app core (`telecom`)

- Implement `InCallService` with `ROLE_DIALER`. Android requires a default phone app to handle **every** call it reports, with an incoming screen, an in-call screen and controls: answer, decline, mute, speaker, keypad, hold, end, and a second incoming call.
- Also ship a dial pad, a call log and a contacts picker. Without them users cannot replace their phone app.
- Show incoming calls with a `CallStyle` notification and a full-screen intent.
- Dual SIM: show which SIM received the call.
- Emergency calls: check `TelephonyManager.isEmergencyNumber()`. Never protect, delay or alter them.
- Lite mode: a `CallScreeningService` that reads the number before ringing, decides "protect or not", and posts a "Tap for speaker protection" notification when the call is answered.
- If our call UI crashes, Android falls back to the built-in phone app. Test this on purpose (section 9).

### Protection decision

A call is protected when all of these hold:

1. The number is not in contacts (`ContactsContract.PhoneLookup`), or the number is hidden.
2. It is not an emergency number and not on the allow-list.
3. Protection is switched on in settings.

The decision is made when the call rings and shown on the incoming screen. Capture starts only after the call becomes `STATE_ACTIVE`.

### Capture engines (`capture`)

```kotlin
interface CaptureEngine {
    val id: EngineId                      // CLEAN, OWN_VOICE, SPEAKER
    suspend fun isAvailable(): Boolean    // from self-test results and current state (Wi-Fi, pairing)
    fun start(call: ProtectedCall): Flow<AudioFrame>  // 16 kHz mono PCM16, 20 ms frames
    suspend fun stop()
}
data class AudioFrame(val track: Track, val pcm: ShortArray, val tMs: Long)  // Track = CALLER, RECEIVER, MIXED
```

- `EngineSelector` tries engines in order 1, 2, 3 and returns the first available one.
- `SilenceWatchdog`: if a track is more than 99 % zero samples over its first 3 s of expected speech, raise `EngineFailed`, record it in the self-test table and switch to the next engine. Never continue silently.

**Engine 1, clean capture**

- Setup wizard: guide the user to Wireless debugging, receive the 6-digit pairing code through a notification text-input reply (the way Shizuku does it), pair with Kadb, and keep the ADB key in the app's private storage.
- During setup, through the shell connection, run once: `pm grant <our.package> android.permission.WRITE_SECURE_SETTINGS` and `appops set <our.package> GET_USAGE_STATS allow`. These survive reboots.
- The helper is a small Java/Kotlin class inside our APK, started as the shell user with `app_process`. It opens `AudioRecord` on `VOICE_DOWNLINK` and `VOICE_UPLINK` and streams PCM to the app over a localhost socket protected by a random token.
- **UPI-safe mode (default):** Developer options stay off. When a protected call becomes active and Wi-Fi is connected, the app sets `development_settings_enabled`, `adb_enabled` and `adb_wifi_enabled` to 1, connects, starts the helper, and after the call sets them back to 0. If Wi-Fi is not connected, fall back to Engine 2 at once.
- **Always armed mode:** Developer options and wireless debugging stay on, and the helper is started once and kept alive. Warn the user that some UPI and banking apps may refuse to open.
- Show a "Pause protection" button during protected calls in UPI-safe mode, because UPI apps may refuse to open until the call ends.
- After a reboot, Engine 1 is unavailable until wireless debugging is reachable again. On Android 17, ADB Wi-Fi 2.0 reconnects on trusted networks automatically.

**Engine 2, your voice**

- Accessibility service config: no window-content access, no gestures, no key events, only the minimum event types needed. Description text must honestly say it is used to hear the user's own voice during protected calls.
- Start `AudioRecord(VOICE_RECOGNITION)` from the service when a protected call becomes active; track = RECEIVER.

**Engine 3, speaker mode**

- Same as Engine 2, after switching the route to speaker (`InCallService.setAudioRoute(ROUTE_SPEAKER)` or `CallEndpoint` APIs on newer Android); track = MIXED. Only when the user asks for it.

### Speech-to-text (`stt`)

```kotlin
interface Transcriber { fun transcribe(frames: Flow<AudioFrame>): Flow<TranscriptLine> }
data class TranscriptLine(val speaker: Track, val text: String, val startMs: Long, val endMs: Long, val isFinal: Boolean)
```

- `SystemTranscriber`: `createOnDeviceSpeechRecognizer`, `EXTRA_LANGUAGE = "hi-IN"`, `EXTRA_PREFER_OFFLINE = true`, audio pushed through a `ParcelFileDescriptor.createPipe()` as `EXTRA_AUDIO_SOURCE` with encoding, sample rate and channel count set, and `EXTRA_SEGMENTED_SESSION` for a call-long session. Use partial results for speed and final results for the transcript. Check with Test D whether two sessions (caller and receiver) can run at once; if not, give the caller track to the system recognizer and the receiver track to sherpa-onnx.
- `SherpaTranscriber`: Silero VAD cuts speech segments of up to 8 s; each segment is decoded by the Whisper-Hinglish or IndicConformer model; emit one line per segment.
- `Normalizer`: Devanagari to Latin with ICU, lower-case, strip punctuation except `?`, apply the shared word table from section 8 (for example `nahin` to `nahi`), and turn spoken numbers into digits. Must produce exactly the same output as the Python `normalize.py` on the golden file.

### Detection (`detect`)

- `RulesEngine`: Kotlin port of `src/scam_rules.py`, same regexes, same negation rules, same rule ids and texts. Passes `rules_golden.jsonl` exactly.
- `CallerModel`: ONNX model from section 8, input = the last caller lines up to the model's `max_len`, output = scam probability, run after every final caller line.
- `ReceiverModel`: same, on receiver lines. Detects the user complying, for example reading out digits, agreeing to install an app or asking how much to transfer.
- `DigitGuard`: if the receiver says 4 or more digits in a row during a protected call after the caller mentioned OTP, code, PIN or CVV, raise ALERT at once.
- `Judge` (optional): Gemini Nano through the Prompt API when available, else Groq when online and enabled, with the system prompt and decisive red flags from `src/llm_judge.py`.
- `PolicyEngine`: port of `CallSession` with the thresholds from `model_config.json`. Rules and judge only raise the level; ALERT is latched; judge without a decisive red flag needs a second signal.

### Alerts and payment-app warning (`guard`)

- Status chip in the call screen: green "Protected", amber REVIEW with the reason, red ALERT.
- ALERT: full-screen red panel in our call screen, large End call button, the reason in one line, and a vibration pattern distinct from ringing. Message texts follow `app/static/app.js` (for example "Likely SCAM — hang up. Never share OTP, PIN, CVV or passwords. Call your bank on its official number.").
- Payment-app watcher: while a protected call is active, poll `UsageStatsManager.queryEvents` every second for `ACTIVITY_RESUMED` of a payment app. Start with `com.google.android.apps.nbu.paisa.user`, `com.phonepe.app`, `net.one97.paytm`, `in.org.npci.upiapp`, `com.sbi.lotusintouch`, and let the user add more. On a match, show the warning through a full-screen-intent notification.
- Family message (optional): on ALERT, send one SMS ("Scam Call Guard: \<name> may be on a scam call now") to the family contact, at most once per call.

### Data and settings (`data`)

- Room tables: `calls` (id, number, start, end, engine, final level, reasons), `lines` (call id, speaker, text, time; deleted per the retention setting), `selftest` (engine, result, date).
- No audio is stored. Debug builds may save WAV files only when the debug switch is on.

### Manifest and permissions

- Roles: dialer, call screening. Services: `InCallService` (with `BIND_INCALL_SERVICE`), `CallScreeningService`, accessibility service, foreground service type `phoneCall`.
- Permissions: `READ_CONTACTS`, `READ_PHONE_STATE`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `CALL_PHONE`, `ANSWER_PHONE_CALLS`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL`, `FOREGROUND_SERVICE_MICROPHONE`, `WRITE_SECURE_SETTINGS` (granted through ADB), `PACKAGE_USAGE_STATS` (granted through ADB or the usage-access screen), `SEND_SMS` (only if family message is on), `INTERNET` (only for the optional judge).
- Ask for each permission at the moment its feature is turned on, with a one-line reason.

### Battery and phone-brand settings

- Ask to be excluded from battery optimisation during setup.
- On Xiaomi, Vivo, Oppo and Realme, show a short guide to their Autostart and background-run settings.
- Shizuku users report Xiaomi stopping shell processes when the screen turns off. During a call the screen turns off at the ear, so Test A must include a screen-off minute.

## 8. Model work (Python side)

The model owner turns the existing Python models into two small ONNX models plus test files that the app loads from `app/src/main/assets/models/`. Start this in parallel with Phase 0; the app can use the rules alone until the models arrive.

**Deliverables handed to the app builder**

| File | Contents | Target |
| --- | --- | --- |
| `caller_model.onnx` | INT8 model scoring the last caller lines | 120 MB or less; 150 ms or less per call on a mid-range phone |
| `receiver_model.onnx` | INT8 model scoring the last receiver lines | Same |
| tokenizer files | Tokenizer for both models (or built into the ONNX graph with ONNX Runtime Extensions) | — |
| `model_config.json` | `max_len`, number of lines per window, REVIEW and ALERT thresholds, policy parameters (alpha, k), normalizer version | — |
| `normalize.py` + `normalizer_golden.jsonl` | The text normalizer and 500 input/output pairs | Kotlin output must match exactly |
| `rules_golden.jsonl` | 1,000 transcripts with the exact rule hits from `src/scam_rules.py` | Kotlin output must match exactly |
| `model_golden.jsonl` | 200 inputs with expected probabilities | Kotlin within 0.01 |
| `eval_calls/` | 50 held-out ICFD calls (normal, scam, cross-domain) as text for the end-to-end test | — |

**Step 1. Make training text look like phone text.** The phone produces Roman text by transliterating Devanagari STT output, which spells words differently from ICFD (for example `nahin` against `nahi`). Build `normalize.py` with PyICU using the same rules as Android (`Devanagari-Latin; Latin-ASCII`), plus a shared word table. Create "phone-like" copies of the training text: Roman Hinglish → Devanagari (AI4Bharat IndicXlit) → ICU back to Latin → the word table. Also keep the existing ASR-noise augmentation.

**Step 2. Distil the caller model.** Teacher = the 3-model ensemble plus the turn model; their averaged scores are the soft labels. Student = a smaller encoder: start from `l3cube-pune/hing-roberta` cut to 6 layers, with its vocabulary trimmed to the tokens that appear in ICFD and its paraphrases (multilingual vocabularies are a large share of the weights, and research shows trimming about half keeps accuracy). Train on windows of the last 1–4 caller lines, original and phone-like text mixed.

**Step 3. Train the receiver model.** ICFD has receiver lines (`Customer:`). Positives = receiver lines in scam calls after the verdict flips that show compliance (giving digits or details, agreeing to install, asking how to pay); label them with the LLM judge plus manual review of at least 300 examples. Negatives = receiver lines from normal calls and refusals ("main OTP nahi dunga"). Add LLM paraphrases in the same three styles used for the turn model.

**Step 4. Export and shrink.** Export with Optimum to ONNX, quantise to INT8 with ONNX Runtime (try dynamic first; use static quantisation with calibration text if accuracy drops), and check that ONNX outputs match PyTorch on the golden set.

**Step 5. Set thresholds.** On held-out validation normal calls: ALERT at 1 % or fewer of calls, REVIEW at 5 % or fewer, same method as the turn model. Write them into `model_config.json`.

**Step 6. Report.** Test-split ROC-AUC for teacher and student, paraphrase robustness, false alerts on normal calls, and size and latency on one real phone. Acceptance: student ROC-AUC within 0.02 of the teacher on phone-like text.

**If time runs short:** ship the rules and the current turn model only, exported to ONNX with vocabulary trimming and INT8, and skip the receiver model. The app works with rules alone.

## 9. Testing plan

Every milestone ends with its tests passing on a real phone, not only in the emulator: the emulator has no real calls and cannot test capture.

**Test levels**

| Level | What | How | Pass condition |
| --- | --- | --- | --- |
| Unit | Rules, Normalizer, PolicyEngine, DigitGuard, protection decision | JUnit on the golden files from section 8 | 100 % match for rules and normalizer; policy decisions match Python on 50 replayed calls |
| Model parity | ONNX models in Kotlin | `model_golden.jsonl` | Every probability within 0.01 |
| Pipeline | Audio to verdict without a call | Feed WAV fixtures (recorded in Phase 0 plus TTS-read ICFD calls) into the Transcriber and Detector | Same level as expected for at least 9 of 10 scam and 9 of 10 normal fixtures |
| UI | Call screens, settings, onboarding | Compose UI tests with fake `Call` objects | All flows in section 3 complete without crashes |
| Device | Real calls on each phone in the matrix | Manual script below | Acceptance table below |

**Real-call test script.** Two teammates, two phones. The caller reads a held-out ICFD conversation aloud from `eval_calls/` (use the web demo's replay list for the IDs), the receiver answers as in the transcript. Do 10 scam calls (including 3 cross-domain) and 10 normal calls per main phone. Use the dataset's existing scripts only; do not write new scam scripts.

For each call record: engine used, first REVIEW and ALERT time, correct or not, false alarm or not, the transcript the app produced, battery drop, and phone temperature after the call.

**Safety and edge cases (all must pass)**

- [ ] Emergency numbers are never protected or changed: checked by unit test and an emulator call (`adb emu gsm call 112`). Never place a real call to an emergency number to test the app.
- [ ] A saved contact's call is never captured (check the debug log).
- [ ] Force-crash our call UI during a call: Android falls back to the built-in phone app and the call continues.
- [ ] Second incoming call during a protected call: hold, swap and end work.
- [ ] Bluetooth headset and wired earphones: call works; capture engine reports what it can and cannot hear.
- [ ] Screen off at the ear for 1 minute: capture keeps running.
- [ ] Wi-Fi off during an Engine 1 call start: the app falls back to Engine 2 within 2 s and says so.
- [ ] Reboot: the app starts, Engine 1 shows "needs Wi-Fi to re-arm", calls still work.
- [ ] UPI-safe mode: after a protected call ends, Developer options are off and Google Pay opens.
- [ ] Dual SIM: calls on both SIMs are detected and protected.
- [ ] Airplane mode and no network: no crash.

**Acceptance targets for the demo**

| Measure | Target |
| --- | --- |
| Scam calls reaching ALERT (main demo phone, Engine 1) | 8 or more of 10 |
| Normal calls with a false ALERT | 1 or fewer of 10 |
| Time from the scam request being spoken to ALERT | 5 s or less (stretch goal 3 s) |
| Battery used by a 10-minute protected call | 5 % or less |
| App crashes during the 20 test calls | 0 |

Record every result in a shared sheet. Report honestly, including failures: the real-call numbers are the project's most valuable new result.

## 10. When something fails

Find the symptom, try the checks in order, and apply the fallback if the checks do not fix it. Write every failure and its fix into `docs/ISSUES.md` so the agent does not repeat it.

| Symptom | Likely cause | Check | Fix or fallback |
| --- | --- | --- | --- |
| Recording is silent (all zeros) | Android silenced the app's microphone during the call, or the OEM blocks that audio source | Silence watchdog log; `AudioRecord.getActiveRecordingConfiguration().isClientSilenced()`; play the debug WAV | Switch to the next engine automatically; record the phone model in the self-test table |
| Engine 1: pairing code rejected | Code expired (it lasts about 60 s) or the phone left the Wi-Fi network | Is Wireless debugging still on? Same Wi-Fi? | Re-open "Pair device with pairing code" and enter the new code at once |
| Engine 1: helper will not start | Developer options were switched off, Wi-Fi changed, or the phone rebooted | Kadb connection error in the log | UPI-safe mode re-arms on Wi-Fi; otherwise use Engine 2 for this call and show "Clean capture needs Wi-Fi" |
| Engine 1: helper dies when the screen turns off | Brand battery manager (common on Xiaomi) | Does capture stop 10–30 s after the screen goes off? | Brand Autostart and No restrictions settings; keep a partial wake lock during protected calls; if still failing, Engine 2 on that brand |
| Engine 1: downlink works but uplink is silent (or the reverse) | Phone's audio HAL supports only some sources | Test A per track | Use `VOICE_CALL` (mixed) if it works, else downlink plus Engine 2 for the user's voice |
| UPI or bank app refuses to open ("developer options enabled") | NPCI 2025 app security rules | Is Developer options on? | UPI-safe mode (default); during a call, the "Pause protection" button switches Developer options off |
| UPI or bank app warns about accessibility | Bank app blocks active accessibility services | Does it go away with our service off? | Our service is off except during protected calls on Engine 2; keep its config minimal; tell the user which apps react |
| Accessibility switch greyed out | Android 13+ restricted settings for sideloaded apps | App info > three-dot menu | Tap "Allow restricted settings", then retry |
| Play Protect blocks the install | Sideloaded app asking for accessibility in India | Install method | Install from Android Studio or with `adb install`; do not install by sending the APK over chat apps |
| "Set as default phone app" dialog does not appear | Role already held, or the phone's settings app hides it | `RoleManager.isRoleHeld` | Open Settings > Apps > Default apps > Phone app; if still impossible, Lite mode |
| Calls ring but our screen does not show | Full-screen intent permission missing (Android 14+), or battery restriction | Notification settings for our app | Ask for `USE_FULL_SCREEN_INTENT` with `canUseFullScreenIntent()`; remove battery restrictions |
| Speech recognizer returns `ERROR_LANGUAGE_UNAVAILABLE` or nothing | Offline Hindi pack not installed, or `EXTRA_AUDIO_SOURCE` not supported | `isOnDeviceRecognitionAvailable()`; Test D | Prompt to download Hindi offline speech; otherwise switch to `SherpaTranscriber` |
| Transcript is in Devanagari | Transliteration step skipped | Normalizer unit test | Route every line through the `Normalizer` before detection |
| Transcript is poor (wrong words) | Noise, call codec quality, speaker mode | Listen to the debug WAV | Sherpa with Whisper-Hinglish; on speaker mode keep the phone 20–30 cm away; rules still work on keywords |
| Too many false ALERTs | Phone text differs from training text, or thresholds too low | Collect the transcripts of the false alarms | Check the normalizer; raise the ALERT threshold in `model_config.json`; send the transcripts back for retraining |
| Scam calls not detected | STT missing the key words, or model too weak on real speech | Compare the transcript with what was said | Check rules on the transcript; enable the judge; collect the case for retraining |
| Warning arrives late | STT waits for long segments, or the model runs on every partial result | Timing log per stage | Shorter VAD segments; run rules on partial results and models on final results |
| Phone gets hot or battery drains fast | Model too large, running too often | Timing and battery logs | Use the INT8 model; run at most once per final line; skip the judge on battery saver |
| App crash during a call | Bug in our call UI | Logcat, Android vitals | Android falls back to the system phone app; fix and add a regression test |
| Gemini Nano unavailable | Phone not supported or model not downloaded | ML Kit `checkStatus()` | Use Groq if enabled, else run without the judge |
| Groq judge errors or slow | No internet, rate limit | HTTP status | The judge is optional: continue with the other layers and retry after 9 s, like `JUDGE_RETRY_SECONDS` |

**General debugging steps**

1. Reproduce on one phone with debug audio saving on.
2. Look at each stage in order: was audio captured, was it transcribed, was it normalised, what did each layer score.
3. Fix the earliest stage that went wrong; later stages cannot repair it.
4. If a platform limit is the cause (not a bug), document it and rely on the fallback. Do not try to bypass Android security beyond what this guide describes.

## 11. Working with agentic coding tools

Agents write Android code quickly but cannot see a real call. Keep every task small, give the agent the exact interfaces from section 7, and test each step on a phone yourself before the next task.

**Repo setup**

- A new Git repo `scam-call-guard-android` (separate from the Python repo), with `docs/BUILD_GUIDE.md`, `docs/VERSIONS.md`, `docs/ISSUES.md` and `AGENTS.md`.
- Commit after every working step, so a bad agent change can be undone with `git revert`.
- Never commit `local.properties`, keystores, `.env` or any API key. Put the optional Groq key in the app's settings screen, entered by the user, not in code.

**`AGENTS.md` text** (copy as is)

```markdown
# Rules for coding agents
- Read docs/BUILD_GUIDE.md sections 1-5 before any change, then the milestone named in the task.
- Kotlin + Jetpack Compose only. No Flutter, React Native or Java UI code.
- Use the interfaces in BUILD_GUIDE section 7 exactly; do not rename them.
- Never claim something works on a call unless a human tested it on a phone. Say "needs phone test".
- Never hide failures: silent audio, missing permissions and engine errors must be logged and shown.
- Never upload audio or transcripts. The only network call allowed is the optional judge.
- Never touch emergency calls. Never store call audio outside debug builds.
- Do not add libraries not listed in BUILD_GUIDE section 5 without asking.
- After each change: build, run unit tests, and list what must be tested on a real phone.
```

**Prompt template for each task**

```text
Milestone M<n>: <name>.
Context: docs/BUILD_GUIDE.md section <x> (read it now).
Goal: <one sentence>.
Files you may change: <list>.
Done when: <the done-check from section 12>.
Do not: change other modules, add new libraries, or remove existing tests.
Finish with: a summary of changes, commands to build and test, and a phone test checklist.
```

**Example first prompt**

```text
Milestone M1: Phase 0 test kit.
Context: docs/BUILD_GUIDE.md sections 4, 5 and 6.
Goal: a debug-only Android app with one screen and buttons for Tests A-E, a log view and a
"Share results" JSON export, exactly as described in section 6.
Files you may change: everything under testkit/.
Done when: it builds, installs with adb install, and Tests B and D run on an emulator
(A, C and E need a real phone).
Do not: build the full phone app yet.
```

**What agents get wrong in this project (watch for it)**

- Using `MediaRecorder` with `VOICE_CALL` from the app process. It records silence on Android 10+; only the shell helper or accessibility path works.
- Forgetting that a default phone app must handle all calls, so saved-contact calls break.
- Inventing APIs (for example a public "get call audio" API). Ask the agent to link the official Android reference page for every new API it uses, and check it.
- Running the model on the main thread, causing the call screen to freeze.
- Writing scam-detection logic from scratch instead of porting the rules and thresholds from the Python repo.
- Marking a task done after an emulator run. Engines, STT on calls and alerts need a real phone.

**Review checklist before accepting an agent change**

- [ ] Builds without warnings about deprecated telecom APIs.
- [ ] Unit tests pass, and none were deleted or weakened.
- [ ] No new permission or library without a reason in the commit message.
- [ ] Phone test done for anything touching calls, audio, STT or alerts.

## 12. Milestones, risks and the demo

The build takes about 8–10 weeks for one app builder working part time, with the model owner in parallel. Each milestone ends with its done-check passing on a real phone.

| # | Milestone | Owner | Effort | Done-check |
| --- | --- | --- | --- | --- |
| M1 | Phase 0 test kit and results table | App builder + both | 1 week | Results table filled for every team phone; engine and STT defaults decided |
| M2 | Phone app core: role, call screens, dial pad, call log, Lite mode | App builder | 2 weeks | Daily use for 3 days on one phone with no missed or broken calls; emergency test passes |
| M3 | Protection decision and capture engines with self-test and silence watchdog | App builder | 1.5 weeks | Protected calls produce correct WAV tracks on the main phone; fallback works when Wi-Fi is off |
| M4 | Speech-to-text and Normalizer | App builder | 1 week | Live transcript on screen during a call; normalizer golden test 100 % |
| M5 | Rules, models and PolicyEngine | Both | 1.5 weeks | Rules and model golden tests pass; replayed ICFD calls give the same levels as Python |
| M6 | Alerts, payment-app warning, after-call summary, settings | App builder | 1 week | All flows in section 3 work on the phone |
| M7 | Real-call evaluation and fixes | Both | 1 week | Acceptance targets in section 9 measured and written up |
| Parallel | Model work (section 8) | Model owner | 3–4 weeks | Deliverables table complete |

**Main risks**

| Risk | Effect | Plan |
| --- | --- | --- |
| Engine 1 blocked on the team's phones | Only the user's own voice is heard | Engine 2 + receiver model + DigitGuard; demo Engine 3 for both sides |
| Google restricts loopback ADB in a future Android update | Engine 1 stops working | Engines 2–3 already built; the app keeps working with fewer features |
| Real speech is very different from synthetic text | Lower accuracy than reported on ICFD | Collect consented real-call transcripts from the team, retrain, report honestly |
| UPI apps block the phone | Users uninstall | UPI-safe mode default; test in Phase 0 |
| Agent-written code that only works in the emulator | Late surprises | Phone test after every milestone |

**Privacy and legal (keep it simple and honest)**

- India's Digital Personal Data Protection Act 2023 applies to personal data such as call content. Give a clear notice at setup, ask for consent, process only on the phone, and let users delete everything in one tap.
- The caller's voice is personal data too. Since nothing leaves the phone and nothing is stored as audio, the risk is low, but state in the app and the report that it is a research prototype.
- Test only with team members who agreed in writing, and use the dataset's scripts for scam role-play. Never call real scammers back, and never test on people who did not agree.
- Ask the college supervisor whether the project needs ethics approval for the real-call tests.
- ICFD-31k responsible-use terms: defensive research only; do not publish generated scam scripts.
- This section is not legal advice.

**Demo checklist**

- [ ] Two charged phones, the main one with Engine 1 armed, on the venue Wi-Fi (check it allows device-to-device traffic, or use a phone hotspot).
- [ ] Debug screen hidden; release build installed.
- [ ] Script 1: a normal delivery call stays green.
- [ ] Script 2: a bank KYC scam goes to REVIEW, then ALERT when the OTP is asked for.
- [ ] Script 3: while on an unknown call, open Google Pay and show the payment-app warning.
- [ ] Script 4: switch to Lite mode in settings and show the speaker-protection path.
- [ ] Backup: a screen recording of each script in case the venue network fails.
- [ ] Slides with the real-call results from section 9, including failures.

**Future work**

- iPhone: the app cannot hear calls or read the caller's number, but can label numbers with Live Caller ID Lookup, block known scam numbers with a Call Directory extension, and offer "Protect" via Control Center for a manual merge with a protection line.
- Shared scam-number list built from users' reports.
- A cloud protection line for phones where no engine works.

## 13. References

Official documentation and source code to read while building. Platform rules change; check each page's date before relying on it.

**Android platform**

- [InCallService](https://developer.android.com/reference/android/telecom/InCallService): building a default phone app
- [RoleManager](https://developer.android.com/reference/android/app/role/RoleManager): asking for the phone and call-screening roles
- [CallScreeningService](https://developer.android.com/reference/android/telecom/CallScreeningService): Lite mode
- [MediaRecorder.AudioSource](https://developer.android.com/reference/android/media/MediaRecorder.AudioSource): `VOICE_DOWNLINK`, `VOICE_UPLINK`, `VOICE_RECOGNITION`
- [Sharing audio input](https://developer.android.com/media/platform/sharing-audio-input): who may use the microphone during a call (the accessibility exception)
- [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer) and [RecognizerIntent](https://developer.android.com/reference/android/speech/RecognizerIntent): on-device recognition, `EXTRA_AUDIO_SOURCE`, `EXTRA_SEGMENTED_SESSION`
- [ICU Transliterator](https://developer.android.com/reference/android/icu/text/Transliterator): Devanagari to Latin
- [Android developer verification](https://developer.android.com/developer-verification): rules for installing apps outside Google Play

**Libraries and source code to learn from**

- [dadb](https://github.com/mobile-dev-inc/dadb): Kotlin ADB client (Kadb is a fork that adds wireless pairing)
- [Shizuku](https://github.com/RikkaApps/Shizuku): reference for wireless-debugging pairing through a notification and for running code as the shell user
- [scrcpy](https://github.com/Genymobile/scrcpy): reference for a shell-user `app_process` server that records audio
- [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx): offline speech-to-text and VAD on Android
- [ONNX Runtime mobile](https://onnxruntime.ai/docs/tutorials/mobile/): running and quantising models on Android
- [ML Kit GenAI](https://developers.google.com/ml-kit/genai): Gemini Nano Prompt API

**Models and data**

- [HingRoBERTa](https://huggingface.co/l3cube-pune/hing-roberta): base model of the current detectors
- [Whisper-Hindi2Hinglish-Swift](https://huggingface.co/Oriserve/Whisper-Hindi2Hinglish-Swift): speech-to-text in Roman Hinglish
- [IndicXlit](https://github.com/AI4Bharat/IndicXlit): Roman to Devanagari transliteration for training data
- [fraud-detection-pipeline](https://github.com/HemanthM2006/fraud-detection-pipeline): the existing Python detector, its rules, thresholds and web demo
