# Phase 4 audio trial

Use a spare Android 11+ phone and consenting adults only. No emergency calls, financial calls, real credentials or production banking transactions. Use harmless scripted conversation. See [the original OnePlus trial](PHASE4_RESULTS.html). The engine and speech defaults are undecided. These screens capture signal only. There is no speech recognition, risk verdict or protection against scams.

## Installation

1. Follow [the phone trial](PHONE.md) for role selection and rollback. Update the same debug package with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Skip Demo. Choose Full as default phone. Lite never captures audio.
2. Go to Settings → Voice self-test. Grant contacts, microphone and notifications. Confirm the call and capture notification channels are enabled. Enable only this app under Android Accessibility for the voice and speaker tests. Its configuration cannot read windows, perform gestures or intercept keys. A sideloaded app may need App info → More → Allow restricted settings first.
3. Leave Automatic audio capture and Allow speaker fallback off. No tests or engines are selected on first install. A manual test captures audio even when automatic capture is off.
4. Debug only, with everyone's permission, turn on Save debug WAV files before starting a new test. WAVs are kept in app-private files/audio-tests until deleted. Turn off the switch after testing. It does not erase previous files. Release has no WAV writer in the capture path.

## Signal tests

- Choose Open keypad for test. Call a consenting person using an unsaved, untrusted, ordinary phone number. Only one active call is eligible. Saved, trusted, excluded, emergency and unverifiable calls must not expose active capture. No audio should start while ringing or dialing.
- Tap Test audio → Your voice. Speak immediately for at least three seconds. Check the RECEIVER file. Repeat with Speaker mode, with both people speaking. Expect a speaker route change if needed and one MIXED file. Speaker mode may expose the conversation to others.
- For Clean capture, first pair as below. Repeat the three-second test with overlapping speech, then use a longer automatic session with alternating speech. Check CALLER and RECEIVER separately for direction, clarity and leakage.
- A pass only establishes that Android did not report silencing and no track exceeded 99% zero samples in its first 48,000 samples. Quiet noise can pass. Do not use a signal pass as proof of intelligibility. Review failures under Settings → Voice self-test. Repeat a failed test before relying on that engine again.
- To inspect debug files, run `adb shell run-as com.scamcallguard.demo ls files/audio-tests`. For binary transfer use Android Studio Device Explorer under data/data/com.scamcallguard.demo/files/audio-tests. Keep audio local. Delete test WAVs there after listening. Alternatively clear app storage after restoring roles, debugging settings and the pairing authorization. Clearing storage also resets all tests and local settings.

## Local clean capture setup

1. Connect to a trusted Wi-Fi network. Enable Developer options in Android, usually by tapping Build number seven times, then enable Wireless debugging. No PC connection is needed. A USB debugging session may disconnect when UPI-safe mode turns debugging off.
2. In Voice self-test → Clean capture, grant local network access when requested. Choose Pair this phone. In Wireless debugging choose Pair device with pairing code. Leave that window open. Pull down notifications and reply to Pair Scam Call Guard with the six digits. Do not share this code.
3. Check the result in the app. The client connects to this phone only, using a key in no-backup private storage. Pairing grants this package WRITE_SECURE_SETTINGS and usage access. These grants persist beyond calls. If pairing fails, inspect Developer options and turn debugging off manually. Do not assume a successful exchange means the phone permits shell capture.
4. Pairing initially leaves the helper disarmed. In UPI-safe mode a clean attempt switches on Developer options, USB debugging and Wireless debugging. It attempts to turn all three off on failure, pause or end. If the process is killed, cleanup may wait until the next launch. Verify the switches manually. Retesting after a reboot or Wi-Fi change is essential.
5. Optional Always armed keeps debugging on and reuses an authenticated idle helper while the process survives. It opens audio sources only for an eligible session. Banking apps may refuse to open. Return to UPI-safe after the call to disarm. Android may reclaim the process or require renewed network trust. A disconnected helper needs reconnection.
6. To undo, end calls, disable automatic capture, select UPI-safe, forget the pairing under Wireless debugging, revoke Usage access in Special app access and disable the accessibility service. If keeping the app installed and removing its secure settings grant, use an authorized USB debugging session with `adb shell pm revoke com.scamcallguard.demo android.permission.WRITE_SECURE_SETTINGS`. Finally turn off Wireless debugging, USB debugging and Developer options. Restore the original dialer as described in PHONE.md.

