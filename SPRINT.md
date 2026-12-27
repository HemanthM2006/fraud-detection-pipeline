# Sprint handoff and restart point

27 Dec 2026, OnePlus 6T demo. User said tomorrow 11 AM. Assuming computer time IST, presentation 28 Dec 11 AM, freeze 08:00 IST. Check time before editing. After freeze rehearse only except crash fixes and retests.

Open C:\WorkSpace\scam-call-guard-android on this computer. User authorized implementation of C:\Users\shiv2\Downloads\CODEX_MASTER_PROMPT.md following AGENTS.md and docs/BUILD_GUIDE.md. Keep this report current before context runs low. Phase 6 only per docs/AUDIT.md numbering. No Phase 7. Do not push, upload audio, transcripts or numbers, or use real credentials, emergency or financial-service numbers. No call claims without human evidence.

## Latest Gate 1 checkpoint · OnePlus AB1 and AB2 measured

User selected the newest four speaker WAVs by start time. No older WAV opened. AB1 at 18:22:47 IST was the friend alone, AB2 at 18:25:09 was the owner alone. User confirmed lines 1–12 once in order. AB3 and AB4 remain sealed. Never select by recency again if new calls arrive. No held-out replay, annotation, or screenshot analysis. Before the user excluded screenshots, local OCR checked only AB1/AB2 time windows. Exclude screenshot information from all results. No raw recordings or transcripts exported to reports. WAV energy analysis used transient PC memory locally. No audio copied to disk. No changes to app 0.6.3, only the instrumentation APK installed.

The previous two-reader 32-turn protocol below does NOT fit these calls. Do not use pilotDraft for them. Test-only inspection via demo.SpeechReplayTest#localReplay with -e inspectTune AB1 (or AB2) -e fixture $wav -e mode fast (or standard). Exact tuning names are 1798375967692-SPEAKER-MIXED.wav and 1798376109559-SPEAKER-MIXED.wav respectively. Uses in-memory decoding with no transcript file. Only numeric indicators for known terms, segment times and rule IDs logged in ignored build/rollback/AB[12]-*.log. All four instrumentation runs passed including silence, constant and noise controls. Offline debug, release, instrumentation builds and 132 JVM tests passed. No changes to live rules or recognizer.

| Take | Mode | OTP | UPI PIN together | password | CVV | card number | total | never or mat | full WAV processing |
|---|---|---|---|---|---|---|---|---|---|
| AB1 friend | fast | 2 | 0 | 2 | 0 | 1 | 5 | 4 | 14.297 s |
| AB1 friend | standard | 3 | 0 | 2 | 0 | 1 | 6 | 4 | 17.703 s |
| AB2 owner | fast | 3 | 1 | 1 | 1 | 1 | 7 | 3 | 13.554 s |
| AB2 owner | standard | 3 | 1 | 1 | 0 | 1 | 6 | 3 | 17.530 s |

Diagnostic segment counts only. Count each target once per segment before 66 s, a post hoc boundary after the apparent line 12 R4 match on both recordings. Ten scripted credential opportunities and four negatives per take. No attribution of trailing segments. Full files produced 16 and 15 segments, including four later segments each. AB2 has only 11 before cutoff, so align independently before claiming dropped turns, advice false matches or formal recall. Do not infer voice identity from audio. No live delay or confirmed benign/noise interval. Do not interpret processing time as displayed delay.

Both modes gave 12 combined credential occurrences. Standard recovered one OTP but lost one CVV. In AB1 standard an extra PIN appeared alongside OTP outside the PIN section. No exact OBT reproduced. Both modes yielded PEN on AB2 near PIN advice, and AB1 near the PAN line. Avoid blanket mappings. Keep fast trial baseline. Gate 1 formal timing validation and paired control scores still open. Needs phone test. Ask owner to turn USB debugging off after disconnecting.

## Earlier plan only · superseded for these recordings
Scoring and draft timing implemented in app/src/replayTest/kotlin/demo, shared by testDebug and androidTest only. app/build.gradle.kts uses Kotlin test source sets after Java source dirs failed to resolve ReplayScore. app/src/androidTest/assets/pilot.tsv contains independent targets only. No live app changes or release changes. QA review separated strict credential recall and prevented using fast live delays with standard replay. Latest offline assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease testDebugUnitTest passed. XML 131 passed, 0 skipped/errors/failures including 9 new tests. Test asset verified in APK. apksigner verified the rollback and test APK share the same certificate. Log build/rollback/gate1.log. No new emulator/phone run. Needs phone test.

