# Scam Call Guard UI blueprint

Android 11+ · Compose · 0.6.1 · source 711bb36

Use the companion PDF for the visual catalog. The image paths in screens.json resolve inside the export ZIP.

## How to use this blueprint

**Start with the current app**

The design target is Scam Call Guard 0.6.1 for Android 11 and later. Use this as a redesign brief for a native Material 3 phone app. The first priority is to keep calls easy to answer and end while explaining what the app can actually hear.

**Read the scope tags**

Live means a route exists in the real application. Embedded means the capability lives inside another route. Partial means only part of the design is implemented. Demo means a gallery example. A Live tag does not certify behavior on every device.

**Choose your reference**

Stitch images show original design intent. Compose images show the earlier debug gallery with invented examples. Neither set is a current live screenshot. Current behavior and control notes override both. The diagrams use generic placeholders and follow the current source structure.

**Hand off to a design tool**

Use the Markdown for behavior, tokens.json for named styles and screens.json for routes and controls. Attach the matching image pairs when possible. Treat the supplied demo names, numbers, version labels, scores and progress states as placeholders.

**Review the first proposals**

Start with Recents, Settings, an active Speaker call and the touch guard. Compare light and dark proposals at normal and enlarged text. Approve those patterns before applying them to the rest of the catalog.

## Navigation and ownership

**First launch**

Welcome → Default phone → Permissions. Full continues to Voice self-test → optional Pair Clean capture → optional Family contact → Recents. Skip audio setup goes to Family. Lite and no role go from Permissions to Family, then Settings. Keypad only offers a direct exit from Welcome.

**Returning user**

Start on Recents after setup. Tab order stays Keypad, Recents, Contacts, Settings. An Android dial intent opens Keypad. Switch theme appears on tabs at normal text size. The debug Demo pill opens a separate gallery. Return to call reopens an existing call.

**Settings branches**

Role, Voice self-test, Speech engine, Permissions, Android default apps, Trusted numbers and Family contact are independent paths. Picker returns to the page that requested it. Back from Pair returns to Voice. Speech returns to Settings. Other setup pages return to Welcome or Settings according to setup state.

**Telecom entry**

Ringing → Answer → Active → Ending → close call UI. Decline ends ringing. Outgoing → optional SIM choice → Connecting → Active. A second line may hold or replace the first. The OS owns role, permission, notification and external settings surfaces.

**External and debug boundaries**

Accessibility, developer settings, notification reply, system model picker and app details are Android handoffs. Gallery-only controls include theme overrides, simulated call variants, scenario selection, example data, loading, empty, error, denied and success states. Do not copy those controls into the dialer.

## Layout and type

**Frame and insets**

Use portrait as the starting point. Respect safe drawing and keyboard insets. Center the main content at a maximum 620 dp. At 720 dp available width the four tabs become a left rail. Leave secondary routes with a Back action and their own title.

**Reading order**

Use a 12 dp header inset. PageBody scrolls vertically with 16 dp horizontal and 12 dp vertical padding and 16 dp between sections. A Split row uses an 8 dp gap. Directory lists use 16 dp content padding and at least 68 dp per item. Keep the main action in reach.

**Typography**

Plus Jakarta Sans uses regular and bold weights. Spline Sans Mono carries numeric strings. Keep tabular numerals for calls, codes, timers and metrics. Labels at 16 sp or larger use size + 8 sp line height. Smaller labels use size + 6 sp.

**Type scale in use**

Use 36 sp for the guard timer, 28 for caller identity and dial input, 26 for section headings, 24 for tab titles and keys, 18 for banners and inner titles, 17 for rows, 16 for body and actions, 14 for detail, 13 for debug metadata and 12 for key hints and control names.

**Enlarged text**

At font scale 1.3 and above, flow call controls into two columns and make bottom navigation horizontally scrollable. Keep theme access in Settings. Check 320, 390 and 720 dp widths with text at 100%, 130% and 200%. These are review targets. Avoid fixed-height text boxes.

