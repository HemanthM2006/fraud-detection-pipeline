# Scam Call Guard | Account handoff · 27 December 2026

**Latest Phase 6 checkpoint.** OnePlus 0.6.2 Test 3A is complete. See SPEECH.md and DETECTION.md. Version 0.6.3 passed local builds and emulator checks. Update the idle OnePlus in place and verify Fast offline trial before repeating 3A. No phone result for 0.6.3 yet.

**Later Phase 6 checkpoint.** The 0.6.1 live retest screenshots have been scored in DETECTION.md and SPEECH.md. Version 0.6.2 debug passed the emulator comparison. OnePlus update and phone test pending. Follow SPEECH.md before using the older resume instructions below.

## Paste into the next chat

> Open the existing C:\WorkSpace\scam-call-guard-android workspace on android-app. Read AGENTS.md, docs/ACCOUNT_HANDOFF.md, AGENT_HANDOFF.md, BUILD_GUIDE.md, AGENT_PROMPTS.md, AUDIT.md, ISSUES.md, PHASE4_RESULTS.html, PHASE5_RESULTS.html, SPEECH.md, CAPTURE.md and DETECTION.md under docs. Check git status -sb and git log before changes. Preserve all work including the untracked nested fraud-detection-pipeline/ checkout. Phase 6 is authorized. Focus on speech accuracy first. The OnePlus 6T owner confirmed setup for the 0.6.1 caller-only comparison. Ask whether results are ready before requesting another call. Group settings by menu path, give one test at a time and wait. Commit meaningful changes locally. No push, PR or Phase 7.

## Where to resume

The owner confirmed readiness, with no new call result yet. The debug update was installed during this session. Older 0.6 installation notes and Phase 5 resume prompts are historical. If the app restarted, verify 0.6.1 and re-enable both temporary switches. Never uninstall or clear app data to resume.

- OnePlus 6T, Android 11, API 30, com.scamcallguard.demo. Full phone mode, default dialer, accessibility bound, microphone and contacts granted. Settings → Speech engine → Offline model verified with VAD, After-call review · Debug ON and Check financial terms · Debug ON. WAV saving OFF.
- Private consented speaker trial with an ordinary unsaved, untrusted caller. Keep boost, balancing and touch guard as tested. USB debugging and Wi-Fi off, unplug, no headset, mobile data on, display awake. Never use emergency or financial service numbers or actual secrets.
- Repeat 2C only if still pending. Owner silent, caller reads once each with a pause. Script cues in order are “OTP mat batao”, “Apna OTP kabhi share mat karo”, “Apna PIN kisi ko mat batao”, “Password kabhi share mat karo”.
- Under Speech engine → Review last call wait for processing. Compare original and suggestion for keyword, verb, negation, delay and any unexpected match per turn. Count unchanged lines in both totals. Collect aggregate counts only. Check ordinary speech separately for false suggestions. Clear review and disable temporary speech, capture and speaker settings afterward.

## What changed and what the evidence supports

| Stage | Outcome |
|---|---|
| 0–3 | Audit and constraints, debug test kit, 32-screen Compose demo, Android Telecom phone and Lite screening. Demo states include planned features. |
| 4 | Speaker fallback, level controls, dim guard and audio loss recovery. Screen-off capture remains unreliable. Speaker audio mixes both voices. |
| 5 | Offline Whisper-Hinglish and Silero VAD, boundary fixes, preloading, visible call controls and queued review. Owner confirmed four complete scripted lines plus two extra turns, acceptable speed, 8/10 subjective accuracy and no interruptions. Review cleared and settings restored. |
| 6 rules | Six rules, 63 Python comparisons, 12 synthetic policy sequences, track-aware DigitGuard and optional provider interfaces. Rules only on device. MIXED cannot establish caller identity. |
| 6 test 1 | Four benign turns appeared with Speaker unknown, acceptable speed and no unexpected warning. |
| 6 test 2 | Four safety reminders preserved negation, mean 939 ms. Hindi OTP substitution persisted in review. R1 also misses a verb spelling. |
| 2B | Owner alone spoke seven turns including retries. All retained negation, mean 1198 ms. Three PIN attempts missed the keyword. |
| 2C baseline | Caller alone read four turns once. OTP 1/2, PIN 0/1, password 1/1. All retained negation. No warning. Delays 1065, 1254, 1252 and 1183 ms. Only turn two matched R1 with negation removed. Silence from the rules does not prove correct handling on the other turns. |
| 0.6.1 | Optional offline spelling and selective English retry. Original text feeds rules. Suggestions must preserve digits and negation. Emulator tuning set improved 9/16 to 10/16 with one password recovery, no additional OTP, PIN or CVV. Four ordinary controls clean, three noise fixtures silent. Needs phone test. |

