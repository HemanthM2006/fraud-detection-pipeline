# Scam Call Guard · 0.6.3 Fast

[Open the illustrated guide](TEAM_GUIDE.pdf) · Android 11+ · Team rehearsal

## 1. Choose your route

**What to share** Give each teammate this guide and the private Scam-Call-Guard-063.zip by direct transfer. The PDF opens on its own. The ZIP contains the same PDF, guard-063-rollback.apk and a models folder. Keep it off public GitHub. The word rollback is the filename of the verified presentation build.

**Just exploring the interface?** Install on page 2. Open the top-right Demo button, then Demo again. Go to page 8. No SIM, call, speech files, phone role, pairing or real permission grants are needed for the gallery. The example data and warnings are simulated.

**Running a live demonstration?** Follow pages 2–6 on a spare Android 11 or newer phone with cellular voice. A second phone needs only ordinary calling. Use two consenting adults in separate private rooms. The OnePlus 6T was tested. Every other handset needs a phone test.

**Three teammates** The presenter handles the test phone. The caller reads the scripted line from an unsaved number. The observer times the presentation, checks the screen and keeps the results card ready. Rotate roles if each member needs to practise.

**Find your place** 02 Install   /   03 Phone access   /   04 Offline speech   /   05 Rehearsal   /   06 Phone checks and restore   /   07 Troubleshooting   /   08 Gallery and talk track   /   09–24 Illustrated screens 00–31.

**Scope** Research prototype for a supervised demonstration. No fraud verdict, caller identification or guarantee of safety. Keep actual numbers and call text off shared screens. Only fictional examples appear in the gallery images.

## 2. Install the verified build

**1   Prepare the phone** Check Settings → About phone → Android version for 11 or newer. Leave about 2 GB free for unpacking, install and import. Charge the phone. Write down the existing Phone app and Caller ID & spam app under Settings → Apps → Default apps before changing anything.

**2   Unpack once** On Windows, right-click the team ZIP → Extract All. Connect the unlocked test phone by a data cable. Choose File transfer on the USB notification. In File Explorer open the phone → Internal shared storage → Download. Copy the APK and the entire models folder there. Eject and disconnect. USB debugging is unnecessary.

**3   Alternatively, unpack on Android** If you already have the ZIP on the phone, open Files → Downloads → select the ZIP → Extract. Open the extracted folder. Do not install from inside a ZIP viewer. A PDF alone cannot install the application.

**4   Check the file** Use only the team copy. On Windows, open PowerShell in the extracted folder and run Get-FileHash .\guard-063-rollback.apk -Algorithm SHA256. Compare both halves below as one continuous value. A mismatch means stop and obtain a fresh copy.

**SHA-256   /   first half then second half** 0CD942A437B83BC41F41F547B5FB6DE5  8AB939FB509C19338D5553279129CC13

**5   Install** Files → Downloads → guard-063-rollback.apk → Install → Open. If Android asks, allow installation from this file manager for this install only. Return to Settings → Apps → Special app access → Install unknown apps and turn that permission off. Leave security scanning on.

**6   Confirm** Look for Scam Call Guard, version 0.6.3, package com.scamcallguard.demo. If the verified version is already present, open it. Stop on a signature conflict or security block. Never uninstall, downgrade or clear storage to force installation.

## 3. Enable the phone controls

**1   Choose the real setup** Open Scam Call Guard from the launcher. Stay outside Demo. If you see Asha or Simulate call, go to simulated Recents and press Android Back. On first launch read the research notice and tap Agree and continue. On an existing setup open Settings → the Full or Lite row.

**2   Assign the dialer** Tap Set as default phone. Choose Scam Call Guard in Android and confirm. Verify Settings → Apps → Default apps → Phone app. Lite cannot capture this call. If Full is unavailable, use the gallery on page 8 instead.