## Component specifications

**Pill and Action**

Minimum 48 dp height, fully rounded ends, 14 dp horizontal and 8 dp vertical padding. A 19 sp icon precedes a 16 sp bold label with a 6 dp gap. Primary uses primary and onPrimary. Alternate uses the secondary container pair. Action fills its parent.

**RoundIcon and touch feedback**

Use 48 dp circles with 22 sp glyphs for utility actions. The 64 dp end control uses a 30 sp glyph. Supply an accessible action description. Pressed scale is 0.965 with ripple. A label carries meaning when a glyph is decorative.

**Panel and Line**

Use 24 dp panel corners and low surface fill. Padded panels separate children by 10 dp. A standard row is at least 56 dp high, compact 52 dp. Use 16 dp sides, 12 dp gaps and a weighted label column. Use a trailing switch for state or chevron for navigation. Make the entire row tappable.

**Choices, Options and Field**

Choices are horizontally scrolling 14 sp pills, 6 dp apart. Selected uses primary. Unselected uses high surface. Options use a tinted selected row, radio and divider. Field is full-width, outlined, single-line with 12 dp corners and a 14 sp floating label. Respect IME space.

**Banner and Badge**

Banner uses 28 dp corners, 16 dp padding, 26 sp icon, 14 dp gap, 18 sp title and 14 sp explanation. Badge is a capsule with 14 × 9 dp padding, 18 sp icon and 14 sp bold text. Interactive badges need 48 dp height. Use a visible label even when icons or colors change.

## Controls and motion

**Dial pad**

Use four rows of three equal-width keys. Minimum key height is 64 dp with 8 dp gaps and 24 dp corners. Digit labels are 24 sp. Supporting letters are 12 sp. Show ABC through WXYZ on 2–9, plus beneath zero, and a separate prefix action. The primary Call pill is at least 56 dp tall.

**Navigation**

Use a 64 × 32 dp active indicator in a wider touch cell, 22 sp glyph and 12 sp bold caption. A secondary surface highlights selection. The rail has 12 dp padding and 14 dp vertical spacing. Keep the selection visible in every theme.

**Identity and status**

The standard identity ring uses a 128 dp box with 110 dp halo and 80 dp center. The demo splash uses 184 and 152 dp. Use a static identity when appropriate. Show current route and actual audio activity separately from attribution or a rule match.

**Motion timing**

120 ms for control feedback and state tint, 250 ms entry, 180 ms exit. Main content fades and slides one sixth of its width. List rows stagger 40 ms up to six intervals. Listening halo scales to 1.16 and back over 2400 ms. Alert is immediate with at most one 1.08 pulse.

**Accessibility acceptance**

Respect disabled animations. Never gate a call action on an animation. Check 48 dp minimum interactive targets, screen-reader order, selected and disabled names, and visible focus. Aim for 4.5 to 1 body contrast and 3 to 1 for large text and essential control boundaries. Recheck after recoloring.

## Capture controls

**Confirm individual methods**

Voice self-test shows a result per method. Only after a signal pass can Use Clean capture automatically, Use Your voice automatically or Use Speaker mode automatically appear. Listening confirmation remains a human decision. A fresh test resets the relevant confirmation.

**Level controls**

Boost quiet audio adds bounded gain up to 4× to the microphone path. Balance speaker audio lifts quieter mixed passages. Neither changes call playback volume. Explain that room noise may rise too. Preserve these as two separate switches.

**Start conditions**

Automatic audio capture uses confirmed methods only. Both voices only skips the receiver-only option. Allow speaker fallback gives separate consent for audible routing. A speaker test and confirmation are still needed. Switching automatic capture off during an active session pauses capture.

**Manual call sheet**

Test audio opens a consent dialog. Three-second tests for Clean capture, Your voice and Speaker mode skip detection. Use speaker for this call changes the audible route. Mixed call audio attempts the paired helper and can enable debugging. Cancel dismisses.