### Operator sequence after calls

1. Leave installed debug 0.6.3 alone. Verify matching signing certificate and version. With idle authorized OnePlus, USB debugging temporarily enabled, use SDK platform-tools adb -s SERIAL install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk only. Do not use connectedAndroidTest on the recording phone (data risk). Use run-as com.scamcallguard.demo ls files/audio-tests to match new files to aliases from times. Resolve ambiguity before opening. No renames of WAVs.
2. In PowerShell set $serial and $wav to confirmed serial and NEW epoch-SPEAKER-MIXED.wav name. Set $alias to AB1 or AB2. AB1 B then A, AB2 A then B. AB3 B then A and AB4 A then B stay sealed until settings, scoring and candidate are frozen. A is the OnePlus user and B the remote friend calling each time. Same two people and script throughout. The holdout measures new takes with familiar voices only. Speaker order is a protocol label, never speaker identification. Two calls per split are a small paired pilot, no claim of generalization.
3. Draft timings without decoding using the following command. It will fail visibly for missing pauses, bad counts or too little noise. Never infer that exactly 32 regions proves correct speech. Verify against actual delivery and corrections independently, manually annotate if necessary. No tuning on held-out results.

    $runner = 'com.scamcallguard.demo.test/androidx.test.runner.AndroidJUnitRunner'
    adb -s $serial shell am instrument -w -e class demo.SpeechReplayTest -e fixture $wav -e pilot $alias $runner

4. Review files/audio-tests/$wav.tune.tsv.draft locally in private storage. Format per row, tab-separated, no header: startMs, endMs (exclusive), request/advice/benign/noise, comma-separated targets or dash, comma-separated negatives or dash. First 16 rows reader one, next 16 reader two, final noise. Check time ranges, skipped words, false splits, trailing noise. When verified, rename only the draft to $wav.tune.tsv with run-as inside files/audio-tests, never overwrite. For AB3 and AB4 only after freeze, set $alias accordingly, replace tune with heldout in filenames and scoring, and add -e frozen true before $runner for both draft and scoring. The test records the alias in a private .pilot sidecar on first draft attempt and rejects split changes. Confirm timestamp and call order before assigning. The flag is an operator confirmation. Never preview unassigned WAVs. Keep one split per WAV. Score mode does not write transcripts. Do not use legacy unscored mode. The instrumentation command prints aggregate results directly and the draft command prints indexed timing ranges. GuardReplay is the log fallback. Record each run per alias and mode. First run fast baseline. Then standard on AB1 and AB2 only once baseline recorded. Keep AB3 and AB4 delays and results out of all tuning decisions.

    adb -s $serial shell am instrument -w -e class demo.SpeechReplayTest -e fixture $wav -e score tune -e mode fast $runner

5. If available add -e liveMs 123,456 before runner using actual complete comma-separated 0.6.3 fast display delay values only (example syntax, never example data). Use GuardSpeech final MIXED delayMs aligned to this call or observed live screen. Review ready delay is different. If missing omit flag, report NA. Replay throughput is not live delay. Compare candidate live separately. Restore debugging and WAV settings.

Primary strictCredentials includes OTP, UPI PIN, password, CVV and card number (10 opportunities per reader as scripted). terms includes all 18 script targets per reader. Exact case-insensitive word sequences after punctuation removal, spaced acronyms do not count. Negations 4 per reader. False counts are control intervals with one or more mixed rule hits. otpPinControls flags even unmatched OTP/PIN mentions on benign/noise. A line earns credit once by greatest positive overlap. Inspect merged/unassigned cases and all no-output runs before accepting; noise has no speech denominator. Aggregate by sums of numerators and denominators, delays by sample count. No missing delays as zeros. Timing uses energy, not ASR, and needs human verification. Freeze reference before comparison.

## Gate 0 baseline

Local branch sprint/measurement from android-app, tag sprint-before-063 at 34737f3a936ac75dbbf3303f8ff27c1713a8f60a. Diff from prompt a1f95df adds only docs/Progress-0.6.3.docx and PDF. Pre-existing untracked fraud-detection-pipeline/ left alone. At Gate 0 there were no app edits, new libraries, model changes, installs, or phone experiments. Read guide §§1–5, milestones and audit. Recognition, audio and rules agents reviewed baseline read-only. Finish full document and code read-through per master prompt, including Phase 4/5 HTML results and UI blueprint. QA and demo agents subsequently reviewed the pilot. Use isolated branches/worktrees for edits, one writer per file, one device owner, wait for reviews at gates.

