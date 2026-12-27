# Phase 5 speech trial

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