**Diagnostics**

Save debug WAV files is a separate debug-only switch, initially off. Keep microphone failure, missing permission, test failure, interrupted audio and pairing messages visible. Never hide a failure beneath bright reassurance. A paired helper may still be denied audio.

## Status and safety contract

**Eligibility**

Analyse only one eligible, active, unsaved or permitted hidden call. Exclude saved, trusted, emergency and unverifiable cases. No All calls setting. Lite is informational and does not start capture. Use Checking caller while eligibility is unresolved.

**Evidence and attribution**

R1 covers credentials, R2 remote access, R3 gift cards or crypto, R4 identity details, R5 payment demands and R6 threats. The first three can raise ALERT on a confirmed caller track. The latter three can raise REVIEW. Retain the first alert through the call.

**Mixed and receiver audio**

Speaker mode combines both voices. Show Speaker unknown and, when relevant, a possible match with no caller verdict. Receiver-only speech cannot establish a caller request. DigitGuard requires an earlier separate caller code mention followed by receiver digits. Never infer identity from text alone.

**Interruptions**

Display Not protected for lock, microphone silencing or processing failure. Clear stale results. Pause protection stops the rest of the current session. Do not copy the demo Resume protection control. Resume on the real call bar refers to hold.

**Copy to revisit**

Welcome and the inactive banner still mention unavailable detection, while eligible speech can use rules. Use state-specific language for audio off, checking, active, limited and interrupted. Keep “A warning is not proof of fraud” close to risk statements. Model scores, an online judge and automated alerts are absent from the live path.

## Implementation map

**Core components**

app/src/main/kotlin/demo/Components.kt owns GuardTheme, text, shape, navigation, status, timing, grid and the Page enum. Icons.kt maps semantic glyphs to the bundled icon font. Read tokens.json for icon codes and both palettes.

**Real surfaces**

PhoneActivity.kt owns launch, roles, permission requests, directory, picker, keypad and settings. CallActivity.kt owns PhoneTheme, CallView, ActiveCallLayout and GuardScreen. AudioSetup.kt owns pairing, Voice self-test and the in-call audio sheet.

**Speech and review**

SpeechSetup.kt supplies engine settings and SpeechPreview. ProtectionController.kt and LiveSpeech.kt supply state. CallRules.kt describes track limits. The debug and release CallReview.kt implementations differ. No transcript preview belongs in a release build.

**Android and gallery**

telecom/src/main/kotlin/phone/GuardCalls.kt and Screening.kt own Android call surfaces. app/src/debug/kotlin/demo contains MainActivity, Setup, Phone, Calls and Preferences for simulated states. The separate developer test kit is outside the consumer app.

**Acceptance checks**

Review Voice, permissions, pairing denial, call waiting, long identities and long transcripts. Try every call action with enlarged text and reduced motion. Keep errors discoverable, red actions reachable and demo labels visible. Verify carrier behavior on a consenting phone before making claims.

## Theme roles

| Role | Light | Dark |
|---|---|---|
| primary | #061449 | #B9C3FF |
| on-primary | #FFFFFF | #202C60 |
| secondary-container | #DEE1FD | #44485E |
| on-secondary-container | #161A2E | #DEE1FD |
| surface | #FBF8FE | #131317 |
| on-surface | #1B1B1F | #E4E1E7 |
| surface-container-low | #F5F2F8 | #1B1B1F |
| surface-container | #EFEDF2 | #1F1F23 |
| surface-container-high | #EAE7EC | #2A2A2E |
| on-surface-variant | #45464F | #C6C5D1 |
| outline-variant | #C6C5D1 | #45464F |
| risk-safe-container | #D8F3DC | #0F5223 |
| on-risk-safe-container | #0A3D18 | #C4EED0 |
| risk-review-container | #FEF0D1 | #633900 |
| on-risk-review-container | #5C3400 | #FFDEAD |
| risk-alert-container | #F9DEDC | #8C1D18 |
| on-risk-alert-container | #601410 | #F9DEDC |
| answer | #146C2E | #6DD58C |
| on-answer | #FFFFFF | #003915 |
| end | #B3261E | #F2B8B5 |
| on-end | #FFFFFF | #601410 |
| identity | #1E2A5E | #1E2A5E |
| on-identity | #DDE1FF | #DDE1FF |
| guard | #000000 | #000000 |
| guard-text | #C4CDE0 | #C4CDE0 |
| guard-button | #19222F | #19222F |
| guard-hint | #A3AFC1 | #A3AFC1 |