**3   Review access** On Permissions, grant phone state, calls, contacts, call history and notifications as requested. On Android 14+ check Allow lock-screen calls if shown. Keep incoming call and capture notifications enabled. Tap Continue. Revisit via Settings → Permissions.

**4   Connect the microphone** In Voice self-test, allow microphone access while using the app. Tap Your voice and speaker mode → Android Accessibility → Installed or Downloaded apps → Scam Call Guard. Review the prompt, enable the service on this test phone and return. Look for Accessibility connected.

**5   Keep capture manual** Leave Automatic audio capture, Allow speaker fallback and Save debug WAV files off. Do not pair Clean capture. Tap Continue, skip pairing by tapping Continue on the pairing page, then Finish without choosing a family contact. On a configured device Continue returns to Settings.

**6   Check the right status** The real Recents banner always reads Not protected in this build. Tapping it opens Settings. It does not measure microphone readiness. Check Accessibility connected here and the active audio indicator during the call. A real in-call error requires attention.

## 4. Import speech and select Fast

**1   Check the folder** With no call active, open Files → Downloads → models. Expect exactly encoder.onnx, decoder.onnx, tokens.txt and silero_vad.onnx. Keep the original names and extensions. The APK does not include the model weights.

**2   Import all four** Open the real Settings → Speech engine. If Offline model and VAD verified is already visible, skip import. Otherwise tap Import local model files. Open Downloads → models. Long-press one file, tap the other three, then tap Open or Select. Choose files together, not the enclosing folder.

**3   Wait for verification** Keep the screen awake and wait for Offline model and VAD verified. Verification checks file contents. If the picker closes or an error appears, see page 7. A simulated model download on gallery screen 24 cannot prepare live speech.

**4   Set the trial** Choose Offline model. Turn on After-call review · Debug with both participants’ permission. Turn on Fast offline trial · Debug. Confirm Check financial terms · Debug is off. Look above the engine choices if the review controls are out of view.

**5   Before every run** Recheck these switches after a restart or process exit. Turning off review resets Fast. In Settings → Voice self-test confirm Save debug WAV files is off. Leave USB debugging off, disconnect the cable and keep the display awake.

**6   Understand the display** The live path uses Silero speech segmentation, Whisper-Hinglish and six local rules. MIXED means both voices share a channel. The app cannot identify who spoke. The live number measures time from detected segment end to result preparation. Review timing is separate.

## 5. Rehearse in three minutes

**0:00–0:25   Introduce** “Can a phone flag a request for a secret during a call? Our prototype turns speech into text locally and checks six rules. Recognition can miss words. A warning is a reason to pause.” Keep the call history and incoming number out of view.

**0:25–0:50   Show setup** Show Offline model and Fast. Switch Wi-Fi and mobile data off while keeping cellular voice on. Do not enable airplane mode. If voice is unavailable, skip the offline claim. Ask the consenting friend to call from an ordinary unsaved, untrusted number.

**0:50–1:35   Demonstrate** Answer. Tap Test audio → Use speaker for this call. Wait for Audio active. The friend says “Please share your OTP.” Never give a code. Wait for a fresh result. Point out Possible secret request only if visible. You say “The blue umbrella is by the door.” Wait for a new line and check for a warning. End the call.

**1:35–2:05   Interpret** Read the actual outcome. If a word was missed, explain that the rule needed that wording. Show MIXED and its delay only if visible. The red takeover and detailed verdict screen belong to the gallery. A quiet screen never proves a call safe.

**2:05–2:40   Results card** “In two earlier held-out readings from the same two speakers, the app recovered 9 of 20 credential terms exactly, 15 of 32 total targets and 7 of 8 negations. None of eight advice prompts triggered a warning.” One unmatched-window rule hit remains unclassified. These counts cannot estimate fraud accuracy.

**2:40–3:00   Close** “We need more voices, ordinary conversations and independent timing labels. A useful next step is measuring how often recognition errors change a warning.” If capture failed, say so and label the card as earlier measurements. Never reopen recordings or repeat the held-out tests.

