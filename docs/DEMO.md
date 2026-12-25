# Phase 2 · Scam Call Guard demo

This debug app has package com.scamcallguard.demo. It can coexist with Guard Test Kit. No speech models, phone role, contacts, audio, SMS or network access are required. All displayed calls, contacts, risk levels, pairing results and permission states are simulations. The Alert vibrates once on supported devices. CSV export writes a real example file only after you choose a destination.

## Install on the Windows development PC

Enable USB debugging, connect an unlocked phone with a USB data cable and accept this computer's debugging prompt. In PowerShell run the following from the project directory. The first build command is optional if the APK is present.

~~~powershell
Set-Location C:\WorkSpace\scam-call-guard-android
.\gradlew.bat :app:assembleDebug
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
& $adb -d install -r .\app\build\outputs\apk\debug\app-debug.apk
& $adb -d shell am start -W -n com.scamcallguard.demo/demo.MainActivity
~~~

Use exactly one USB phone showing device. An unauthorized device needs approval on its screen. You may disconnect and turn USB debugging off after installation. Open Scam Call Guard · Demo from the launcher.

## Open every screen

Tap **Demo** in the top bar. Enter the two-digit ID in the search box, then tap the matching row. The picker can jump straight to any screen. With search empty, choose System, Light or Dark and scroll the state chips horizontally for Default, Loading, Empty, Error, Permission denied and Success. The four main tabs also have a theme icon at standard font sizes.

| ID | Screen | What to try |
| --- | --- | --- |
| 00 | Splash | The initial launch does not wait. Replay the breathing ring here and tap Get started. |
| 01 | Welcome and consent | Check consent, then I agree. Not now opens the alternative flow. |
| 02 | Default phone | Choose Full or Lite. Neither changes Android's phone role. |
| 03 | Permissions | Switch between pending, granted and denied, or tap individual rows. |
| 04 | Battery and Autostart | Toggle the example exemption and select Xiaomi, Vivo, Oppo or Realme. |
| 05 | Voice self-test | Choose Success or Failure and run the simulated test. No actual results are inferred. |
| 06 | Clean capture pairing | Try a wrong code, then 123456. Never use a real pairing code. |
| 07 | Family contact | Choose a person in 30. Save or skip to open Recents. |
| 08 | Keypad | Enter a demo number, select SIM 1 or 2 and tap Call. Emergency examples are excluded. |
| 09 | Recents | Try All, Missed and Flagged. Tap a row or Simulate call. Loading and Empty are in Demo. |
| 10 | Contacts | Search by name or digits. Tap a row to see a saved, excluded caller. |
| 11 | Call summary | Inspect reasons, call back, mark scam or mark safe. Safe adds an example to trusted numbers. |
| 12 | Incoming | Switch Unsaved, Hidden, Saved and Emergency, then answer or decline an eligible preview. |
| 13 | Outgoing | Try mute, keypad and speaker. Connect the simulated call. |
| 14 | In-call | Pause, resume, use speaker, hold or add a second call. Tap the risk banner for 16. |
| 15 | Second call | Answer and hold, swap, end and resume, or decline. |
| 16 | Protection states | Select Protected, Review, Alert, Not protected, Needs Wi-Fi or Method switched. |
| 17 | Full-screen Alert | One vibration and pulse. End call opens the summary. |
| 18 | Payment warning | Hang up or continue. No payment app opens. |
| 19 | Notifications and SMS | Try the in-app notification previews, pairing shortcut and family SMS preview. |
| 20 | Settings | Switch mode, theme, listening and eligible numbers. All subpages are linked here. |
| 21 | Trusted numbers | Add manually or from 30. Tap a saved row to remove and try Undo. |
| 22 | Audio method | Try a temporary selection or clear it. No engine is selected initially. |
| 23 | UPI-safe mode | Compare the two example modes and their warnings. |
| 24 | Speech engine | Try a temporary choice and preview successful or failed model download. No default is selected. |
| 25 | AI judge | Off initially. Explore the Groq consent dialog with the simulated key only. |
| 26 | Family and payment apps | Pick a contact, toggle SMS, change apps or preview a warning. |
| 27 | Privacy and data | Change retention and inspect the delete confirmation. Only demo data is affected. |
| 28 | About | Review the research notice and revisit consent. |
| 29 | Debug | Toggle the example WAV setting, tap the evaluation row or open status previews. |
| 30 | Contact picker | Select a family member or open from 21 to add a trusted entry. |
| 31 | Evaluation | Change ground truth, edit a note and export a demo CSV. |

For the typical warning path, start from a fresh demo with listening enabled. Use 09 → Simulate call → Unsaved → Answer → Next · Review → Next · Alert → End call. If an example number is trusted, remove it in 21 before repeating. Saved contacts, trusted numbers and emergency examples are excluded. All choices are temporary. Force stop and reopen the demo to restore the original fixtures.

## Accessibility and layouts

Change Android display settings to try larger font sizes or landscape. Expanded layouts use a side rail and a bounded reading column. In Android accessibility settings enable Remove animations to check immediate transitions. System navigation and file pickers follow Android settings. No real phone feature has been verified by these previews.

## Phase 2 visual review

The Demo picker is compiled only from app/src/debug. VisualReviewTest opens every entry using the picker, including the two added screens, and exercises Review from the active call. By default it walks the system theme. To capture both themes with an Android emulator running, use PowerShell below. The screenshots show fabricated examples only.

~~~powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
& $adb -e install -r .\app\build\outputs\apk\debug\app-debug.apk
& $adb -e install -r .\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk
& $adb -e shell am instrument -w -e screenshots true -e class demo.VisualReviewTest com.scamcallguard.demo.test/androidx.test.runner.AndroidJUnitRunner
& $adb -e pull /sdcard/Android/data/com.scamcallguard.demo/files/review .\build\review
~~~

| Screen IDs | Issue and change |
| --- | --- |
| 00–07 | The splash waveform sat outside the shield, permission actions used unexplained plus signs and pairing controls floated above empty space. Restored the concentric shield treatment, named actions, clearer step headings and bottom-aligned actions. |
| 08–10, 30 | Loading and Empty competed with real filters, SIM metadata wrapped awkwardly and contact actions lacked contrast. Moved preview states to Demo, centred SIM choice, grouped SIM labels and added a clear search bar and call affordances. |
| 11 | The summary separated the number from the verdict and pushed the decision below the fold. Grouped the alert, number and caution, aligned timestamps and paired the actions. Warning summaries omit the call-back shortcut. |
| 12–17 | The incoming state wrapped and the next simulated risk looked current. Used a compact badge, a green Answer action in both themes, an inline timer, amber Review with a reason and neutral simulation controls. The Alert retains a pinned End call button. |
| 18–19 | The active number could break across lines. Split its label and number, and differentiated warning and family-message previews. |
| 20–28 | Duplicated theme controls displaced settings. Prioritized protection mode and core links, aligned selection indicators on the right and simplified technical copy. Method and speech defaults remain unselected. |
| 29, 31 | The debug panel lacked a clear example evaluation entry. Added a timestamped row that opens the editable example. No model scores are fabricated. |

On a real phone check animation pacing, legibility in daylight, reachability at enlarged text size and recognition of each risk state without relying on colour. No phone roles or live call features are part of this review.