## Active speaker call · Live · 14

SIM 1                         00:24 → Unsaved number → Audio active · Rules only → Pause protection → Speaker unknown → Live · Debug · MIXED → [Latest speech line] → Dim screen & guard touches → Mute   Keypad   Speaker   Hold → End call

Keep the SIM and timer first. The speaker view drops the large identity ring to free space. Retain identity, eligibility and the audio badge.

The rule summary can appear in release. Debug speech and timing remain separate. Suggested text belongs only to the optional comparison.

Pin the four call controls and the 64 dp End call below a scroll region. Keep pause visually separate from hang-up. With large text use two rows of two.

## Dim screen and guard touches · Live · 14

Speaker audio captured → 03:00 → Audio active · Rules only → Speaker unknown → [Optional debug line] → Hold for call controls → Touch guard on · Back also unlocks

Enter only from an eligible, single active speaker session. This black surface requests minimum brightness and keeps the screen awake. It is not a system lock.

The numeric counter represents captured speaker frames. A single tap reveals help. Long press or Back restores normal controls and brightness.

Preserve the call status and readable errors. A real screen lock interrupted microphone access on the OnePlus. Do not suggest that locking is safe for capture.

## Speech engine and review · Live + Debug · 24

Speech engine → After-call review · Debug → Check financial terms · Debug → Review last call · 4 lines → Off  /  Automatic → System  /  Offline model → Offline model and VAD verified → Import local model files → Normalizer unverified

After-call review appears only in debug. Enabling it reveals the financial check. The last-call row requires an existing review. During a call, review management is unavailable.

Each speech mode is a separate selectable row. The paired labels here illustrate order only. Show model progress, unsupported system recognition and import failures inline.

The file picker expects encoder.onnx, decoder.onnx, tokens.txt and silero_vad.onnx. Display verification only after checks pass. Keep the normalization limitation visible.

## Private review dialog · Debug · 24

Last call · Debug → 4 lines · Memory only → 01    MIXED    [start – end] → [Original recognition] → Suggested · [alternative] → Delay [ms] → 02    MIXED    [start – end] → Rechecked · No change → Clear                    Close

The secure dialog blocks screenshots. Sort final lines by start time. Each line shows its track, interval, original text, optional alternative or unchanged marker, and delay.

During queued decoding show progress. Distinguish an interruption from an empty completed review. The experimental comparison can add time. Rules continue to use original text.

Clear discards this review. Close preserves it in memory. Another call, disabling review or process exit clears the data. Disabling review turns off the comparison too.

## 00 Splash · Demo

Compose route `Splash`

Brand entry with a shield, brief product title and one way forward. Keep startup interruptible.

**Controls and outcomes**

Get started opens Welcome in the gallery. The real activity routes straight to setup, Recents or an incoming dial intent.

**States and constraints**

Never hold an incoming call behind artwork or a timer.

## 01 Welcome and consent · Live

Compose route `Welcome`

First launch. Place a shield above the prototype notice and a short disclosure panel. Explain local history, optional audio and how to restore the original dialer.

**Controls and outcomes**

Agree and continue opens role selection. Keypad only opens the dial pad. The gallery uses I agree and Not now with a confirmation.

**States and constraints**

