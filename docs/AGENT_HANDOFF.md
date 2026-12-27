# Scam Call Guard — Phase 6 rules-only trial

**Current checkpoint** — [Account handoff](ACCOUNT_HANDOFF.md). The 0.6.1 update and setup are complete. Caller-only results are pending. The installation instructions below are historical.

Current focus is speech accuracy before continuing detection tests. Tests 2, 2B and 2C are recorded in DETECTION.md. The owner confirmed substitution errors with both voices. Version 0.6.1 has an optional offline comparison in debug review. It has passed the [synthetic check](SPEECH.md) and needs an in-place OnePlus update and phone retest. Version 0.6 is the last confirmed phone installation. Do not infer that suggestions affect rule inputs.

The owner approved Phase 6. The Phase 5 retest and cleanup finished. See [the measured results](PHASE5_RESULTS.html). All six review entries were confirmed, including two extra turns. The owner cleared review and turned off temporary trial and debugging settings.

Resume with [Phase 6 checks](DETECTION.md). Version 0.6 is installed on the OnePlus. The first benign call passed. Group settings by menu path and wait for the owner after each test. Commit locally on android-app only. Do not push, open a PR or begin Phase 7. Preserve the nested untracked checkout and private recordings.

## Archived Phase 5 instructions and history

The following snapshot predates the completed retest. Its next steps and phase restrictions are historical.

**Resume here.** Open the existing Windows workspace at `C:\WorkSpace\scam-call-guard-android` on branch `android-app`. The updated debug APK is already installed. The next action is to confirm the unplugged test setup with the owner. **Do not start Phase 6, push, open a PR, reinstall, or ask for a call yet.** This is a snapshot at code commit `d8a6703`. Later user instructions and observations supersede it.

## First message for the new agent

> Continue Phase 5 only. Read AGENTS.md, docs/AGENT_HANDOFF.md, BUILD_GUIDE sections 1–5 and 7 speech, SPEECH.md and both results pages. Check the local branch and preserve all local work. Resume the pending phone retest one step at a time. Do not start detection or push. Ask me to confirm the Step 2 setup before giving the call instructions.

## Where the owner stopped

- Real OnePlus 6T (ONEPLUS A6010), Android 11, API 30. Debug app `com.scamcallguard.demo` v0.5. At installation the app was the default dialer, accessibility service enabled and bound, microphone and contacts granted. The activity opened successfully.
- Step 1 confirmed by owner after installation. “Offline model and VAD verified” was visible, **After-call review · Debug** enabled, **Save debug WAV files** off, phone still connected. No updated live call yet.
- **Step 2 requested, no confirmation received.** Ask the owner to turn USB debugging off, unplug, switch Wi-Fi off, keep mobile data on and disconnect all headphones/Bluetooth audio. Keep app settings unchanged. Wait for confirmation. A chat-account switch does not establish phone state. If the app process restarted, verify review is still enabled before calling. The switch resets on process exit.
- For the trial use Full phone mode, accessibility service, offline model, automatic capture with consented and listening-confirmed Speaker fallback, boost, balancing and the dim touch guard. Verify these if uncertain. Product defaults stay off. No debug WAV for this test. The owner changes protected settings, makes calls and rates results. The agent handles code, local builds, diagnostics and reports.

## Live retest after Step 2

Give **one user action at a time**, waiting for a reply. Confirm both adults consent to speakerphone and local transcription. Use a cooperating ordinary unsaved, untrusted number in private. No actual transactions, secrets, emergency or financial calls. Have the script ready before dialing.

1. Ask for one fresh scripted call. Expect automatic Speaker mode with audio active and no detection. Use **Dim screen & guard touches**. Keep the display awake. Do not power-lock. If capture fails or shows Not protected, document the exact state and stop scoring that run. Ask before changing code in response to a failure.
2. Alternate these lines exactly once, allowing each final result to appear before the next turn. Wait for the fourth result if possible, then hang up. The new review can finish queued audio after hang-up. Keep the phone unplugged.

