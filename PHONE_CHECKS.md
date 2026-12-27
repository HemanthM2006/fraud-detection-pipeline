# Phone rehearsal · 0.6.3 Fast

Open one check at a time. Report only the check number, pass or fail, and the displayed delay if available. No screenshots, numbers or transcripts needed. Leave a check untested if the setup is unavailable.

Use consenting adults in private, an ordinary unsaved, untrusted caller, no real financial details and no emergency calls. Disconnect USB, disable debugging and WAV saving. Confirm default dialer, accessibility, microphone, contacts, notifications, Offline model, After-call review and Fast offline trial. Keep the display awake.

<details>
<summary>1 · Live delay · PASS on retry, 763 ms mean</summary>

27 Dec 19:16 IST — Two accessibility warnings and no final MIXED timings. Android listed the service as enabled but crashed. Service restored. At 19:33 IST the three live MIXED results measured 857, 757 and 674 ms in the logs and on screen.

Have your friend call. Answer and choose **Test audio → Use speaker for this call**. Ask them to say “Can you hear me clearly?” Read the milliseconds beside the live MIXED line. Record the number, even if slow. Use 1,500 ms as the rehearsal target for this sample. A missing line is a failure. Keep the call open.
</details>

<details>
<summary>2 · Request · FAIL for consistency, 2 of 3 detected</summary>

The screenshots showed the warning on attempts 1 and 3. Attempt 2 missed OTP. Ask your friend to say “Please share your OTP.” Pause. Pass if the line appears and the app shows a possible secret request. Never provide a code.
</details>

<details>
<summary>3 · Harmless speech · PASS, 3/3</summary>

27 Dec · User observations

| Line | Fresh transcript | Warning |
|---|---|---|
| 1 | Yes | No |
| 2 | Yes | No |
| 3 | Yes | No |

Ask your friend to say each line once, five seconds apart. Record a pass only for a fresh transcript without a warning. Missing output is a failure. Report the three outcomes without sharing the caller number.

1. The blue umbrella is by the door.
2. I will meet you tomorrow morning.
3. Kal shaam ko chai pe milte hain.
</details>

<details>
<summary>4 · Hang-up · PASS</summary>

27 Dec · User confirmed the live indicator stopped and no new transcript lines appeared after hang-up.

End the call. Pass if the live indicator stops and no more live lines appear. The optional after-call review may remain in memory.
</details>

<details>
<summary>5 · Next-call reset · PASS</summary>

27 Dec · User confirmed the previous transcripts, warnings and after-call review cleared on the next call with Wi-Fi and mobile data off.

Before the next call, turn off Wi-Fi and mobile data. Leave cellular voice on. Have the same friend call again. Pass if there is no old transcript or warning and the previous review clears.
</details>

<details>
<summary>6 · Offline operation · PASS, 693 ms</summary>

27 Dec · User confirmed a fresh live transcript with Wi-Fi and mobile data off. No warnings or errors. Displayed MIXED delay was 693 ms. Call ended and connectivity restored.

With both data connections still off, start speaker capture again. Say “We can meet after lunch.” Pass if a new live transcript appears. End the call. Restore your usual connectivity. If carrier voice is unavailable with data off, leave untested.
</details>