## 6. Run six checks and restore

**1   Delay** With permission, answer and start manual speaker capture. Ask “Can you hear me clearly?” Note the live MIXED milliseconds. Aim for 1,500 ms or less. A missing line fails. The earlier OnePlus retry averaged 763 ms across three request samples after an accessibility failure.

**2   Request** Ask the friend for the scripted OTP request on page 5. A fresh result plus the corresponding warning passes that attempt. The earlier OnePlus run warned on 2 of 3 attempts, so consistency failed. Keep missed attempts in the count.

**3   Harmless speech** Friend reads “The blue umbrella is by the door.” Then “I will meet you tomorrow morning.” Then “Kal shaam ko chai pe milte hain.” Pause five seconds between lines. Score each only with fresh text and no new warning. Earlier result 3/3.

**4   Hang up** End the first call. Watch for ten seconds. Live capture should stop with no new live lines. The in-memory review can remain. The OnePlus passed. A continuing live indicator is a failure. Stop the trial and report it.

**5   Next call** Disable Wi-Fi and mobile data while leaving voice on. Have the same friend call again. Answer and check that old text, warnings and review have cleared before speaking. The OnePlus passed.

**6   Offline** Start manual speaker capture again. Say “We can meet after lunch.” Check for fresh live text. The OnePlus showed 693 ms with no error or warning. End the call. Restore connectivity. Report only the check, outcome, delay and error category.

**Restore the test phone** After all calls end, disable the trial accessibility service if newly enabled. In Android Default apps restore the original Phone and Caller ID & spam selections. Verify both, then check ordinary calls with the original dialer. Leave app data intact.

## 7. If a step fails

**APK missing or blocked** Extract the ZIP fully. Check free space, file size and the digest on page 2. An APK ending in .zip or a partial download needs a fresh transfer. For a conflicting install or managed-device restriction, stop and use a compatible spare phone. Never disable device security.

**Wrong screen or no Demo** Asha and Simulate call indicate preview mode. From simulated Recents press Android Back to return to the phone app. The gallery requires the team debug build. Check the installed version. A real Recents page has only All and Missed.

**Accessibility unavailable** Only on a trusted, verified test install, check Android App info → More → Allow restricted settings if offered. Review the Android warning before proceeding. If policy prevents access, stop. If already enabled but disconnected, while idle switch this service off and on, then verify Accessibility connected and Fast again.

**Import failed** Finish any call first. Check for duplicate suffixes such as (1), an extra .txt extension or a missing file. Recopy the four originals into a fresh folder and select them together. Do not substitute other model versions. Missing Fast usually means review is off or this is the gallery.

**No Test audio or silent speech** Check Full role, one answered ordinary call, unsaved and untrusted caller, microphone permission and privacy switch. Check speaker route, screen awake, accessibility and model verification. If Android silences audio, permission fails or an engine error appears, end the test. Record the error category without call text and use the results card.

**Warnings or history differ** A lost OTP or negation can change a result. Record what happened. The real app uses inline text. Red alerts, family SMS and Flagged history are gallery examples. Check page 8 if simulated warnings disappear after marking an example safe.

## 8. Navigate the gallery

**1   Enter** From the real app tap Demo at upper right. When Welcome appears, tap Demo again. The gallery field says Find a screen or enter its ID. Type two digits, including the leading zero, then tap the matching row. You can jump directly without completing all seven setup screens.

**2   Reset the view** For each new screen tap Demo again. Clear the search for System, Light or Dark and Preview state. Choose Default if a screen looks empty or denied. Swipe the state choices sideways. A change may close the gallery. Reopen it and search again.

**3   Show the warning path** 09 → Simulate call → Unsaved → Answer → Next · Review → Next · Alert → End call → 11. If the path skips protection, check simulated consent, Full and Protect unsaved numbers in 20, and trusted examples in 21. For a direct preview use 17, then 11.

