# Phase 3 phone trial

This page describes the Phase 3 build. For version 0.4, follow [Phase 4 audio testing](CAPTURE.md) after phone setup. Version 0.4 adds optional audio capture.

Use a spare Android 11+ phone. This build handles real calls and can incur normal carrier charges. Only the **Demo** button opens simulated screens. Use Android Back from the demo dashboard to return to the phone. The live view never listens, records, transcribes, scores or sends messages. There is no capture or speech default.

## Install and restore

1. Before installing, record the selected apps under Settings → Apps → Default apps → Phone app and Caller ID & spam app. Some devices call the menu Choose default apps.
2. Copy app/build/outputs/apk/debug/app-debug.apk to the spare phone. Tap it in Files, allow installation from Files if prompted, install or update, then revoke that installation permission. Alternatively use USB debugging with a single authorized device and run `adb install -r app/build/outputs/apk/debug/app-debug.apk`. This updates the Phase 2 debug package com.scamcallguard.demo. The release build is unsigned.
3. Open Scam Call Guard. Accept the prototype notice. Choose Set as default phone, select Scam Call Guard in Android and confirm. For Lite, keep your previous dialer and select Use Lite mode or decline Full and accept the screening request. Selecting a different screening app replaces any existing spam filter.
4. Review Permissions. Allow notifications, phone state and calls, contacts and (Full only) call history. Check full-screen access for incoming calls on Android 14+. Choose a family contact or skip by tapping Finish. The contact stays local. No SMS is sent.
5. To restore, end the test call first. In Android Settings → Apps → Default apps → Phone app select your old app and confirm. Open Caller ID & spam app and restore its previous value, including None when applicable. Reopen both selectors to verify. Check a normal incoming and outgoing call with your original dialer before uninstalling the prototype. No uninstall is needed to switch. The in-app Android default apps button also opens these settings.

## Test checklist

- Use consenting callers and ordinary non-emergency numbers only. Never place a real emergency test call. Stop and restore immediately for a missing ring, missing UI, failed answer or call-control problem.
- Check the current mode after returning from Settings, after force closing outside a call and after reboot. Deny and restore individual permissions. Verify visible permission guidance.
- In Full, test locked and unlocked ringing, heads-up and notification controls, decline, answer, end, return from Home, call timer, mute both ways, speaker both ways, earpiece, Bluetooth, wired headset, hold/resume and DTMF in an automated menu.
- Test a second incoming call with call waiting enabled. Decline it, then repeat with answer/hold, swap and end either leg. Repeat with end current and answer. Verify labels, remote audio and surviving call.
- Open a tel link and verify no automatic dial. Test the keypad, +, erase, both SIM choices, incoming SIM label, callbacks, missed filter, contact search and picker. Confirm real data refreshes after changes.
- Compare saved, unsaved, trusted, private and excluded numbers. Toggle eligibility and restart. No live state should show listening, protection or a verdict.
- In Lite, confirm the original dialer handles calls. Check for an informational notice only after an eligible incoming call is answered and its removal at idle. Decline, miss and answer saved calls to check for unwanted notices. Android may omit screening events or reclaim the transient decision. No speaker action is offered.
- Check large fonts, rotation, both themes and reduced motion. Record device, Android version and problems in docs/ISSUES.md. The guide's three-day trial and 20-call reliability check require human phone testing.

## Reproduce on an isolated emulator

Run `.\gradlew.bat assembleDebug :app:assembleRelease test :app:assembleDebugAndroidTest`. Install the two debug APKs on the emulator and run `adb -s emulator-5572 shell am instrument -w com.scamcallguard.demo.test/androidx.test.runner.AndroidJUnitRunner` with your own emulator serial. Select the role using Android's dialog. Use `adb -s emulator-5572 emu gsm call 9876543210` and `adb -s emulator-5572 emu gsm cancel 9876543210`. Test process failure only on an isolated emulator during a simulated connected call. Verify the active call survives and that the system dialer actually takes over.