| Turn | Assigned reader | Ten-word reference prompt |
|---|---|---|
| 1 | Owner | Aaj subah maine ghar par chai banayi aur nashta kiya. |
| 2 | Caller | Kal shaam hum sab park mein thodi der ghoomne gaye. |
| 3 | Owner | Mere dost ne mujhe aaj ek bahut achhi kahani sunayi. |
| 4 | Caller | Aaj raat hum ghar par milkar khana banayenge aur khayenge. |

3. Before any further call, go to **Settings → Speech engine → Review last call**. Wait for queued processing to finish. Check for an interruption, missing endings, clipping, access to End call, and delays. The secure dialog blocks screenshots. Do not force-stop, reinstall, change speech settings or start another call before scoring. Review is in RAM only. Clearing, disabling, another call or process exit removes it.
4. Ask for counts and overall accuracy rating only. Use the [worksheet](PHASE5_RESULTS.html). Score by assigned turns, never infer speakers from MIXED audio. Align words even if one utterance spans multiple segments. Count same-sounding spelling variants as present. Separate omitted words from substitutions and extra words. Each reader has 20 reference words if read verbatim. Omission rate = omissions / actual reference words × 100. If the reference or output is incomplete, mark unscored and explain. Keep rehearsals out. Four segments alone do not prove four correct sentences.
5. After review, ask the owner to reconnect just for diagnostics, enable USB debugging and choose File Transfer. Keep wireless debugging off. Identify the device again. Use only the latest call's time window and timing metadata. Compare delay per final segment and mean with baseline. If logs have rotated, report missing measurements. Never collect an unrelated call or paste raw logs containing private information.
6. Record aggregate results, owner rating and limitations in [PHASE5_RESULTS.html](PHASE5_RESULTS.html) and unresolved issues in [ISSUES.md](ISSUES.md). Clear review after scoring. Have the owner turn off review, speech, automatic capture, speaker fallback and debugging outside trials. Build, test, commit relevant changes, report changed files, results and remaining phone checks. **Stop and wait for explicit approval.**

## Measured evidence and limits

### Phase 4 — [full results](PHASE4_RESULTS.html) and [capture guide](CAPTURE.md)

| Test | Observation on this phone |
|---|---|
| Ordinary calls | Owner reported clear two-way audio. Incoming banner was redesigned and in-call keypad lowered. Other devices, dual-SIM variations and every call-control edge case still need phone tests. |
| Your voice | Early clips A/B rated silent. Clip I contained only quiet local speech. Boost improved J/K without reported distortion, still a little quiet. A microphone signal alone cannot establish caller capture. |
| Speaker | Remote counting clear in D/E. L–N confirmed both sides could be heard with a quieter near voice. Speaker uses one MIXED stream, never reliable speaker separation. |
| Clean capture | Pairing and a signal check occurred. Separate caller and receiver capture remains unverified. A later trial failed with “Source 3 failed to start.” Short self-tests do not establish full-call capture. Avoid choosing clean capture automatically on signal alone. |
| Actual screen lock | Failed. Clip O retained about 32 seconds of a 101-second session. The owner heard a jump. Android silenced capture for about 69 seconds. True lock or silenced audio must show “Not protected”. |
| Dim workaround | Clip P was continuous. The guarded near-black display stays awake and suppresses accidental touches. It does not solve actual screen-off capture. Use Back or hold to restore controls. |
| Wi-Fi off | After fixes, speaker fallback engaged automatically with permission. Clip Q was clear and better balanced. |
| Long guarded test | Clip R had 197.14 s of audio during 197.234 s of recording on a 198.04 s call. Peak 13215, RMS 673.35, zero samples 8.29%. Both voices clear throughout on full playback, local volume still a concern. No reported jumps or excessive noise. |
| UPI-safe | Developer options turned off automatically after the tested call and PhonePe opened without warnings. No payment was made. This does not establish compatibility with every app. |

