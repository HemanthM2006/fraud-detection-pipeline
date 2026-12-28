![Scam Call Guard · Android 0.6.3 Fast · Animated speech waveform](docs/readme/header.gif)

<p align="center">
  <a href="docs/TEAM_GUIDE.pdf"><strong>Illustrated setup guide</strong></a> &nbsp; · &nbsp;
  <a href="DEMO.md">Three-minute demo</a> &nbsp; · &nbsp;
  <a href="PHONE_CHECKS.md">Phone checks</a> &nbsp; · &nbsp;
  <a href="SUMMARY.md">Research results</a>
</p>

**Scam Call Guard** is an Android 11+ research prototype built with Kotlin and Jetpack Compose. During a speakerphone call, it can flag requests for secrets such as an OTP while the conversation is still happening. Speech processing runs on the phone, even with Wi-Fi and mobile data off.

## Inside the demo

| Recents | Active call | Warning | Call summary |
|:---:|:---:|:---:|:---:|
| ![Sample calls and filters](docs/readme/09-Recents.png) | ![Simulated call controls](docs/readme/14-Live.png) | ![Red full-screen warning](docs/readme/17-Alert.png) | ![Sample warning timeline](docs/readme/11-Summary.png) |

These **simulated screens** use sample data. The live build shows an inline warning. The full-screen alert and detailed verdict above are gallery previews.

## Try it

1. **Install** the [0.6.3 debug APK](https://github.com/HemanthM2006/fraud-detection-pipeline/releases/download/v0.6.3-demo/guard-063-rollback.apk) on a spare phone. The [setup guide](docs/TEAM_GUIDE.md) covers permissions, model import and troubleshooting. Only the optional live test needs the private speech files.
2. **Explore without calling.** Tap **Demo** on the phone screen, then **Demo** again on Welcome. Search **17** for the alert and tap **End call** to see the summary. The [illustrated guide](docs/TEAM_GUIDE.pdf) shows installation and the demo on pages 1–2.
3. **Run a consented phone test.** Complete the offline setup first. Keep WAV saving off. Answer an ordinary call from an unsaved, untrusted number and choose **Test audio → Use speaker for this call**. Follow the [script](DEMO.md) without sharing real credentials.

## How live warnings work

Silero detects speech segments. Whisper-Hinglish transcribes them offline. Six local rules check the wording for requests involving secrets, remote access, gift cards or crypto, account details, payments and threats. Both voices share one audio stream, so the app cannot identify who spoke.

## What we measured

| OnePlus 6T live checks | Observed result |
|---|---|
| Request warnings | 2 of 3 attempts detected |
| Harmless speech | 3 of 3 fresh transcripts without warnings |
| Live result delay | 763 ms mean over three samples after accessibility recovery |
| Offline operation | Fresh transcript at 693 ms with both data connections off |

In a separate [held-out evaluation](SUMMARY.md), the app recovered **9 of 20 credential terms** exactly across two scripted calls. This measures word recognition. A missed word can suppress a warning, and a warning alone cannot establish fraud.