## Remaining work and checks

1. Record the comparison in DETECTION.md and SPEECH.md. Separate speech substitutions from rule vocabulary gaps. Avoid indiscriminate phonetic replacements. Recheck normalizer parity and independent evaluation data.
2. Resume Phase 6 only after reviewing accuracy. Check pause, lock, audio loss, end, next-call reset, speech off, self-test and trusted/saved exclusions. Real caller attribution, escalation and DigitGuard need verified separate tracks. Emergency checks only on emulator.
3. Phone models, tokenizer, config, normalizer, golden fixtures and held-out calls remain missing. See DETECTION.md and ISSUES.md. Keep judge off. Never upload audio or transcripts.
4. Kotlin and Compose only. Preserve section 7 interfaces. Surface failures. No new libraries without approval. Run offline builds and tests after changes and specify phone checks.

Validated with `.\gradlew.bat --offline assembleDebug :app:assembleRelease test :app:assembleDebugAndroidTest`. Debug unit reports total 120 passed, zero failures, errors or skips. Building the instrumentation APK does not establish a phone result.

## Design deliverables

See [49-page blueprint](ui/Scam-Call-Guard-UI.pdf), [Markdown](ui/BLUEPRINT.md), [portable kit](ui/Scam-Call-Guard-UI-kit.zip) and [design prompt](ui/REDESIGN_PROMPT.txt). The kit includes 126 design and demo images, screen and token JSON. Live diagrams are schematic. No app redesign was applied.

## Recovery and history

Prefer the existing folder. The cached origin/android-app ends at d47f16f. A remote clone alone may omit local work. On a different machine use the private Git bundle in a new directory with `git clone -b android-app Scam-Call-Guard.bundle guard-restored`. It contains tracked branch history only. Preserve the original workspace for ignored models, SDK configuration, signing material, build artifacts and the separate nested checkout. Keep the bundle private. No push or PR.

The following ledger covers all commits through the UI kit. The next commit adds this handoff. Run `git log -1 --oneline -- docs/ACCOUNT_HANDOFF.md` for its ID and `git show --stat <hash>` for each file list.

