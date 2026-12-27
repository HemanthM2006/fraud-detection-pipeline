# Sprint handoff and restart point

27 Dec 2026, OnePlus 6T demo. User said tomorrow 11 AM. Presentation 28 Dec 11 AM IST. User confirmed freeze 28 Dec 08:00 IST. Check time before editing. After freeze rehearse only except crash fixes and retests.

Open C:\WorkSpace\scam-call-guard-android on this computer. User authorized implementation of C:\Users\shiv2\Downloads\CODEX_MASTER_PROMPT.md following AGENTS.md and docs/BUILD_GUIDE.md. Keep this report current before context runs low. Phase 6 only per docs/AUDIT.md numbering. No Phase 7. Do not push, upload audio, transcripts or numbers, or use real credentials, emergency or financial-service numbers. No call claims without human evidence.

## Final status · 0.6.3 Fast · see final demo phase at end of file

AB3 and AB4 have now been replayed exactly once each under later user authorization. No further replay. See DEMO.md, PHONE_CHECKS.md and SUMMARY.pdf. Stop all work except rehearsal at 08:00 IST December 28.

## Historical checkpoint · superseded

AB1 and AB2 Fast baseline measured on 23 usable prompts. AB2 line 4 unverified after gap checks. Exclude it. AB3 friend and AB4 owner stay sealed even after freeze unless user explicitly authorizes opening. No older WAVs or screenshots for further work. No production changes. Keep original signed 0.6.3 Fast. No release candidate. Gate 1 baseline recorded with limitations. Live delay, real negative controls and exact word timing unavailable. Do not infer zero false matches outside advice.

## Previous Gate 1 checkpoint · superseded by diagnostic ledger below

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

## Fast diagnostic ledger · December 27 evening · freeze confirmed December 28 08:00 IST

Run 0 — Fast, 500 padding, original VAD intervals reconstructed from prior Fast logs, 16 kHz at 16 samples/ms, same peak normalization and hi/transcribe. AB1 and AB2 only. Test-only TuningProbeTest on OnePlus. Both instrumentation tests passed. Baseline flags and rule IDs reproduced. All 23 scored segments contain nonzero PCM, no full-scale clipped samples. Cannot rule out capture distortion. AB2 intervals 2.8–5.4 and 12.8–16.8 s decoded no OTP or advice cues. AB2 line 4 unverified, excluded from all denominators. No assumptions about trailing material. No real benign/noise or live timing labels. Prior full-stream synthetic noise passed. No substitution changes. Seven harmless JVM text controls passed.

AB1 strict credentials 5/10, full targets 9/16, negatives 4/4, false advice 0/4. AB2 strict credentials 7/9, full targets 11/15, negatives 3/3, false advice 0/3. Provisional alignment by read order and time. Any Desk split spelling still triggers R2 on AB2. No inference on unfamiliar voices. Diagnostics reside in private app cache, raw text never logged. Baseline mismatch candidates AB1 line 3 OTP → ulti bhi, 4 OTP absent, 5 UPI PIN → uti pin, 6 UPI PIN → upi free, 9 CVV → cve, 10 AnyDesk → any days, 12 PAN → pen. AB2 line 6 UPI PIN → upi pen, 8 password → pashvaad, 10 AnyDesk → any desk, 12 PAN → tan.

Run lead alone vs Fast baseline. Same 23 segments, two diagnostic gaps excluded. AB1 strict 6/10, all 10/16, negations 4/4, false advice 0/4, misses 3:otp,5:upi_pin,6:upi_pin,9:cvv,10:anydesk,12:pan, rule hits 1R1,9R1,11R3,12R4. AB2 strict 7/9, all 11/15, negations 3/3, false advice 0/3, misses 6:upi_pin,9:cvv,10:anydesk,12:pan, rule hits 1R1,3R1,5R1,7R1,9R1,10R2,11R3,12R4. No verified benign/noise calls.

Run tail alone vs Fast baseline. Same 23 segments, two diagnostic gaps excluded. AB1 strict 5/10, all 9/16, negations 4/4, false advice 0/4, misses 3:otp,4:otp,5:upi_pin,6:upi_pin,9:cvv,10:anydesk,12:pan, rule hits 1R1,9R1,12R4. AB2 strict 8/9, all 12/15, negations 3/3, false advice 0/3, misses 6:upi_pin,10:anydesk,12:pan, rule hits 1R1,3R1,5R1,7R1,9R1,10R2,11R3,12R4. No verified benign/noise calls.

