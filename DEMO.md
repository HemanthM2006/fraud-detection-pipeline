# Scam Call Guard · Three-minute faculty demo

**OnePlus 6T · 0.6.3 Fast · 28 December, 11 AM IST**
Use this guide for the live prototype. The Phase 2 guide in docs describes simulations.

## Set up before the audience arrives

1. Use the installed, verified 0.6.3 debug build. Do not reinstall, clear storage or change models. Charge the phone. Keep this guide and the prerecorded results below open on the laptop.
2. Agree on the two lines below with a consenting friend in another room. Use a regular unsaved, untrusted number. Keep phone numbers and unrelated notifications out of view. Never dial an emergency or financial service, provide a secret or make a transaction.
3. Confirm default dialer, contacts, microphone, notifications and accessibility. In Settings → Speech engine select Offline model. Confirm After-call review · Debug and Fast offline trial · Debug are on. Recheck after process restart. Financial retries should be off. Keep Save debug WAV files off.
4. Disconnect USB, disable debugging, turn off Wi-Fi and mobile data, and leave cellular voice available. Keep the screen awake. Use [the rehearsal checklist](PHONE_CHECKS.md). If a permission, audio path or model fails, show the failure and switch to the results card. No second held-out replay.

## Run of show

**0:00–0:25 · Introduce the question**
“Can a phone flag a request for a secret while a call is still in progress? This research prototype turns speech into text on the phone. Six local rules look for risky wording. The app can miss words and cannot decide whether a person is a scammer.”

**0:25–0:50 · Establish the setup**
Show the offline setting and data switches without exposing private information. “I’m using a OnePlus 6T and an ordinary phone call. My friend needs no app. We agreed to a scripted demonstration. The speakerphone mixes both voices, so the display says ‘Speaker unknown.’”

**0:50–1:35 · Take the call**
Answer the friend’s call. Choose **Test audio → Use speaker for this call**. Wait for a live state. Each person says one line. Pause for a complete result after each.

| Speaker | Exact line | What to point out |
|---|---|---|
| Friend, remote | “Please share your OTP.” | Read the actual text. If matched, point to “Possible secret request.” No code is given. |
| Presenter, local | “The blue umbrella is by the door.” | Look for a fresh line without a match. A missing line cannot count as a correct result. |

End the call. If a result is wrong, say exactly which word or match was wrong. If audio or transcription fails, end the call and use the card below.

**1:35–2:05 · Explain what appeared**
“The number beside MIXED is the app’s delay from the detected segment end to preparing the live result. A miss at the speech stage can stop a rule from firing. A lost ‘never’ or ‘mat’ can also turn advice into what sounds like a request.” Quote a delay only if actually visible. The after-call review has separate timing.

**2:05–2:40 · Show the prerecorded results card**
“We held back two calls from the same two people and ran each through the final Fast setting once. Nine of twenty credential terms were recovered exactly. The remote reading was harder in this pair. Voice and channel changed together, so we cannot separate their effects.”

**2:40–3:00 · Close**
“Our next test needs more speakers, ordinary conversations and independent timing labels. The practical lesson is to check the wording yourself. A warning is a reason to pause, and silence is no guarantee of safety.”

---

## PRERECORDED RESULT · Offline replay on the OnePlus 6T

**Fallback if the call fails** — “The live check did not complete. These are saved measurements from two earlier consented recordings.” Show this table. Do not play private audio, reopen the recordings or substitute a simulation.

| Held-out take | Exact credential terms | All targets | Negations retained | False matches on advice |
|---|---:|---:|---:|---:|
| AB3 · Friend | 2/10 | 4/16 | 4/4 | 0/4 |
| AB4 · Presenter | 7/10 | 11/16 | 3/4 | 0/4 |
| **Two calls · 24 prompts** | **9/20** | **15/32** | **7/8** | **0/8** |

Every reference window overlapped output. Eight additional segments fell outside the approximate timing windows. One of those produced a rule match whose correctness is unknown. There were no labelled ordinary-speech or noise controls in these two calls. Live delay cannot be inferred from replay time.

## Likely faculty questions

**Does it identify who asked?** No. Reader roles came from the test plan. Mixed speech provides no caller verdict.

**What runs live?** Offline Whisper-Hinglish transcription followed by six rules. The archived 99.07% classifier result is separate and is not this app’s accuracy. The classifiers do not run on live speech.

**Is 45% the fraud detection accuracy?** No. It is exact credential recall on 20 scripted opportunities. The earlier tuning calls gave 12/19 on provisional alignment. We keep those separate. Neither set estimates fraud accuracy.

**Why keep Fast?** Added audio context recovered some words but lost other request matches. None of five changes clearly improved the tuning results without a trade-off.

**Does it store audio?** Debug recording was explicitly enabled for the consented study. It stays off for the demonstration. After-call review holds text in memory until cleared, a new call or process exit. The offline path uploads no speech.

**Is it ready for public use?** No. The two speakers are familiar, substitutions such as PIN becoming PEN remain possible, and live phone behavior needs human verification.