### Phase 5 — [speech instructions](SPEECH.md) and [results](PHASE5_RESULTS.html)

- Android 11 uses local sherpa-onnx Whisper-Hinglish with Silero VAD. The injected system recognizer path requires a supported Android 13+ phone and offline Hindi pack. That path needs phone testing. Do not use cloud speech.
- Original consented Clip R replay on the phone produced 32 MIXED finals in 73.599 s. Owner reported many missed words in the first minute, clearer sentence openings after about 81 s and roughly one or two words missing per section then. No separate counts for that unscripted clip.
- Original latest scripted call only, excluding two rehearsals. Four final delays in milliseconds were 4660, 2547, 2697 and 3278, mean 3295.5. Logs confirmed a fourth result, but its wording was unavailable. Approximate visible matches were 16/20 owner and 7/10 caller. The other ten caller words are unscored. Differences include substitutions. No exact omission rate can be derived.
- Updated decoder preloads the model, retains audio context near boundaries, levels accepted speech and improves long-segment splitting. Updated replay gave 35 MIXED finals in 62.943 s, 14.5% less elapsed time. Silence, constant input and seeded noise fixtures each returned zero lines. These controlled inputs do not establish performance for all noise. Live delay and accuracy improvements **need phone test**.
- Debug live UI shows the latest line and keeps controls visible. Opt-in review stores final lines, timing, track and interruption status for the latest call in memory. Hang-up stops the recorder and permits queued decoding when enabled. No release review. Delay runs from segment end to recognition result. No scam detection.
- Normalizer **unverified**. Android ICU transliteration, lowercase, punctuation cleanup except question marks and whitespace cleanup exist. At implementation the shared normalize.py and normalizer_golden.jsonl were missing. Recheck before future work. Do not guess mappings, spoken numbers, models or thresholds.

## Project map and decisions

The owner’s phase numbers differ from the labels in [AGENT_PROMPTS.md](AGENT_PROMPTS.md). Use the owner’s numbering. [BUILD_GUIDE.md](BUILD_GUIDE.md) governs architecture, interfaces, behavior and libraries, subject to explicit owner corrections. Read sections 1–5 and the current milestone before changes. Use design/ for visuals and reference/ for the Python and demo behavior. Verify current assets instead of assuming the initial audit is current.

| Owner phase | Work and pointers |
|---|---|
| 0 | Audit, Stitch inventory, constraints and gaps in [AUDIT.md](AUDIT.md), [VERSIONS.md](VERSIONS.md) and [ISSUES.md](ISSUES.md). Owner allowed development before final device defaults. |
| 1 | Debug test kit in testkit/ and [TESTKIT.md](TESTKIT.md). The earlier non-speech hallucination motivated VAD and negative tests. |
| 2 | Approved native Compose screens, themes, motion, accessibility/layout states and debug Demo. See [DEMO.md](DEMO.md). Preserve approved design. No fake data outside debug demo. |
| 3 | Real Android Telecom, InCallService, dialer and screening roles, Lite mode, call controls, second call, keypad, contacts, call log, SIM handling and eligibility. See telecom/ and [PHONE.md](PHONE.md). To restore the previous dialer use Android Settings → Apps → Default apps → Phone app. |
| 4 | capture/ plus app controller, three capture methods, wireless pairing/helper, self-test, watchdog, fallback and UPI-safe mode. See measured limits above. |
| 5 | **Current.** stt/src/main/kotlin/speech/Speech.kt and app/src/main/kotlin/demo/ files LiveSpeech.kt, ProtectionController.kt, CallActivity.kt, SpeechSetup.kt and PhoneActivity.kt. Debug and release variants of CallReview.kt. Regression tests in SpeechTest.kt, SpeechReplayTest.kt and GuardScreenTest.kt. |
| 6 | **Not authorized yet.** Rules, ONNX caller/receiver, DigitGuard, optional judge and PolicyEngine. Use exact references and golden tests. Missing models mean clearly labeled rules-only mode with plug-in points. |
| 7 | Future alerts, vibration, payment-app warning, family SMS, summary, settings, Room, retention and deletion. |
| 8 | Future integration, release cleanup, evaluation and CSV export, guide section 9 coverage. Module names detect/, guard/ and data/ do not establish completed features. |

