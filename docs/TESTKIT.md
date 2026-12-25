# Guard Test Kit · Phase 1

Android 11+ debug application. It does not replace your phone app or automatically screen numbers. Use only one answered cellular call with a teammate who agreed in writing and whose number is neither saved nor trusted. The kit checks call state, not identity. Stop if a second call arrives. Never use emergency numbers, real scammers or payments. Use only non-sensitive test speech.

## Install from this Windows PC

1. On your phone open Settings → About phone → Software information (if present). Tap Build number seven times. Unlock when prompted. Open Developer options and enable USB debugging.
2. Connect a data USB cable. Unlock the phone and accept the debugging prompt for this computer only.
3. In PowerShell run the following. The device list must show your phone as device. For unauthorized, unlock and approve the computer. Disconnect extra USB phones before continuing.

~~~powershell
Set-Location C:\WorkSpace\scam-call-guard-android
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
~~~

4. The debug APK and three model files are prepared on this PC. To rebuild or restore missing files, run these commands with internet on the PC. No model download runs on the phone.

~~~powershell
.\gradlew.bat :testkit:assembleDebug :testkit:testDebugUnitTest
.\testkit\Prepare-Whisper.ps1
~~~

5. Install, launch and wait for the kit screen before copying files. The -d flag selects the physical USB phone. Use the primary Android user. Leave the file names as shown.

~~~powershell
& $adb -d install -r .\testkit\build\outputs\apk\debug\testkit-debug.apk
& $adb -d shell am start -W -n com.scamcallguard.testkit/kit.MainActivity
& $adb -d push .\build\whisper\encoder.onnx .\build\whisper\decoder.onnx .\build\whisper\tokens.txt /sdcard/Android/data/com.scamcallguard.testkit/files/
~~~

6. Tap **Allow microphone and phone**. Grant both while testing. Turn Wi-Fi calling off for cellular tests. Use a private Wi-Fi network for A. Record results for each phone separately.

## A · Clean capture

1. Enable Wireless debugging under Developer options. In the kit tap **Allow pairing permissions** and allow notifications and local network access if requested.
2. Tap **Pair via notification**. In Developer options open Wireless debugging → Pair device with pairing code. Keep the code dialog open. Pull down the notification shade, expand Guard Test Kit, tap Enter code, type the six digits and send. Never share the code.
3. Return to the kit. Check Results for pairing and the secure settings grant. If the code expired, retry with a fresh one. A failure here is a test result. B and C do not require A.
4. Answer the agreed test call in the regular dialer. Return to the kit, tap **Test A · 30 s** and confirm. Take turns speaking throughout. Keep talking if mixed fallback starts for another 30 seconds. After hanging up, play downlink and uplink separately in D. Downlink should contain only your teammate and uplink only you. A mixed track cannot pass separation.
5. Repeat on another agreed call using **Screen-off test · 60 s**. Turn the screen off during capture for a full minute. Check the duration and both voices after unlocking.
6. Off call, tap **Test reconnection** and confirm. This cycles Developer options and wireless debugging off for five seconds then back on. Record whether the kit reconnects without a code. If needed, manually restore debugging. Do not assume UPI-safe support.

## B and C · Accessibility microphone

1. In the kit tap **Open Accessibility** → Downloaded apps or Installed apps → Guard Test Kit → enable. If blocked, check Settings → Apps → Guard Test Kit → three-dot menu → Allow restricted settings. Read the Android notice first. If unavailable, record the restriction.
2. **B** — Answer an eligible call, select the earpiece, return to the kit, tap Test B and confirm. Both speak for 30 seconds. End the call and play the B file. Note whether you can actually hear your voice.
3. **C** — Repeat with speakerphone manually enabled in the dialer, phone 20–30 cm away. Tap Test C and confirm. Play the C file and note whether both voices are intelligible.
4. The automatic signal check fails above 99% zero samples or if Android reports client silencing. Quiet noise can pass. Always listen. Stop recording discards the unfinished recording.

## D · Offline speech

1. End calls. Install Hindi (India) offline speech through the phone's speech settings if available. Disable Wi-Fi and mobile data and stay quiet. The system recognizer may ignore external audio on some devices.
2. Tap Refresh recordings. Select a WAV, play it, stop playback, then tap **Test D · Both engines**. Repeat for every passing WAV. Compare each displayed transcript to what was spoken. Note timings and errors. On Android 11–12 system WAV injection is unavailable. Error 13 means the requested language is unavailable.
3. With two files, select one and check the displayed second filename. Tap **Test two system sessions**. Verify both outputs separately. Record which sessions returned correct text.
4. Re-enable connectivity for E. Do not infer accuracy from output alone.

## E · Payment compatibility

1. End calls. Disable the kit accessibility service. Note Developer options, USB debugging, accessibility and secure settings status. If the settings grant is missing, reconnect the authorized USB phone and run the following only if you accept granting the kit secure settings access.

~~~powershell
& $adb -d shell pm grant com.scamcallguard.testkit android.permission.WRITE_SECURE_SETTINGS
~~~

2. Tap **Developer options on** and confirm. Open Google Pay, PhonePe, Paytm and your bank apps only to the home screen, then return. Enter app names and whether they opened or warned. Tap **Record Test E state**. Never enter credentials, OTPs or payment details in notes.
3. Repeat with **Developer options off**. USB may disconnect. Repeat again with the kit accessibility service enabled and Developer options off. Do not bypass app warnings or make a payment. If a toggle fails, record the error and use Settings manually.

## Finish

Save JSON to private local storage. Share results opens a text chooser for the JSON. Review notes before sharing. Recognized speech and WAVs are excluded. Copy observations into the §6 results table, including audible voices, pairing survival and recognition quality. Record failures too.

Tap Delete WAVs and results to clear the kit recordings, displayed text and log. This also deletes any WAVs you manually pushed into the app folder. Separately remove saved JSON when no longer needed. Disable the accessibility service, forget Guard Test Kit under Wireless debugging → Paired devices, turn off wireless debugging and restore your previous developer settings. Uninstall Guard Test Kit through Settings → Apps to remove its local key, models and granted privileges.