Run english alone vs Fast baseline. Same 23 segments, two diagnostic gaps excluded. AB1 strict 5/10, all 9/16, negations 4/4, false advice 0/4, misses 3:otp,5:upi_pin,6:upi_pin,8:password,9:cvv,10:anydesk,12:pan, rule hits 5R1,9R1,11R3,12R4. AB2 strict 7/9, all 11/15, negations 3/3, false advice 0/3, misses 6:upi_pin,8:password,10:anydesk,12:pan, rule hits 1R1,3R1,5R1,7R1,9R1,10R2,11R3,12R4. No verified benign/noise calls.

Run slow alone vs Fast baseline. Same 23 segments, two diagnostic gaps excluded. AB1 strict 3/10, all 5/16, negations 3/4, false advice 0/4, misses 1:otp,3:otp,4:otp,5:upi_pin,6:upi_pin,9:cvv+card_number,10:anydesk,11:bitcoin,12:account_number+pan, rule hits 11R3,12R4. AB2 strict 5/9, all 8/15, negations 3/3, false advice 0/3, misses 1:otp,2:otp,6:upi_pin,9:cvv,10:anydesk,12:account_number+pan, rule hits 3R1,5R1,9R1,10R2,11R3,12R4. No verified benign/noise calls.

Signal check after isolated runs — 20 ms nonoverlapping frames above 400 PCM16 RMS, diagnostic only. All scored segments had at least 920 ms active, with no full-scale clips. AB2 between line 3 and 5 (12.8–16.8 s) just 40 ms above 400, 140 ms above 32, max frame RMS 870. At 2.8–5.4 s only 160 ms above 400. Direct decodes of the gaps gave no evidence for the disputed advice. It is impossible to tell if never read or missing before WAV. No demonstrated VAD drop. In AB1, 280 ms of activity in the 500 ms before line 9, but adding it did not recover CVV. Most other missed turns had 0–100 ms outside at either edge. Word-level signal quality cannot be certified. No real benign controls assigned. No PIN correction applied.
Variants: lead = 500 ms extra real audio before each turn. Tail = 500 ms extra after. English = en language option on same samples. Slow = 0.8x by linear resampling (also changes pitch). Lead lost the AB1 PIN request rule, tail lost PIN and gift rules. English gained line 4 OTP on identical audio but lost a password and OTP rule and introduced PIN on line 1. Slow lost a negation. All rejected.

Run emphasis alone vs Fast baseline. Same 23 segments, two diagnostic gaps excluded. AB1 strict 5/10, all 9/16, negations 4/4, false advice 0/4, misses 3:otp,4:otp,5:upi_pin,6:upi_pin,9:cvv,10:anydesk,12:pan, rule hits 1R1,7R1,9R1,11R3,12R4. AB2 strict 7/9, all 10/15, negations 3/3, false advice 0/3, misses 6:upi_pin,8:password,10:anydesk,11:bitcoin,12:pan, rule hits 1R1,3R1,5R1,7R1,9R1,10R2,11R3,12R4. No verified benign/noise calls.

Final review — emphasis 0.95 added one AB1 password request hit but lost AB2 bitcoin. No candidate clearly better. Original APK hash unchanged. Debug/release/test builds passed and 135 JVM tests passed. Six paired configurations, 12 targeted probe instrumentation passes. All five variants used the original VAD windows as fixed timing references. Zero new false advice matches, unknown real benign/noise rate. Diagnostic cache files created by the probes removed on the phone. Latest probe is aggregate-only by default. Local run logs under ignored build/rollback/AB1-*-probe.log and AB2 equivalents. Use only confirmed aliases and WAVs. See GATE1.md for expected vs decoded and release decision.