## True screen-off retest and separate screen-on fallback

1. Use a previously paired phone on trusted Wi-Fi, UPI-safe mode and a consenting test partner. Leave automatic capture off. Enable debug WAV saving for this test. Turn USB debugging off and unplug before calling.
2. On one eligible call, choose Test audio → Mixed call audio. This manual option asks the paired helper for VOICE_CALL instead of the two separate sources. It may enable debugging. It does not route to speaker, modify automatic selection or certify separate tracks. If it fails, record the error and end the call.
3. If audio starts, speak in turns with the screen on, lock for at least a minute and continue speaking in turns, then wake and speak again. End the call. Check Developer options went off before reconnecting. Compare the CLEAN-MIXED WAV length with elapsed time and rate both voices in each interval. Signal alone cannot establish success.
4. In a separate trial, choose Use speaker for this call and select Dim screen & guard touches once audio is active. Leave the call visible. Do not press Power. The display stays awake. Long press Hold for call controls or use Back to restore controls and brightness.

## Automatic speaker and three-minute trial

1. With consent and in private, enable Boost quiet audio, Balance speaker audio and debug WAV saving. Confirm Speaker mode only after a clear speaker test. Enable Allow speaker fallback, Both voices only and Automatic audio capture. Disconnect headphones and Bluetooth audio. Disconnect USB with USB debugging off, disable Wi-Fi and leave cellular service available.
2. Call a consenting unsaved, untrusted partner. Do not press Test audio or Speaker. Record whether speaker activates by itself and both voices are audible. If the clean method has failed previously, this checks startup with Wi-Fi off, not handover from a running clean method.
3. In the extended trial, note the captured time on entering the guard. Wait for at least another 03:00 of captured audio. Speak in turns at the beginning, middle and end. Check one tap leaves controls guarded. Use Back or hold to return, then hang up. Compare wall time with WAV length and logs because the counter excludes blocked frames. Confirm brightness restoration and rate both voices. Disable automatic capture, speaker fallback and WAV saving after testing.

## Automatic trial and failure cases

- For a volume comparison, repeat the same short microphone and speaker tests with Boost quiet audio off and on at the same distance and call volume. The optional compressor raises quiet samples by up to 4×, including background noise. Rate each voice independently.
- Under Voice self-test, confirm each method for automatic use only after listening. A new test clears that method's confirmation. For both voices on the OnePlus, leave Your voice unconfirmed, confirm Speaker mode after a clear test, then enable Allow speaker fallback and Automatic audio capture. Expect the call to play aloud in a private room.
- For screen-off and Wi-Fi-off trials, disable USB debugging and unplug first. Speak before, during and after a timed minute with the display off. Check the notification and Voice self-test for gaps. Blocked frames are omitted from WAVs. A shorter recording or missing speech during that minute is a failure even if audio resumes. Reconnect only after hanging up to collect evidence.

- After verifying the signal tests, enable Automatic audio capture for eligible calls only. Order is Clean, Your voice, then Speaker only if explicitly enabled. No automatic choice is made before opt-in. Use the in-call Pause protection button to stop for the rest of that call. No analysis runs.
- Check clean startup on Wi-Fi, no Wi-Fi fallback, helper failure, permission denial, accessibility disconnection and speaker opt-in. Note the exact status, direction and whether any channel is silent. Try one minute with the screen off. Try hold and a second call. Check that capture stops when another call appears, eligibility changes or the call ends.
- Verify Developer options after end, failure and pause. Reboot, reconnect to the trusted Wi-Fi and repeat. Check Google Pay opens after capture ends without initiating a payment. If an app objects to accessibility, turn off the service and record the outcome.
- Send only the phone model, Android version, methods tested, intelligibility by channel, observed failure messages without personal data, reconnection results and UPI behaviour. Keep recordings, numbers, pairing codes and keys private.
