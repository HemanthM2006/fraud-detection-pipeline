# Account handoff · Scam Call Guard
**27 December 2026, 19:56 IST · Final rehearsal**

Open C:\WorkSpace\scam-call-guard-android on the same PC. Local branch sprint/measurement. User finalized 0.6.3 Fast. No production code, rule, model or default changes. On December 28 at 08:00 IST stop all work except rehearsal. Presentation 11:00 IST. Check the local clock first.

## Immediate next action

All six checks complete. Five passed, including check 1 on retry. Check 2 failed for consistency. Rehearse the three-minute script in root DEMO.md and use its results card if the call fails. Never read or rerun WAVs. No phone numbers, private screenshots or transcripts in reports.

| Live check | Result |
|---|---|
| 1. Delay | PASS on retry. Fast, 857 / 757 / 674 ms, mean 763 ms on three OTP requests, below 1,500 ms. Initial 19:16 attempt failed due to accessibility. |
| 2. Request | FAIL for consistency. Possible secret request displayed on attempts 1 and 3. OTP misrecognized on 2. Two of three warnings, only one exact full sentence. |
| 3. Harmless speech | PASS. User confirmed fresh transcripts for 3/3 lines and warnings for 0/3. |
| 4. Hang-up | PASS. User saw the live indicator stop and no new transcript lines after hang-up. |
| 5. Next-call reset | PASS. User confirmed the previous transcripts, warnings and after-call review cleared. |
| 6. Offline operation | PASS. User confirmed fresh text with Wi-Fi and mobile data off, no warnings or errors. Live MIXED delay 693 ms. |

If Android reports “Enable accessibility” despite the toggle being on, check bound and crashed services. At 19:16 the service had crashed. User switched accessibility off and on while idle and kit.VoiceService was confirmed bound at 19:21. Recheck Fast after process restart. Keep WAV saving off. Never uninstall, clear app data or replace the installed APK. No new install needed.

## Final evidence

Verified signed debug package com.scamcallguard.demo, version 0.6.3 code 9. guard-063-rollback.apk is byte-identical to the OnePlus 6T installed APK. SHA-256 0CD942A437B83BC41F41F547B5FB6DE58AB939FB509C19338D5553279129CC13. Last code validation passed debug, release and test builds, 135 unit tests and 12 targeted tuning probe runs. All five alternatives rejected.

| Dataset | Credentials | All targets | Negations | False matches on advice |
|---|---:|---:|---:|---:|
| Tuning AB1 + AB2 | 12/19 | 20/31 | 7/7 | 0/7 |
| Held-out AB3 friend | 2/10 | 4/16 | 4/4 | 0/4 |
| Held-out AB4 owner | 7/10 | 11/16 | 3/4 | 0/4 |
| Held-out combined | 9/20 | 15/32 | 7/8 | 0/8 |

AB3 and AB4 already used their one authorized replay each. No further replay, tuning or older WAV access. The same speakers read new takes. Eight held-out segments outside approximate timing windows included one unclassified rule match. No general false-positive rate. One AB2 prompt was uncertain and excluded. The live 2/3 result is separate. Mixed voices, speaker unknown, six local rules only. The archived 99.07% classifier figure is not app accuracy.

## Local material

Use root DEMO.md for the three-minute script and labelled prerecorded fallback, not docs/DEMO.md (old simulations). SUMMARY.pdf is the one-page faculty brief. SPRINT.md contains the running record, GATE1.md the earlier diagnostic report. Historical instructions about sealed AB3/AB4 predate the completed single pass. Preserve the untracked fraud-detection-pipeline/ folder. Follow AGENTS.md and the build guide. No further development requested.
