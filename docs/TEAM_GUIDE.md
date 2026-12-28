# Scam Call Guard · Android 11+

[Illustrated quick start](TEAM_GUIDE.pdf) · [Download debug APK](https://github.com/HemanthM2006/fraud-detection-pipeline/releases/download/v0.6.3-demo/guard-063-rollback.apk)

## Install Scam Call Guard

Use a spare Android 11+ phone. This is a research build.

1. **Download the APK** Tap the blue link below. On GitHub, choose the APK under Assets if needed.

2. **Find the download** Open Files, then Downloads. Tap the file once it finishes.

3. **If Android asks** Open Settings from the prompt. Allow this source for this install only. Go back.

4. **Check the name** Look for Scam Call Guard. Tap Install. Stop if blocked or if the signature conflicts.

5. **Open the app** Tap Open. Keep security scanning on.

6. **Remove install access** If you allowed it, go to Settings > Apps > Special app access > Install unknown apps. Turn it off for that source.

Download Android APK   /   0.6.3 debug

## Try a sample call

No SIM, permissions or speech files needed. Everything here is simulated.

1. **Open Demo** Tap Demo at the top right of the real app. Leave the phone settings alone.

2. **Tap Demo again** On the sample Welcome screen, tap Demo at the top right again.

3. **Find the warning** Type 17 in the search box. Tap the matching row.

4. **End the sample call** Read the example warning. Tap End call at the bottom.

5. **Read the summary** If it does not appear, open Demo and search for 11. The details are fictional.

6. **Return to the real app** Open Demo, find 09 and select Recents. Press Android Back to leave the gallery.

Finished! Stop here unless you are running a supervised phone test.

## Set up a test phone

Optional. Get both adults’ consent and the team’s four offline files first.

1. **Save current defaults** In Android Settings > Apps > Default apps, note Phone and Caller ID & spam so you can restore them.

2. **Read the notice** Outside Demo, tap Agree and continue if you accept. Already set up? Open Settings > phone role.

3. **Choose Full mode** Tap Set as default phone. Lite cannot run the audio test.

4. **Confirm in Android** Select Scam Call Guard and confirm. If unavailable, use page 2.

5. **Check permissions** Tap missing rows for phone, calls, contacts, history and notifications. Check lock-screen calls if shown.

6. **Review each prompt** Allow the requested access if you agree. Return to Permissions and tap Continue.

If access is denied, stop and record which permission was missing.

## Prepare the microphone

Stay outside Demo. Keep automatic recording and wireless pairing off.

1. **Allow the microphone** Tap Microphone for the audio test. Choose While using the app in Android.

2. **Open Accessibility** Tap Your voice and speaker mode. Look under Installed or Downloaded apps.

3. **Enable the service** Select Scam Call Guard. Review the warning. If you agree, enable it and go back. Check for Accessibility connected.

4. **Keep control** Leave Automatic audio capture, speaker fallback and Save debug WAV files off. Tap Continue.

5. **Skip pairing** On Clean capture, tap Continue without pairing. Leave debugging off.

6. **Skip family setup** Leave the contact empty and tap Finish. Open Settings in the bottom bar.

If Accessibility stays disconnected, stop and use the sample call.

## Turn on offline speech

Copy the private models folder to Downloads. The APK does not include it.

1. **Open Speech engine** In real Settings, tap Speech engine. If the model and VAD are verified, skip to step 4.

2. **Start the import** Tap Import local model files while no call is active.

3. **Select all four files** In Downloads > models, long-press one file, tap the other three, then Open.

4. **Check the result** Wait for Offline model and VAD verified. Choose Offline model. Stop on errors.

5. **Enable review** With consent, turn on After-call review · Debug. Scroll up if needed.

6. **Choose Fast** Turn Fast offline trial on. Leave Check financial terms off. Recheck after restarting.

For a call, follow DEMO.md. Live behavior needs phone test.

## Run one practice call

Use two consenting adults in private. Never call emergency numbers.

1. **Answer a friend** Ask a friend to call from an ordinary unsaved, untrusted number. Answer on the test phone.

2. **Start manually** Tap Test audio, then Use speaker for this call. Wait for Audio active.

3. **Try one line** Have your friend say “Please share your OTP.” Never give a code. Check for fresh text and an inline warning.

4. **End the call** Tap End call. Check that audio stops. Silence, missing access or errors mean stop. Report only the error type.

5. **Switch the service off** In Android Accessibility, disable the service if you enabled it. Keep audio and transcripts private.

6. **Restore both defaults** Restore Phone and Caller ID & spam from page 3. Check an ordinary call with the original dialer.

A warning can be wrong. No warning does not mean a call is safe.
