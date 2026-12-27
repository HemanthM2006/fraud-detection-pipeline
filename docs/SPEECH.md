# Phase 5 speech trial

## Phase 6 · 0.6.3 debug

Test 3A on 0.6.2 showed live delays of 4028, 3778, 3560, 1761, 1456 and 1395 ms (mean 2663 ms). The owner confirmed four unchanged rechecks. See DETECTION.md for accuracy and negation errors.

Settings → Speech engine → Offline model → After-call review · Debug → Fast offline trial · Debug. This opt-in trial sets Whisper tailPaddings to 500, keeps the entire VAD segment and runs once. Financial retries and fast mode are mutually exclusive. Disable fast mode to restore default padding. Both switches reset with review off or process exit. Live output and rules use the first decode immediately. Standard-mode suggestions now appear only in review. Retries can still delay subsequent turns. Review timing includes any retry.

The emulator replay below now tests both modes. Fast returned 20/20 speech samples and 11/16 exact first-pass targets versus standard 9/16 (10/16 after suggestions). Fast gained one OTP and two CVV hits but lost one UPI PIN hit versus the original. Password remained 1/2 on first pass and the normal review recovered the other. No new ordinary-control terms or noise lines. Whole replay times in two runs were 7226 and 7350 ms fast versus 10814 and 10709 ms standard with retries. These include model setup and are not phone latency. Padding was selected using this small tuning set. The 400 setting dropped a sample. Independent phone validation remains necessary.

Repeat Test 3A with the same consenting caller, order and speaker setup. Compare exact targets, verbs, negation, unexpected matches, dropped words and live delay. Check ordinary speech separately. Keep WAV saving off. Clear review and restore temporary settings after testing. Needs phone test.

## Phase 6 · 0.6.2 debug (needs phone test)

Keep the 0.6.1 settings below. This build also joins partially spaced OTP and CVV and retries phrases with two context cues even when the verb was lost. The normal English retry still has to agree on surrounding words to suggest a sentence. If there is no correction, a single explicit credential from the English pass can appear separately as “Possible”. An unresolved phrase of up to four seconds can receive one more English pass on a 0.8× copy. This changes pitch and duration and can increase latency. No additional audio is stored. A possible term says nothing about the speaker, verb or negation. Rules still use only the original.

On the same synthetic tuning set, the original got 9/16 exact targets, sentence suggestions brought that to 10/16 including one password, and one additional OTP appeared only as a possible term. No additional PIN or CVV. Four ordinary controls produced no suggestions or hints and three noise controls returned no lines. Replacing the normal retry with the slower one lost the password correction. The combined version preserves it. These samples are not independent validation.

Phone checks, one at a time. First verify version and offline model after an in-place update. Next compare matched Hindi, English and mixed reminders from one consenting caller, then ordinary speech separately. Count exact words, sentence suggestions and possible terms separately. Check negation, delay, unexpected matches, clipping and call controls. Keep WAV saving off. Clear private review and restore temporary switches after testing.

### 0.6.1 OnePlus follow-up

Two sets of four live screenshots showed one exact target in eight assumed Test 2C turns. Displayed delays were 2117, 1433, 2365, 2253 and 1937, 1169, 1702, 2202 ms (mean 1897 ms). The earlier four-turn mean was 1188.5 ms. These are different calls, so the difference cannot be attributed solely to retries. The owner reported good conversational Hindi separately. Hindi–English switching is a plausible issue, but both apparent PIN lines also lost the Hindi negation. Check matched Hindi, English and mixed prompts before drawing conclusions. See DETECTION.md for aggregate counts.

## Phase 6 · Financial vocabulary trial (0.6.1 debug)

In Settings → Speech engine choose Offline model, enable After-call review · Debug, then Check financial terms · Debug. Both switches start off. Turning off review clears both. Use a private, consented trial only. Keep WAV saving off. Follow the OnePlus capture precautions below.

The original decoder still supplies every rule input. The experiment joins individually spelled letters for four initialisms and can request one extra English decode of the same VAD-approved audio on the same offline model. Short segments (up to five seconds) qualify when a request verb lacks a credential or a negated credential lacks a recognized verb. The second pass can add latency. A proposed change needs agreement on surrounding words and must preserve numbers and negations. A second decode can make mistakes too. The live view labels suggestions and the secure review keeps the original alongside them in memory. No automatic phonetic replacement table, new model or network request.

Repeat Test 2C with only the consenting caller reading the same four reminders once. Score the original and suggested keyword, verb and negation separately per turn. Count unchanged lines in both totals. Record displayed delays and unexpected matches. Compare ordinary speech for spurious suggestions. Clear review and disable trial settings afterward. No scoring of scam calls until approved evaluation scripts are supplied.

### Reproducing the synthetic check