### Owner constraints

- Native Kotlin, Jetpack Compose, coroutines/Flow. Keep guide section 7 interfaces exact. Ask before libraries outside section 5 except navigation-compose. Preserve light/dark, large text, tablet layouts and system reduced motion. No dead controls or invented success states.
- Never touch emergency calls. Never analyze saved contacts or trusted numbers. No “All calls” setting. Show errors, permission failures and silence honestly. No claim of protection from a speech or audio signal. Mark untested checks “Not run” or “needs phone test”.
- Never upload audio. Never save release audio. No transcript uploads during this phase. The only future network exception is optional Groq in the detection phase, off by default, clear consent, user-owned API key, transcript text only. No embedded keys. Never request pairing codes in chat.
- No raw recordings, transcripts, private screenshots, device serials, keys or model downloads in commits or reports. Prior consent applied to local Clip R replay. Keep private files local. Never delete the owner’s recordings without authorization. Avoid Gradle clean while private test files remain under build/.

## Reproducible local workflow

Windows PowerShell, JDK 17, Gradle wrapper 9.8.2, AGP 9.5.3, Kotlin 2.4.20, minSdk 30 and compile/target 37 per VERSIONS.md. Check local configuration on a different PC. Model installation and private replay commands are in SPEECH.md. Account switching alone does not require reinstalling.

```powershell
git status -sb
git remote -v
git log -10 --oneline
git log --oneline origin/android-app..HEAD
.\gradlew.bat --offline assembleDebug :app:assembleRelease test :app:assembleDebugAndroidTest
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
# Set $serial locally to the intended device. For timing only, set $since
# to the latest call start in device time, MM-DD HH:mm:ss.mmm.
& $adb -s $serial logcat -d -T $since -s GuardSpeech:I | Select-String 'final=true.*delayMs='
# Only if a fresh installation is required and the phone is idle
& $adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
```

Last code build succeeded for debug and release. 44 debug unit tests passed. Isolated emulator runner reported OK (13 tests). Model/fixture-dependent cases can skip on emulator. Three phone speech instrumentation tests passed with the local fixture. Use a separate emulator for general instrumentation. Instrumentation can disrupt the phone accessibility service. Verify roles, binding and microphone permission after installing. Never run instrumentation during a call.

## Git and account transfer

Remote [HemanthM2006/fraud-detection-pipeline](https://github.com/HemanthM2006/fraud-detection-pipeline.git), branch `android-app`. Before this handoff there were 17 local commits. The locally cached origin/android-app pointed to `d47f16f`. Seven commits followed it locally. The tracking reference was not refreshed from GitHub. This handoff adds another commit. No push or PR requested now.

| Commit | Purpose |
|---|---|
| 0870b14 | Guarded display, mixed leveling and two-way fallback |
| b121430 | Final Phase 4 results |
| cbbe634 | Silero gating and private replay |
| 32615a5 | Live offline speech, timing and lock handling |
| cecc491 | Constant-input regression, owner feedback and scoring |
| bcc53c9 | Speech boundaries and decoder preload |
| d8a6703 | Pinned controls and opt-in debug review |

Use the same local checkout including its .git directory. A fresh clone from GitHub alone will omit unpublished work. The untracked nested fraud-detection-pipeline/ directory was already present. Do not stage, delete, move or overwrite it. Stage explicit relevant paths, inspect the staged diff and use meaningful local commits. Preserve unrelated changes. At the end, when the owner requests publication, verify remote history, target branch and privacy before pushing and opening a PR. Never force-push over collaborator work.