Gate 0 local rollback verified. Ignored build/rollback/guard-063.apk, 188550185 bytes, aapt com.scamcallguard.demo version 0.6.3 code 9, apksigner verify passed. SHA256 0CD942A437B83BC41F41F547B5FB6DE58AB939FB509C19338D5553279129CC13 matches original. Preserve before root clean or switching machines. With idle authorized phone and matching signature run adb install -r build/rollback/guard-063.apk from root. For newer debuggable version try -r -d. Stop on rejection, never uninstall or clear data without consent. Recheck role, permissions, accessibility, offline files. Reinstall needs phone test.

Offline baseline testDebugUnitTest successful, up-to-date XML 122 tests, zero errors, failures or skips. Sandbox denied Gradle cache lock and Git ref writes, approved local elevated commands worked. SDK from local.properties. Six targeted emulator passes are historical only. No fresh device result.

| Evidence | 0.6.3 historical | Candidate |
|---|---|---|
| Test 3A fast | 1/4 financial terms, 4/6 negations, 0 unexpected matches, 1088 ms mean displayed delay | untested |
| Test 3B | 1/4 financial terms | untested |
| New consented evaluation | 0 takes scored | 0 takes scored |

Both Hindi negations and Hinglish OTP/password missed per prompt. No general accuracy estimate. Keep 0.6.3. No basis for 0.6.4.

## Architecture and ranked hypotheses

1. Mixed speakerphone signal and short acronyms may lose consonants before decoding. Inspect missed intervals locally for level, clipping and blocked frames. Debug WAV is post boost/balance, blocked frames omitted. Never amplify twice.
2. Silero boundaries or Whisper tail padding may truncate terms. Compare standard single pass and fast on identical tuning takes, retries off. Then vary one audio parameter at a time.
3. Language mismatch. stt/src/main/kotlin/speech/Speech.kt uses sherpa-onnx 2.0.4, Swift INT8 encoder/decoder, hi/transcribe, CPU up to four threads, greedy, 1000 default vs debug 500 tail frames. English retries are review suggestions only. Test en separately. Synthetic replay fast 11/16 vs standard first pass 9/16 is smoke evidence only.
4. Live app uses first pass mixed Speaker unknown, rules only. Missing words cannot be restored by classifiers. Spaced acronyms already supported. Reference review found OTP nahi batana and OTP nahin batana can trigger ALERT. Require observed tuning evidence, paired benign controls and documented parity before changes. Say check the wording. Never infer intent.

Recognition agent sources, Apache-2.0 runtime and upstream model cards. No new weights adopted. Verify export terms before switching. No initial prompt or temperature in pinned config, no Whisper transducer hotwords.
- https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.4/sherpa-onnx/csrc/offline-recognizer-whisper-impl.h
- https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.4/sherpa-onnx/csrc/offline-whisper-model-config.h
- https://huggingface.co/Oriserve/Whisper-Hindi2Hinglish-Swift
- https://huggingface.co/Oriserve/Whisper-Hindi2Hinglish-Prime
- https://huggingface.co/Oriserve/Whisper-Hindi2Hinglish-Apex

## Next account

Then follow master gates 2–6. No release unless held-out and phone recall clearly improve, negations hold, no new false matches, mean displayed delay ≤1500 ms and all tests pass. Finish docs/DEMO.md review, labelled recorded fallback and three-minute rehearsal. Existing docs/DEMO.md is prior work. No recorded fallback verified yet.

Needs phone test: clean and upgrade installs on safe test device, role and denied permissions, speaker fallback, both speech directions, pause, lock, audio loss, hang-up/reset, trusted exclusion, back-to-back and long calls, low battery, offline replay in airplane mode, memory/ANRs and all demo screens. Never place an emergency test call.

## Earlier baseline build before Gate 1
Fresh offline assembleDebug :app:assembleRelease testDebugUnitTest --rerun-tasks passed in 52 s, 544 tasks executed. XML totals 122 passed, zero failures, errors or skips. Log build/rollback/fresh.log. Release unsigned. Additional verified identical rollback outside build at guard-063-rollback.apk in project root, ignored by Git. No device install attempted. Resume Gate 1.