Consent to setup does not activate the microphone. Use plain language for people under pressure.

## 02 Default phone · Live

Compose route `Role`

Show the role Android actually grants. Full handles calls. Lite leaves the original dialer in charge. Also support no role.

**Controls and outcomes**

Set as default phone opens the system prompt. A decline may offer Lite. Use Lite mode requests screening. Change default apps opens Android settings. Continue with current roles goes to Permissions.

**States and constraints**

A Full user must restore the previous phone app before choosing Lite. Recheck roles on return.

## 03 Permissions · Live

Compose route `Permissions`

List each permission with its purpose and current access. Include SIM state, contacts, placing calls, history for Full and notifications on Android 13+.

**Controls and outcomes**

Tap a missing row to request access. An allowed row opens app details. Offer Open notification settings and Allow lock-screen calls when applicable. Continue sends Full to Voice and others to Family.

**States and constraints**

Handle denial and permanent denial. Request the microphone in Voice. Never style a pending permission as granted.

## 04 Battery and Autostart · Demo

Compose route `Battery`

Battery and manufacturer setup guide between Permissions and Voice in Demo. Group battery restrictions separately from brand instructions.

**Controls and outcomes**

Battery optimisation toggles the example. Select Xiaomi, Vivo, Oppo or Realme guidance. Continue to voice test opens Voice.

**States and constraints**

The live wizard skips this page. Device settings are external. Preserve a path past unavailable manufacturer options.

## 05 Voice self-test · Live

Compose route `Voice`

Full mode setup and Settings destination. Order permissions, accessibility connection, clean setup, engine results, test entry, automatic options and errors vertically.

**Controls and outcomes**

Your voice and speaker mode opens Accessibility. Clean capture opens pairing. Open keypad for test appears while idle. Confirm each method after a passing signal and listening. Continue or Skip audio setup.

**States and constraints**

Show the last failure and untested states. Signal alone cannot prove intelligibility. See the capture controls page for every switch.

## 06 Pair Clean capture · Live

Compose route `Pair`

From Voice, explain trusted Wi-Fi, wireless debugging, local shell authorization and the notification reply. Keep secret entry outside the app view.

**Controls and outcomes**

Pair this phone starts local pairing when grants are ready and the helper is disarmed. Reply in Android. Choose UPI-safe or Always armed. Back to voice self-test returns. Continue goes to Family or Settings.

**States and constraints**

Show pending, paired, unavailable and failure states. Local network access may be requested on API 37+. Keep the demo code field out of real flows.

## 07 Trusted family contact · Live

Compose route `Family`

Optional family number during setup or from Settings. Show the current selection or No contact selected and explain that SMS is unavailable.

**Controls and outcomes**

Choose contact opens Picker. Remove contact clears the choice. Finish records setup completion and opens Recents for Full or Settings otherwise.

**States and constraints**

No selection is required. Gallery Save and Skip controls simulate the future experience. A saved number does not authorize messaging.

## 08 Keypad · Live

Compose route `Keypad`

Keypad tab or Android dial intent. Center a numeric display, permission rows, SIM choices, four rows of three keys and a bottom action row.

**Controls and outcomes**

Keys 1–9, star, 0 and hash append. Plus toggles the international prefix. Backspace removes one character. Select SIM then Call. Callback flows may open Choose SIM with Cancel.

**States and constraints**

Handle empty input, phone access and SIM failures. Do not intercept emergency routing or add an analysis step.

## 09 Recents · Live

Compose route `Recents`

Full-mode home. Time-based greeting, status banner, All and Missed filters, then a scrollable history. Show name or number, direction, date and callback icon.

**Controls and outcomes**

Banner opens Settings. A live row calls back and may ask for SIM. Lite points to Choose phone role. Retry reloads failed data. The demo can open Summary and filter flagged examples.

**States and constraints**

Show loading, empty, denied, missing callback number and failed states. Make immediate calling unmistakable. No real Flagged filter.

