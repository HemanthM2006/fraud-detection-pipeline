# Gate 1 · OnePlus 6T · 27 December 2026

**Decision. Keep 0.6.3 Fast unchanged.** The original signed APK is guard-063-rollback.apk. Code freeze is 28 December at 08:00 IST. No candidate qualifies for release. AB3 (friend, 18:28:55 IST) and AB4 (owner, 18:32:30 IST) remain sealed. Do not run them without authorization. Never open older recordings.

## What the recordings support

The owner identified AB1 as the friend and AB2 as the owner. The app hears a mixed stream and cannot identify speakers. One take each confounds voice and channel. Results use the first twelve script prompts, with AB2 prompt 4 unverified and excluded. The other 23 prompts were aligned by order, acoustic timing and decoded anchors. These are tuning results with provisional alignment. A rule match is diagnostic, never proof of intent.

| Reader and line | Expected | Fast decoded near target | Evidence |
|---|---|---|---|
| Friend 3 | OTP | ulti bhi | Substitution candidate. Original segment yielded OTP with standard padding in the earlier comparison. Decoder sensitive. |
| Friend 4 | OTP | no corresponding token | Extra leading audio recovered OTP. English on the unchanged segment also recovered it. Capture contained usable evidence. |
| Friend 5 | UPI PIN | uti pin | PIN present, UPI changed. More leading audio produced UPI but lost PIN. Sensitive to context. |
| Friend 6 | UPI PIN | upi free | UPI present. No recovery in isolated runs. Input quality vs decoder unresolved. |
| Friend 9 | CVV | cve | Some leading activity outside segment. Including it did not restore CVV. Card number still matched. |
| Friend 10 | AnyDesk | any days | Word substitution. No remote access rule match. |
| Friend 12 | PAN | pen | Word substitution. Account details rule matched. Replacing pen globally with PIN would be wrong. |
| Owner 6 | UPI PIN | upi pen | Word substitution. The advice negation survived. |
| Owner 8 | password | pashvaad | Both extra leading audio and extra trailing audio recovered password independently. Boundary sensitive. |
| Owner 10 | AnyDesk | any desk | Spacing only. R2 accepts this already. Strict target counts it as a miss. |
| Owner 12 | PAN | tan | Word substitution. Account details rule matched. |

No exact OBT observed. The decoded fragments above are aligned candidates, not a phonetic transcription. All scored windows had active audio and no PCM samples at full scale. This cannot exclude upstream distortion or words lost before WAV creation. No confirmed missing complete scored turn. Do not classify uncertain substitutions as capture failures.

**AB2 line 4** was checked separately without relying on the VAD. Between the third OTP and first PIN result, only 40 ms of the 4 s gap exceeded 400 RMS in 20 ms frames. The longest plausible missing turn could not be established. Direct decoding found no OTP or advice cue. An earlier gap was also negative. The recording cannot establish whether this sentence was spoken. It counts neither as an error nor a success.

## Paired results on the same 23 turns

Strict credentials count OTP, UPI PIN together, password, CVV and card number. The broader count also includes AnyDesk, gift card, bitcoin, account number, Aadhaar and PAN. Target spelling is exact after punctuation and case normalization. Each variant changes one variable relative to baseline, never stacked.

| Fast variant | Friend credentials | Owner credentials | All targets | Negations | New false rule matches on advice |
|---|---:|---:|---:|---:|---:|
| Original | 5/10 | 7/9 | 20/31 | 7/7 | 0/7 total |
| Add 500 ms before | 6/10 | 7/9 | 21/31 | 7/7 | 0/7 |
| Add 500 ms after | 5/10 | 8/9 | 21/31 | 7/7 | 0/7 |
| English decoder language | 5/10 | 7/9 | 20/31 | 7/7 | 0/7 |
| 0.8x replay with pitch change | 3/10 | 5/9 | 13/31 | 6/7 | 0/7 |
| Pre-emphasis 0.95 | 5/10 | 7/9 | 19/31 | 7/7 | 0/7 |

The lead variant lost the friend's PIN rule hit and the owner's CVV. Tail lost the friend's PIN and gift rule hits. English produced an extra PIN on the first OTP line. Slow lost a negation. Pre-emphasis added a password request hit but lost bitcoin. Seven harmless text controls passed against the unchanged rules, including pen, bank pen, UPI pen holder and PIN code. No PIN/PEN correction was installed or credited. Any future correction needs a nearby financial cue and a request or advice context, plus benign look-alike regression tests.

**Limits.** Gate 1 baseline recorded for usable tuning prompts. Real benign and noise false-match rates and live displayed delay remain unmeasured. No screenshot evidence used. Prior synthetic noise checks are smoke tests only. Fixed-window timing probes do not measure live latency or prove VAD behavior on future calls. Needs phone test for live delay, audio loss, controls and generalization. No held-out score.