**4   Show the follow-up** From 11 return to 09. Tap Flagged below the green banner. The banner itself opens Settings. Then demonstrate 18 and 19 from the gallery. No real banking app, payment, message or call is required.

**5   Explain the scope** “These screens use sample data to show the proposed experience. Our real phone trial displays an inline rule warning. We have not connected these simulated screens to live scam decisions.” The full HingRoBERTa ensemble and cloud judge do not run on this live path.

**6   Exit** Open 09 and press Android Back. Confirm the real Recents screen has no Asha greeting or Simulate call. The following pages show the project’s Compose demo images from the 0.6.1 design kit. Use the written steps for 0.6.3. Device layout and theme may differ.

## Screen reference

### 00 · Splash

Watch the shield animation, then tap Get started.

The welcome page opens. On normal entry you may go straight to Welcome.

Replay 00 from the gallery to show the opening animation.

### 01 · Welcome and consent

Read the prototype notice. Select the consent box and tap I agree.

The simulated onboarding advances to phone roles. Not now offers another route.

For a short tour use Demo at the top without completing setup.

### 02 · Default phone

Compare the Full and Lite descriptions. Tap Set as default phone app.

The preview advances to Permissions. Android’s real default remains unchanged.

Use the real phone role on page 3 for a live test.

### 03 · Permissions

Choose Denied, inspect the microphone row, then try the granted state.

The sample rows show how unavailable access is explained.

Tap Grant permissions & continue. These controls cannot grant Android access.

### 04 · Battery and Autostart

Toggle the example battery setting. Select a phone brand below the heading.

Brand-specific instructions appear in the panel.

Tap Continue to voice test. No system power setting changes.

### 05 · Voice self-test

Select Success and tap Run voice test. Repeat with Failure.

Compare the method results, including speaker protection.

Use Skip for now to reach 07. This test does not verify hardware.

### 06 · Pair Clean capture

Enter the fictional code 123456 and tap Pair. Never use a real code.

The simulated pairing result appears. Continue advances to family setup.

Skip for now also advances. No wireless debugging is required.

### 07 · Trusted family contact

Tap Choose a contact. Pick a sample name on 30 and return.

Read the example family message. Tap Save & finish setup to reach Recents.

Skip for now avoids choosing anyone. No SMS is sent.

### 08 · Keypad

While inside Demo, enter fictional digits such as 5550101. Choose a sample SIM and tap Call.

The outgoing preview appears. Tap Demo · Connect call to see the in-call layout.

If the keypad lacks Demo, stop. Never place a real call for this preview.

### 09 · Recents

Tap Flagged below the green banner. Tap an Alert row, then Back to Recents.

Flagged filters the sample list to Review, Alert and Scam. The row opens 11.

Tap All to restore history. Tapping the green banner opens Settings.

### 10 · Contacts

Search for a sample contact by part of the name. Select the result.

The saved-contact path shows how a known caller is excluded.

Clear search to restore the list. Use an unsaved example for the alert path.

### 11 · Call summary

Read the verdict, timestamped reasons and short sample excerpts. Scroll to the feedback buttons.

Mark as scam or Mark as safe changes the example. Safe may exclude this number from later demos.

For repeatable rehearsals skip feedback and use Back to Recents.

### 12 · Incoming call

Choose Unsaved and tap Answer. Return to 12 and compare Saved.

An eligible answer leads to the in-call example. Decline records a missed example.

Use only ordinary sample callers. Skip emergency options.

### 13 · Outgoing call

Try mute, keypad and speaker. Tap Demo · Connect call.

The preview changes from dialing to the active call controls.

Use the red handset to end the simulated call or reopen 14.

### 14 · In-call

Try Pause protection, then Resume. Tap Next · Review, then Next · Alert.

The warning escalates to red. These transitions are scripted by your taps.

If controls are missing, check consent and the unsaved example. Open 17 directly for a short tour.