## 10 Contacts · Live

Compose route `Contacts`

Contacts tab. Search field precedes saved-contact exclusion text and rows with initials, name, number and call glyph.

**Controls and outcomes**

Search name or number filters locally. Tap a live row to call. Request missing Contacts access or Retry failed loading. The separate Picker returns a selection.

**States and constraints**

Show loading, no matches and denied access. Long names must wrap without hiding the number. Saved contacts stay excluded.

## 11 Call summary · Demo

Compose route `Summary`

Call detail under demo Recents. Stack identity, outcome, reasons, event times, sample excerpts and feedback actions.

**Controls and outcomes**

Mark as scam or Mark as safe records demo feedback. Call back starts a simulated call. Back to Recents returns to the list.

**States and constraints**

No live verdict history or durable feedback exists. Preserve a clear separation between user labels and detector output.

## 12 Incoming call · Live

Compose route `Incoming`

Incoming Telecom surface. Place SIM and ringing state above avatar, identity, number when named, eligibility and two balanced actions.

**Controls and outcomes**

Decline rejects. Answer accepts. The system notification provides equivalent actions where supported. A second incoming call uses screen 15.

**States and constraints**

Represent checking, saved, trusted, unknown and hidden callers. An eligibility decision is not active listening. Never expose demo variant selectors here.

## 13 Outgoing call · Live

Compose route `Outgoing`

Connect from Keypad, Recents or Contacts. Display SIM, Connecting status, identity, eligibility and the End call control.

**Controls and outcomes**

If Android requests an account, show each SIM as an action. End call disconnects. The system transition to active reveals call controls. Demo Connect call is a simulator shortcut.

**States and constraints**

Keep failures visible. No capture while dialing or ringing. Distinguish connecting, choosing an account and ending.

## 14 In-call · Live

Compose route `Live`

Active or held call. Scroll identity, timer, status, audio actions, optional debug text and errors above a fixed control area. Remove the large ring when speaker capture is active.

**Controls and outcomes**

Mute toggles Unmute. Keypad toggles Close. Speaker shows Speaker on. Hold toggles Resume. End call stays centered. Dim screen & guard touches opens the guard when eligible.

**States and constraints**

Back closes the keypad. A held call cannot send tones. Offer Send remaining digits or Skip digits when requested. See live layouts for controls missing from the original art.

## 15 Second incoming call · Live

Compose route `Second`

Ringing overlay for a second line. Identify current or held calls separately from the incoming identity and SIM.

**Controls and outcomes**

Answer and hold current call requires hold support. End current & answer terminates the first line. Decline incoming preserves it. Swap calls and the other line’s End call action appear when applicable.

**States and constraints**

Suppress analysis during overlapping calls. Do not imply that every carrier supports holding. Distinguish which line each destructive action affects.

## 16 Protection states · Embedded

Compose route `Status`

Status examples in Demo. Live screens combine audio state, engine, rule result and speaker attribution. Keep each meaning legible.

**Controls and outcomes**

Live Pause protection stops capture for the call. Test audio is session-specific. Demo cycles Protected, Review, Alert, Not protected, Needs Wi-Fi and Method switched.

**States and constraints**

Use words and icons. Mixed voice matches have no caller verdict. Failure, lock and silence must remain visible. Green cannot mean a call is safe.

## 17 Full-screen Alert · Demo

Compose route `Alert`

Full-screen alert concept. Use an immediate red treatment, strong icon, calibrated warning, one reason and a dominant end action.

**Controls and outcomes**

End call ends the simulation. The gallery can preview the payment interruption. Reserve the most reachable area for ending the call.

**States and constraints**

The live rules can emit ALERT text. Full-screen takeover and family escalation are future features. No countdown or animation may delay the end action.

## 18 Payment warning · Demo

Compose route `Payment`

Payment warning concept. Explain the active unknown call, why a payment could be risky and what hanging up will do.