```text
cd0696a4d970e7a809012ca4d08a7cf6671fc05c 2026-12-25 Phase 0: record Android build constraints, Stitch inventory and reference gaps
f5ad5ae100b001699fc459bd6f6e4c15257a283d 2026-12-25 Phase 1: build debug-only call and offline speech test kit and correct protection scope
12e5f1938e8e5238e6a0c7290f8bed2d14a7e8ce 2026-12-25 Phase 2: build debug-only Compose phone demo with 32 Stitch screens
657bfade7ed6d21df7b20164a1e5cca0d57843d3 2026-12-25 Polish Phase 2 call states, settings, and setup with visual walkthrough coverage
ba74782529ece1f7b2c64facdf4ba42217be3f72 2026-12-25 Implement Phase 3 Telecom dialer, Lite screening and real phone UI with eligibility-only status
e05bf1b5939d44dcc75c466abeb111abaa1cb4b6 2026-12-25 Implement Phase 4 opt-in call capture, shared local pairing helper, signal tests and fallback
13cb37c1f2e871bf517241d026a8e81367f2a15f 2026-12-25 Add design screens, Phase 4 results HTML, and reference ML pipeline
ac31d53105eda55f09df6c647074e748d3c9de59 2026-12-26 Record OnePlus Phase 4 trial and preserve tested call banner and lower keypad
5eda12ffad39ea2c758dba5d6821c75442c246b8 2026-12-26 Recover from screen-off mic interruptions, boost quiet PCM on request and gate fallback on listening confirmation
d47f16f580dbd25a754864b7a4f9825e72502a79 2026-12-26 Add Phase 4 manual mixed call trial and optional dim speaker window after OnePlus screen-off loss
0870b14254e4db80008702e1dd9db417951ba284 2026-12-27 Add guarded dim call display, mixed audio leveling and opt-in two-way fallback for Phase 4
b121430c31568afd67140ddbd5d74a50e7000028 2026-12-27 Finalize Phase 4 OnePlus trial results and document remaining recording limits
cbbe634f934245e9c5d2f96c38a3fe8dd8661742 2026-12-27 Gate offline Whisper-Hinglish with Silero VAD and add private MIXED WAV replay and noise checks
32615a58b9571800b3c97100eb40ac374290058b 2026-12-27 Add opt-in on-device speech, debug transcript and segment delays with lock and audio loss handling
cecc491e473f2ac342f7d1b6562f82ef8efc0b0b 2026-12-27 Verify original constant-input regression and document OnePlus replay accuracy and live scoring protocol
bcc53c986f80a7df52678ac203deba73e3436e65 2026-12-27 Preserve speech boundaries and preload offline decoding for quiet MIXED audio
d8a6703f706840daf7098c858e99dad0fe90abf7 2026-12-27 Keep call controls visible and finish queued speech for opt-in debug review
ba0dadb312f57be44928bf6f8107146ed4c8ee28 2026-12-27 Document project history and Phase 5 OnePlus retest handoff
7b878b33f32761a19725179af5097f59ccbc71c3 2026-12-27 Record Phase 5 OnePlus live retest delays and review count discrepancy
834465a8a2b1e41f594eb7c8fc60a36cce5ef1ab 2026-12-27 Confirm all six OnePlus review entries and identify extra speech
67bd276a8ab4cfdddec570a8646c6c126fc21dd0 2026-12-27 Port six caller safety rules with 63 Python reference comparisons
0f45557ff6d81b4943ea7ac5fd19bec54727998c 2026-12-27 Implement call policy, track-aware DigitGuard and optional provider interfaces with replay checks
52b1b4f596a3476ee8a0b1bd0d3778555bfa5be7 2026-12-27 Connect local rules to eligible speech, handle split-track ordering and document the 0.6 phone trial
fcd89f7fd4e42ac51782a6462a9f2762736b6f40 2026-12-27 Record OnePlus 0.6 benign mixed-speech trial and update handoff
27a22f819dfeccd18b976e7a76e701cc2759f1b1 2026-12-27 Record safety advice trial and flag uncertain Hindi OTP recognition
1ae03c70f34658bcd5f3d2c11eb610f4b0963951 2026-12-27 Confirm OTP substitution in final review and document R1 verb mismatch
39a84eb286114941cf110bb6d152aa566fcfb5df 2026-12-27 Record Hindi negation retest and unresolved PIN recognition
413ac1fb7c5b1fce184d615eb20192915ba58881 2026-12-27 Clarify that the OnePlus owner spoke all seven Hindi retest lines
93d2925b93a1e490948c47ba06731406c6aa2b43 2026-12-27 Record caller-only Hindi trial and isolate the negation control
8fe75e793e000428073fe5f81ee1e9c91c168d03 2026-12-27 Compare selective offline Whisper retries with original speech and test keyword retention
711bb36ff4cec9a14c4ca14af1e5c1e522ed4f7a 2026-12-27 Add opt-in debug keyword comparison and document OnePlus retest for 0.6.1
6e34ecdb924b1a587442ade47079941591f3ea75 2026-12-27 Document 32 UI destinations with light and dark references and a portable redesign kit
```