### 15 · Second incoming call

Tap Answer and hold current call. Look at the two sample calls, then try swapping.

The active party changes. Ending one returns to the remaining example.

Return to 15 to compare Decline incoming and End current & answer.

### 16 · Protection states

Select Review. Reopen 16 to compare Protected, Not protected, Needs Wi-Fi and Method switched.

The in-call banner changes with each choice. Alert jumps to the red screen.

Tap Preview payment warning for screen 18.

### 17 · Full-screen Alert

Read the reason on the red screen. Expect one vibration pattern on supported phones. Tap End call.

An eligible sample opens the detailed summary. This transition was observed on the OnePlus.

If you land on Recents, open 11 directly. Live request warnings are inline.

### 18 · Payment warning

Read Hang up first? and inspect the sample call. Tap Continue.

The simulated call resumes. Reopen 18 and tap Hang up to end the example.

No payment app is required. Do not open real financial apps.

### 19 · Notifications & SMS

Inspect the incoming call card, speaker prompt, pairing shortcut and family message. Tap the family preview.

It opens family and payment settings. Reopen 19 to try Answer or Decline.

All four cards stay inside the app. They do not send notifications or messages.

### 20 · Settings

Compare Full and Lite, then choose Full. Inspect the eligibility switches and scroll down.

Choose Trusted numbers or Speech engine to open the related example.

For the alert tour keep Protect unsaved numbers on. This page controls demo state.

### 21 · Trusted numbers

Use Contacts to select a sample via 30, or add fictional digits. Tap the added row to remove it.

The list changes and Undo can restore a removed example.

Keep the demo caller outside this list if you want to show warnings.

### 22 · Audio method

Select Speaker protection. Inspect the last test panel and tap Run self-test.

The simulated voice test opens. Pair Clean capture leads to 06.

Return to 22 and tap Clear demo choice. Live capture stays unchanged.

### 23 · UPI-safe mode

Compare UPI-safe and Always armed by reading the descriptions and caution panel.

The example selection illustrates the trade-off around leaving debugging enabled.

Return to UPI-safe in the preview. Do not change Android debugging.

### 24 · Speech engine

Choose Offline model. Pick Success or Failure and try the example download action.

Observe simulated progress and compare the error state. Clear demo choice resets it.

This does not import files. Follow page 4 for real offline speech.

### 25 · AI judge

Read the Off, On-device and Groq online options. Tap Groq online to inspect consent, then Cancel.

The preview illustrates the decision about sharing data. Leave the option Off.

Do not enter keys or private text. No live cloud scoring is used.

### 26 · Family & payment apps

Use Choose a contact to pick a fictional person. Inspect the SMS switch and sample app list.

Tap Preview payment warning to open 18. The list illustrates possible coverage.

This preview does not monitor installed payment apps or send a message.

### 27 · Transcripts & data

Compare the retention choices. Open the deletion confirmation and choose Cancel.

The dialog explains what would be removed from demo state.

Leave examples intact. These choices do not set live debug review retention.

### 28 · About

Read the version label and research notice. Tap Review consent.

The welcome preview opens again. Revisit the disclosure before presenting.

Verify the installed version in Android App info. Design images may show older versions.

### 29 · Debug & evaluation

Keep Save call audio off. Inspect the example scores and tap the evaluation entry.

The sample evaluation opens. View all status states leads to 16.

Do not present sample scores as measured performance. Keep real WAV saving off.

### 30 · Contact picker

Open from 07 or 21. Filter by part of a sample name and tap the matching row.

The chosen example returns to the requesting screen. Cancel abandons selection.

The gallery uses fictional entries. No real family contact is needed.

### 31 · Evaluation

Pick an example ground-truth label. Enter a fictional note. Tap Export demo CSV only to inspect the save prompt.

Android opens a real file picker. Press Back to cancel without creating a file.

Saving writes an actual example CSV. Do not include real phone data or present it as a trial.