**Controls and outcomes**

Hang up ends the simulated call. Continue returns to that call without performing a payment. Keep the two actions visually distinct.

**States and constraints**

No live payment watcher. Never reproduce a payment form, request payment details or suggest a transfer succeeded.

## 19 Notifications & SMS · Partial

Compose route `Notifications`

System-owned surfaces for incoming, ongoing, capture and pairing notifications. The original board also shows family messaging examples.

**Controls and outcomes**

Incoming actions answer or decline. Ongoing offers End call and return. Capture opens the call. Pairing uses an inline reply. Lite provides an informational notice.

**States and constraints**

Android 11 uses a custom banner. API 31+ uses CallStyle for incoming calls. Hide private content when locked. Family SMS remains simulated.

## 20 Settings · Live

Compose route `Settings`

Settings tab. Start with status, then role, Voice self-test, Speech engine, Permissions and Android default apps. Group eligibility separately from theme.

**Controls and outcomes**

Toggle Enable eligibility checks, Unsaved numbers and Hidden numbers. Open Trusted numbers or Family contact. Choose System, Light or Dark. Restore the previous dialer via Android default apps.

**States and constraints**

No All calls option. Gallery-only pages must stay outside live navigation. Reconcile legacy inactive copy with the actual speech configuration.

## 21 Trusted numbers · Live

Compose route `Trusted`

Trusted numbers list reached from Settings. Explain the exclusion, then provide a number field, two add paths and existing entries.

**Controls and outcomes**

Add number submits typed input. Choose contact opens Picker. Tap a Remove row to delete the exemption. The gallery can preview Undo.

**States and constraints**

Show No trusted numbers yet and missing-digit feedback. Removing a trusted entry does not override saved-contact exclusion.

## 22 Audio method · Embedded

Compose route `Audio`

The original method chooser is a demo page. Live controls sit in Voice self-test. Show Clean capture, Your voice and Speaker mode with independent capability evidence.

**Controls and outcomes**

Run self-test and Pair Clean capture navigate in Demo. In live setup, enable confirmed methods and automatic options. During a call choose a manual test or session from Test audio.

**States and constraints**

Clean may fail even after pairing. Your voice is receiver-only. Speaker is mixed and audible to bystanders. Never infer a usable method from nonzero samples alone.

## 23 UPI-safe mode · Embedded

Compose route `Upi`

Debugging preference on the live pairing screen. Present UPI-safe and Always armed as mutually exclusive modes with the current pairing state.

**Controls and outcomes**

UPI-safe requests cleanup after capture. Always armed opens Keep debugging on? with Always arm and Cancel. Back returns to Voice.

**States and constraints**

Show connection or cleanup failure. Explain trusted Wi-Fi and possible banking app restrictions. No claims of universal payment-app compatibility.

## 24 Speech engine · Live

Compose route `Speech`

Speech settings. Show local processing, model checks, review options in debug, consent, mode choices, verification progress and import.

**Controls and outcomes**

Choose Off, Automatic, System or Offline model. Import local model files opens the system picker. In debug, enable review, optional financial checks and Review last call.

**States and constraints**

System requires compatible Android 13+ and Hindi support. Android 11 uses offline speech. Show missing model, checksum, engine and interruption errors. See the review layout.

## 25 AI judge · Demo

Compose route `Judge`

Optional judge concept with Off as default, on-device choice and online choice. Explain consent and data boundaries before selection.

**Controls and outcomes**

Online demo opens consent and simulated key controls. Enable Groq demo requires both. Cancel exits. Never type real keys into preview fields.

**States and constraints**

No live provider is bundled. Never depict an active cloud session, transmit audio or put a real credential in the design.

## 26 Family & payment apps · Demo

Compose route `Apps`

Family and payment settings concept. Distinguish optional contact selection from permission to message. Group monitored apps in a separate list.

**Controls and outcomes**

