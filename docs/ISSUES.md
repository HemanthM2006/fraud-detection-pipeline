# Issues and fixes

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
