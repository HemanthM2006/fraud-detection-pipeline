# Issues and fixes

## Phase 1 · 25 December 2026

No real phone results. Engine, UPI-safe viability and speech defaults remain undecided.

- Gradle could not resolve the Kadb pairing dependency from Central. Restricted JitPack to the single required transitive module. Merged duplicate Bouncy Castle license resources. Debug build passed.
- Android 17 emulator accepted installation and launch. Test A posted the reply notification. Local pairing, grants, shell audio and reconnection need phone tests.
- Test B rejected an idle device. With an emulator GSM call the accessibility path produced a 960,044-byte WAV. Peak 8/32768, 8.28% zeros, client silenced false. Automatic signal check passed despite very low amplitude. Voice intelligibility remains unverified. Always listen to the tracks.
- Test D on a one-second constant non-speech WAV reported system error 13 (Hindi unavailable). Install the offline Hindi pack on the test phone and retest. An ADB-created model subfolder caused access errors. Pushing all three files into the app-created files directory resolved model loading. Sherpa returned four characters in 6,514 ms on this non-speech input. This was spurious output, not a recognition success. Check both engines on real speech.
- Tests C, E, screen-off capture, actual track isolation, simultaneous recognition, JSON destination handling and real phone behaviour remain unverified. See TESTKIT.md for the procedure.