Choose or change contact, toggle Family SMS, toggle example apps, enter Payment app name, Add payment app and Preview payment warning.

**States and constraints**

No actual message or monitoring. A live family contact only stores a local number. Preserve missing-contact and duplicate app feedback.

## 27 Transcripts & data · Demo

Compose route `Privacy`

Retention and deletion concept. Show the retention choice near its effect, then visually isolate the destructive action.

**Controls and outcomes**

Choose After 1 day, After 7 days or Never in Demo. Delete all data opens confirmation with Cancel and Delete all.

**States and constraints**

No live transcript database or retention policy is active. The real debug review has its own Clear action. Turning off WAV saving does not delete old files.

## 28 About · Demo

Compose route `About`

About and research notice. Separate the app’s purpose, limitations, consent and privacy from technical version information.

**Controls and outcomes**

Review consent returns to Welcome in Demo. Back returns through the gallery. Live notices are distributed across Welcome, Settings and Speech.

**States and constraints**

Use current version data whenever a real About page ships. Warnings are evidence to consider, never proof of fraud.

## 29 Debug & evaluation · Partial

Compose route `Debug`

Debug gallery destination for evaluation examples. Keep release controls separate from test tools. Real recording and speech diagnostics live in Voice and Speech.

**Controls and outcomes**

Gallery WAV toggle only simulates. Tap the sample call to open Evaluation or View all status states. Real Save debug WAV files needs consent and starts off.

**States and constraints**

Never promote debug features into release. No recording, transcript, pairing secret or user number belongs in exported design samples.

## 30 Contact picker · Live

Compose route `Picker`

Shared contact picker. Reuse Contacts layout with a selection prompt and chevrons. No separate Stitch board exists.

**Controls and outcomes**

Choose contact from Trusted or Family. Search then select a row to add the exemption or save the family number. Back returns to the origin. Demo provides Cancel.

**States and constraints**

Selection never places a call. Keep denied, retry, empty and no-match states. Return without change on cancellation.

## 31 Evaluation · Demo

Compose route `Evaluation`

Separate evaluation route under Debug. Display a sample call timeline, measurements, ground truth and editable notes. No separate Stitch board exists.

**Controls and outcomes**

Select Scam, Normal or Unknown. Edit Demo notes. Export demo CSV opens a system destination picker for a sample file. Cancel leaves the preview intact.

**States and constraints**

An example export can write a file. It does not contain live evaluation results. Keep failures and cancellation distinct from successful export.

## Redesign request

Redesign Scam Call Guard for native Android using Kotlin, Jetpack Compose and Material 3. Use the supplied screen IDs, current behavior and named tokens as the baseline. Design for adults in India, including older users and people under pressure during calls. Keep common actions readable in Hindi, English and Roman Hinglish contexts.

First produce two coordinated light and dark color directions. Show Recents, Settings, incoming call, speaker call and dim guard in each. Return old and new role values, contrast checks, typography, icon, radius, spacing and motion changes. Maintain editable components with variants. Then expand the chosen direction across the inventory.

Preserve the order of the four tabs, the 720 dp rail switch, 620 dp content maximum, 48 dp touch targets, 1.3× font reflow and pinned call controls. Keep Answer and Decline separate. Show risk with an icon and words. Treat Answer, End call, Alert, Review and inactive states as distinct semantic roles. A mixed stream has unknown speaker identity. Never imply that audio capture guarantees safety.

Keep Live, Embedded, Partial and Demo scopes distinct. Match each screen to its documented controls and states. Use generic placeholders only. Do not add an All calls setting, change permission or consent gates, invent scores, enable network features, remove failure messages or expose debug data. Keep Android permission and role dialogs system-owned.

Deliver editable frames at 320, 390 and 720 dp, a component library, dual-theme token exports, a navigation diagram and a list of proposed differences. Show the longest text, missing access, interruption, empty, error and recovery variants. Include an implementation map for Compose and identify anything that would require a product behavior change.