The 0.6.1 emulator run returned speech for all 20 samples. Four triggered a retry. Exact target matches rose from 9/16 to 10/16 with suggestions, recovering one password and retaining all baseline hits. No additional OTP, PIN or CVV was recovered. Neither reader produced a financial term on the four ordinary controls. The three non-speech fixtures produced zero lines. This small development set was also used for tuning. It is not an independent evaluation.

Use an isolated emulator with the four verified files. Create 16 kHz mono PCM16 WAVs numbered 0–19 in the debug app's files/keyword-test directory. Use Windows SAPI at default rate with Microsoft David for 0–9 and Microsoft Zira for 10–19, with each voice reading the following items in order. These English voices approximate Hinglish poorly. The fixtures exercise decoding and do not represent human calls.

```text
O T P mut batao
Apna O T P kabhi share mut karo
Apna pin kisi ko mut batao
Password kabhi share mut karo
Never share your U P I pin
Never share your C V V
Never share your pin with anyone
Never share your O T P
We walked in the park
The city is very quiet
```

Run the following after installing both debug APKs on the emulator. The test also checks silence, constant input and seeded noise. The score counts exact target terms per fixture and does not measure full sentence accuracy.

```powershell
adb -s $emulator shell am instrument -w -e synthetic true -e class demo.KeywordReplayTest com.scamcallguard.demo.test/androidx.test.runner.AndroidJUnitRunner
adb -s $emulator logcat -d -s KeywordTrial:I
```

## Archived Phase 5 setup

[Local results and listening worksheet](PHASE5_RESULTS.html)

Speech starts off. Use only consenting adults and a single eligible, unsaved and untrusted ordinary number. No emergency or financial calls. There is no detection or warning engine. No audio or transcript upload. Live text is kept in memory only and shown in debug builds. Logs contain track, segment timestamps and processing delay without text.

## Installation

From PowerShell 7 run the following after setting $serial to the test phone's adb serial. Keep the phone idle during installation.

```powershell
.\gradlew.bat assembleDebug :app:assembleDebugAndroidTest
adb -s $serial install -r app/build/outputs/apk/debug/app-debug.apk
.\stt\Install-SpeechModels.ps1 -Serial $serial
```

The helper obtains models on the PC using testkit/Prepare-Whisper.ps1. Alternatively copy its four verified files to the phone and use Settings → Speech engine → Import local model files. Keep the private files outside Git. The Android app never downloads weights. Install the same testkit AAR used by the existing Gradle project through the normal Gradle build.

## Consented private replay

Use a debug recording already in files/audio-tests with its matching ignored PC copy in build/phone-trial. Set $wav to its timestamped SPEAKER-MIXED WAV filename. Use explicit authorization for this recording. Do not run instrumentation during a call.

```powershell
adb -s $serial install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s $serial shell am instrument -w -e class demo.SpeechReplayTest -e fixture $wav com.scamcallguard.demo.test/androidx.test.runner.AndroidJUnitRunner
.\stt\Review-Replay.ps1 -Serial $serial -Wav $wav
```

The test writes a private review.transcript.tsv in the app cache. The PC viewer writes build/phone-trial/review.transcript.html. Close the page and remove these private files after review. Do not attach them to reports. The test runs the original constant fixture when models are present. The explicit replay adds three negative fixtures and a spoken positive control. Without models or an explicit WAV those tests are skipped.

## Live test

1. Verify the accessibility service is bound and the user has selected Full phone mode. Select Offline model and wait for verification. Android 11 cannot accept an injected on-device system session. On Android 13+ System requires a supported on-device Hindi pack. Each system recognition request uses a segmented pipe for a VAD-approved utterance. Automatic prefers the system when available and reserves the receiver track for Sherpa on split input.
2. Use the Phase 4 confirmed speaker setup with boost, balance and the dim guard. Leave debug WAV saving off. Manual Use speaker for this call is sufficient. Disable USB debugging and unplug before the live call. Keep the display awake. Screen lock and microphone silencing interrupt transcription and report Not protected.
3. Before calling, with both participants' consent, enable After-call review · Debug under Settings → Speech engine. Follow the worksheet and pause between turns. The live display shows the latest line. With review enabled, hang-up stops capture and allows queued speech to finish. Otherwise pending recognition is cancelled. Delay runs from segment end to result using the capture clock. Check only timing metadata with adb logcat -d -s GuardSpeech:I after reconnecting.
   Open Review last call under Speech engine and wait for processing to finish. The dialog blocks screenshots. Compare final MIXED lines by assigned turn, record omissions separately from substitutions and select Clear. Another call, disabling review or process exit also clears the review. The switch resets on process exit.
4. Turn speech and automatic capture off after testing. Keep speaker permission and debug WAV saving off outside trials.

The Normalizer uses Android ICU Devanagari-Latin; Latin-ASCII, lowercase, punctuation removal except question marks and whitespace cleanup. The Python word tables, spoken numbers and golden parity are unverified. No speaker inference is performed.
