# Scam Call Guard security policy

## Report a vulnerability privately

**Keep technical details out of public issues, pull requests, discussions and the wiki.** Do not upload call audio, transcripts, phone numbers, contact lists, real verification codes, credentials or unredacted logs.

1. Check [Security advisories](https://github.com/HemanthM2006/fraud-detection-pipeline/security/advisories). If **Report a vulnerability** is available, use it to send a private report.
2. If that button is missing, [open a blank issue](https://github.com/HemanthM2006/fraud-detection-pipeline/issues/new) titled **Private security contact requested**. Include only “Please provide a private reporting channel for Scam Call Guard.” Do not identify the affected component or attach files.
3. Wait for a repository maintainer to confirm a private channel before sharing details. If a credential was exposed, revoke or rotate it at the provider immediately. Never paste it into a report.

## What to include in private

- Affected branch, commit or build, plus the Android version and device model or the Python and browser versions, as applicable.
- Required permissions, phone role and optional features enabled. Omit account and device identifiers.
- Minimal reproduction steps using invented inputs, expected behavior, observed behavior and potential impact.
- A suggested fix or regression test, if available.

## Scope

| Component | Examples of security concerns |
| --- | --- |
| Python pipeline and web demo on `main` | Unintended access to session data, unsafe model loading, exposed judge credentials or unexpected data sent to an external service |
| Android prototype on `android-app` | Capture without consent, failure to stop capture, emergency-call handling, unauthorized access to summaries or sensitive data in logs, backups or network traffic |
| Shared build and release process | Tampered dependencies, exposed signing material or unauthorized changes to build artifacts |

These branches are research targets. There is no guaranteed support window for older builds or response deadline. Include the exact revision even if the issue affects an archived demo.

## Test without putting callers at risk

Use an isolated environment, synthetic fixtures and devices you control. Never place emergency calls, involve unsuspecting callers, use real payment credentials or send call content to a remote judge. Stop if you encounter someone else’s data. Report the type of exposure without copying the data.

Ordinary false alarms and missed detections can go in [Issues](https://github.com/HemanthM2006/fraud-detection-pipeline/issues) with invented examples. If the behavior could expose data, bypass permissions or affect call safety, use the private process above. Please coordinate disclosure with maintainers before publishing technical details.
