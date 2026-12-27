# Issues and fixes

## Phase 6 · Rules-only trial

- Version 0.6.1 trial. Reducing Whisper tail padding to 250 frames produced results for only 18/20 synthetic utterances. Restored the original decoder setting. Resampling also lost previously recognized terms and was discarded. The default rules still consume the first pass. Real Hindi OTP and PIN improvements, additional latency and false suggestions need phone testing.

- Test 2C reproduced OTP and PIN substitutions with the owner silent. Both readers experienced errors, so the owner's low microphone level alone cannot explain them. The mixed stream and different retry counts prevent a controlled comparison of voice quality. The cause remains open. Avoid broad substitutions that could change unrelated Hindi words.

- Test 2B used only the owner's voice. The owner confirmed repeated PIN recognition trouble. None of the three apparent PIN attempts displayed the exact token. OTP recognition also varied. Check the remote voice separately using the same reminder. Missing keywords can prevent R1 from matching independently of negation. No replacement table added.

- Test 2 preserved the Hindi negation but substituted the OTP keyword in both live and final review. Python R1 also did not match the observed verb spelling in a non-negated control with the correct acronym. A supported verb matched with OTP but failed with the substituted keyword. Retest with a supported verb and check both tokens. No speculative word mappings added.

- The OnePlus speaker stream mixes both people. A phrase cannot establish caller identity. Show possible matches separately and exclude mixed speech from caller verdicts and DigitGuard. Needs phone test.
- Split-track decoders can finish in reverse order. Compare speech timestamps and reset timing when capture restarts. Unit coverage includes both arrival orders. Actual split-track capture remains unverified.
- The phone detector models, configuration, shared normalization assets, official golden fixtures and evaluation calls are missing. No probabilities are fabricated. See [detection scope and remaining checks](DETECTION.md).

## Phase 1 · 25 December 2026

No real phone results. Engine, UPI-safe viability and speech defaults remain undecided.

- Gradle could not resolve the Kadb pairing dependency from Central. Restricted JitPack to the single required transitive module. Merged duplicate Bouncy Castle license resources. Debug build passed.
- Android 17 emulator accepted installation and launch. Test A posted the reply notification. Local pairing, grants, shell audio and reconnection need phone tests.
- Test B rejected an idle device. With an emulator GSM call the accessibility path produced a 960,044-byte WAV. Peak 8/32768, 8.28% zeros, client silenced false. Automatic signal check passed despite very low amplitude. Voice intelligibility remains unverified. Always listen to the tracks.
- Test D on a one-second constant non-speech WAV reported system error 13 (Hindi unavailable). Install the offline Hindi pack on the test phone and retest. An ADB-created model subfolder caused access errors. Pushing all three files into the app-created files directory resolved model loading. Sherpa returned four characters in 6,514 ms on this non-speech input. This was spurious output, not a recognition success. Check both engines on real speech.
- Tests C, E, screen-off capture, actual track isolation, simultaneous recognition, JSON destination handling and real phone behaviour remain unverified. See TESTKIT.md for the procedure.

## Phase 2 · Required Phase 5 regression

Sherpa generated four characters from one second of constant non-speech audio. Signal amplitude alone does not establish speech. Phase 5 must gate decoding with Silero voice activity detection and test silence and non-speech noise (including the constant test fixture). Each must produce zero partial and final transcript lines. Include a spoken positive control. Keep this issue open until those tests pass.

### Phase 2 build and UI checks

The original Compose UI test dependency selected an Espresso version that called the unavailable InputManager.getInstance method on the Android 17 emulator. Constraining the existing test-only dependency to 3.7.0 resolved the runner failure. Compose BOM 2026.12.00 required SDK 37.1, so the app uses the test kit BOM compatible with installed SDK 37.0. Phone results remain pending.

### Phase 3 phone trial

- Needs phone test. Android 17 emulator only. No carrier audio, physical SIM pair, headset, manufacturer lock screen or three-day trial verified. Record device, OS, call type and outcome without personal numbers.
- An incoming CallStyle update without its full-screen intent failed on API 37. Fixed by preserving the intent across incoming updates. Ongoing calls use a regular ongoing call notification with End and return actions.
- The emulator cleared manual HOLD during call waiting while keeping SUPPORT_HOLD. The second incoming screen now checks support for automatic hold separately. Verify on each carrier with call waiting enabled.
- Lite reports eligibility only through an informational notification. Missing screening callbacks, missing permissions, ambiguous overlapping calls or process death can suppress this notice. It never starts capture. The simulator test exercised a single eligible incoming call.
- An isolated simulator crash during an active outgoing call switched to the built-in dialer with the call still active. Check recovery on target devices before relying on the app.

### Phase 4 capture trials

