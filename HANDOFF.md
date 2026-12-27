# Account handoff · Scam Call Guard
**27 December 2026, 19:36 IST · Resume at phone check 3**

Open C:\WorkSpace\scam-call-guard-android on the same PC. Local branch sprint/measurement. User finalized 0.6.3 Fast. No production code, rule, model or default changes. On December 28 at 08:00 IST stop all work except rehearsal. Presentation 11:00 IST. Check the local clock first.

## Immediate next action

The user has received check 3 instructions. No results yet. If they report reconnecting, read only the latest GuardSpeech final MIXED timing entries and compare with their observations. Never read or rerun WAVs. The previous 19:33 OTP call is already scored. Logs provide timing, not the warning text. Ask for the human observation if needed. No phone numbers, private screenshots or transcripts in reports. Guide one check at a time.

| Live check | Result |
|---|---|
| 1. Delay | PASS on retry. Fast, 857 / 757 / 674 ms, mean 763 ms on three OTP requests, below 1,500 ms. Initial 19:16 attempt failed due to accessibility. |
| 2. Request | FAIL for consistency. Possible secret request displayed on attempts 1 and 3. OTP misrecognized on 2. Two of three warnings, only one exact full sentence. |
| 3. Harmless speech | Pending. Three sentences in PHONE_CHECKS.md. Record fresh transcript and warning separately per line. |
| 4. Hang-up | Pending. Live capture and updates must stop. In-memory review can remain. |
| 5. Next-call reset | Pending. Check no old transcript or warning. |
| 6. Offline operation | Pending. Wi-Fi and mobile data off, cellular voice on. Check fresh offline transcript. |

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