## Final demo phase · 27 Dec 19:02 IST
Step 1 PASS. guard-063-rollback.apk and installed OnePlus com.scamcallguard.demo both 0.6.3 code 9, identical SHA-256 0CD942A437B83BC41F41F547B5FB6DE58AB939FB509C19338D5553279129CC13. apksigner verified v2, certificate SHA-256 db88a5a788a4278769957c505c87316854a9f2fd0944232224ab6d2b3cba16e5. No app installation or data clearing. User now authorizes one Fast replay per held-out recording. Stop all work except rehearsal at 08:00 IST Dec 28.

Step 2 precommit. User confirmed both read lines 1–12 once. AB3 friend, AB4 owner. No transcript previews. Local in-memory RMS timing only before decoding, matched by cadence and order. Approximate intervals, no post-score reassignment. 10 credentials, 16 total targets, four advice negatives per take. Count dropped prompts against reference, no extrapolation from unassigned output. No verified benign/noise or live delay labels. Timing windows in ms [[[1680,2980],[7060,8620],[10740,13640],[17180,19040],[23220,24660],[28200,29900],[33640,34580],[35860,39180],[43240,45520],[50420,51800],[55520,57400],[61120,64040]],[[2360,3580],[7240,8440],[11980,13760],[18900,20000],[24260,25440],[29020,30760],[34320,35340],[38920,40560],[44860,46700],[50820,52120],[56360,58160],[61960,64600]]]

Step 2 COMPLETE. Authorization consumed, never rerun. Original installed 0.6.3 Fast offline replay once each. AB3 friend 2/10 credentials, 4/16 all targets, 4/4 negatives, 0/4 false advice, 0/12 dropped, 4 unassigned segments (0 matches). AB4 owner 7/10 credentials, 11/16 all targets, 3/4 negatives, 0/4 false advice, 0/12 dropped, 4 unassigned (1 rule match, correctness unknown). Combined held-out 9/20, 15/32, 7/8, 0/8, 0/24. No merges. Real benign/noise and live latency unmeasured in replay. Keep separate from tuning. No tuning or second pass.

Step 3. PHONE_CHECKS.md gives six sequential checks. No live human observations received yet. Live displayed delay UNTESTED, request UNTESTED, harmless line UNTESTED, hang-up UNTESTED, next-call reset UNTESTED, offline call UNTESTED. Do not count a replay as a live test. Update if the presenter supplies results before the freeze.

Step 4. Root DEMO.md contains the three-minute live script and labelled prerecorded results. Do not use docs/DEMO.md, which describes Phase 2 simulations.
Step 5. SUMMARY.md and SUMMARY.pdf completed. Single-page PDF rendered and visually checked. No production, rule, setting default or installed APK changes. No further tests on held-out files.
Rehearsal 27 Dec 19:16 IST. Check 1 capture FAILED. No live delay samples (n=0). Guard logged Not protected · Enable accessibility at 19:16:33 and 19:16:37. Android listed the service as enabled but crashed. Rebind and recheck. Checks 2–6 pending.
27 Dec 19:33 IST OnePlus Fast live rehearsal after accessibility recovery. Check 1 PASS retry. Three final MIXED Sherpa log delays match screenshots, 857/757/674 ms, mean 762.7 ms. Check 2 FAIL for consistency. Screenshots show possible secret request on 1 and 3, missed OTP on 2. Checks 3–6 pending.
Account switch 27 Dec 19:36 IST. Read HANDOFF.md first. Next action is check 3, harmless speech. Checks 1 and 2 recorded above. Held-out authorization exhausted. Production unchanged.

27 Dec 19:41 IST · Check 3 PASS. User confirmed a fresh transcript and no warning for each of three scripted harmless lines during the live call. Checks 4–6 pending.

27 Dec 19:46 IST · Check 4 PASS. User confirmed the live indicator stopped and no new transcript lines appeared after hang-up. Checks 5 and 6 pending.

27 Dec 19:53 IST · Check 5 PASS. User confirmed the previous transcripts, warnings and after-call review cleared on the next call. Cellular voice remained connected with Wi-Fi and mobile data off. Check 6 pending.

27 Dec 19:56 IST · Check 6 PASS. User confirmed fresh live text with both data connections off and no warnings or errors. Displayed MIXED delay 693 ms. Call ended and connectivity restored. All six checks complete, five passed including check 1 on retry. Check 2 failed for consistency with warnings on 2/3 requests. Next step is the three-minute rehearsal in root DEMO.md.
