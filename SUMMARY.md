# Scam Call Guard · Faculty brief
**OnePlus 6T · Android 11 · Version 0.6.3 Fast · 28 December 2026**

## What the prototype does
The phone transcribes mixed speakerphone audio offline. **Live speech uses rules only** after transcription. Six local rules check for secret requests, remote access, gift cards or crypto, account details, payment demands and threats. A match flags wording for review. Both voices share one stream, so the display says “Speaker unknown.”

## What we measured
Two people each read the same 12 English and Hinglish prompts on a new call. Each held-out recording was replayed once on the verified phone build. The speakers also appeared in tuning.

| Held-out recording | Credential terms | All targets | Negations | False matches on advice |
|---|---:|---:|---:|---:|
| Friend · remote | 2/10 | 4/16 | 4/4 | 0/4 |
| Owner · local | 7/10 | 11/16 | 3/4 | 0/4 |
| **Total** | **9/20** | **15/32** | **7/8** | **0/8** |

**45% exact credential recall** means nine of twenty expected occurrences of OTP, UPI PIN, password, CVV or card number were recovered. The archived 99.07% classifier result is not the app’s accuracy. That classifier is absent from the live pipeline.

The separate tuning baseline recovered 12/19 credentials on 23 provisionally aligned prompts. One uncertain prompt was excluded. Five changes showed trade-offs, so the team retained the original Fast build.

## Where it fails
All 24 held-out windows overlapped output, yet key terms were missed. Eight additional segments fell outside the estimated windows. One triggered a rule of unknown correctness. The remote reading scored lower, but the speaker and channel changed together. Tuning examples included PIN becoming PEN. A lost negation can reverse meaning.

## Live rehearsal and next checks
After an accessibility service failure and restart, three live OTP requests averaged 763 ms of displayed delay. Two triggered a warning. Harmless speech, hang-up, next-call reset and offline operation still need phone checks. Recruit unfamiliar speakers, independently label timing, and add ordinary conversations and noise before estimating false alarms. Treat alerts as prompts to verify and missed alerts as inconclusive.