- Needs phone test. No physical-device evidence for either channel, shell privileges, ADB pairing survival, screen-off operation, UPI compatibility or speech quality. No engine or speech default was selected. Automatic capture, speaker fallback and debug WAV saving start off.
- Android 17 simulator produced enough nonzero samples for voice and speaker signal tests, including a 96,044-byte receiver WAV and a mixed WAV. This is not evidence of speech or track isolation. Preserve Phase 5 VAD and negative fixtures.
- A coroutine scope name collision cancelled the session observer after one eligible call. Renamed the shutdown path to stopCapture and repeated two consecutive calls. Pause stopped the first session and the second started a new session.
- Android UI automation temporarily disconnected accessibility on this AVD. A single rebind can now resume after releasing the old recorder. Persistent disconnection fails visibly and requires a new signal test. Use adb screencap and service diagnostics instead of uiautomator dump during audio trials.
- Safe-mode cleanup is attempted after failure, pause and end. If Android kills the process during debugging, the recovery marker is checked at the next launch. Verify the three switches manually. Always armed maintenance is process-bound and can be interrupted by Android or an untrusted network.

## Phase 5 · OnePlus speech trial

- 27 December 2026 retest. Review count resolved. The owner confirmed all six logged MIXED results in the review. The last two were extra conversation. No interruption reported. The owner reported zero scripted omissions and rated accuracy 8/10. Visible wording differences leave exact substitution counts unresolved. See [the retest measurements](PHASE5_RESULTS.html).

- The original constant 42 PCM16 fixture, ten seconds of zeros, constant 1000 and seeded random noise all produced zero transcript lines with Silero gating. Clip R produced 32 MIXED lines. Wider noise coverage needs field testing.
- Listener reported many early omissions. First minute RMS was 311 compared with 812 from 81 seconds onward. These are mixed levels. They cannot establish the cause or speaker. Collect separate reference counts in the controlled trial.
- Missing normalize.py and normalizer_golden.jsonl. ICU transliteration and mechanical cleanup only. No guessed word or spoken-number mappings. Unverified until the model owner supplies both.
- Android instrumentation stopped the accessibility service on the OnePlus even though Settings still marked it enabled. Verify the bound service after instrumentation and before any live trial.

## Phase 4 · OnePlus speaker fallback and extended test

Android denied the paired helper's mixed input twice at startup. No audio was obtained. The original dim display kept both voices audible for 56.76 s in Clip P. Its brightness and local voice level still need improvement.

The new optional guard requests 1% window brightness on black, subject to the phone's minimum. It keeps the display on and replaces call controls until a hold or Back. It is not a device lock. The timer counts delivered speaker frames. Check against wall time and microphone logs for missing intervals.

Balance speaker audio uses clip M's measured RMS as a level reference. The additional gain is limited to 2× and constrained by each frame's peak. It affects quiet passages, including room noise. It cannot isolate voices in overlapping speech. Both voices only excludes receiver-only capture from automatic selection and still requires speaker confirmation and permission. These changes need phone testing.

## OnePlus screen-off retest · Clip O

The capture service survived, but Android silenced microphone input for 69.18 seconds. Both voices were clear on either side of a noticeable jump. A CPU wake lock does not grant microphone access. See [Android 11 audio policy](https://android.googlesource.com/platform/frameworks/av/+/refs/heads/android11-release/services/audiopolicy/service/AudioPolicyService.cpp) and [audio input sharing](https://developer.android.com/media/platform/sharing-audio-input). The precise OEM decision remains unknown.

The paired helper exposes the guide's alternative mixed VOICE_CALL source as a manual option. Its permission grant alone cannot establish device support. Speaker mode also offers a temporary dim, awake call window. This leaves the screen touchable and consumes power. Both paths need phone testing. No default changed.

## OnePlus A6010, Android 11 — Phase 4 retest pending

- Screen off caused Android to silence the microphone and the old exception path immediately restored the earpiece. Keep the CPU awake during capture and retain the recorder and speaker route while the display is off. Report blocked frames, discard them and resume only when Android supplies audio again. A blocked manual test fails immediately. Three seconds of continued blocking while awake fails the engine. Android may still prohibit recording throughout sleep.
- The near voice was faint in mixed and receiver clips. Added optional bounded compression. It cannot separate voices or recover missing speech. Check clarity and noise on the phone.
- Clip I showed that a nonzero receiver signal could outrank speaker mode without audible caller speech. Automatic selection now requires individual listening confirmation and separate speaker consent. Earlier signal results alone cannot activate a method.
- Clean capture failed to start source 3 on this device. Pairing does not guarantee downlink access. Keep the failure visible and use confirmed alternatives. UPI-safe cleanup and PhonePe opening were observed in the original trial only.
