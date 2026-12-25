# Phase 0 audit

Git already exists on main. No ZIP was present. The extracted Stitch export contains 30 designs in two themes. Each row names the dark directory under design/. Append _light for its light counterpart. Each directory contains code.html and screen.png.

| Stitch directory | Android destination or state |
| --- | --- |
| 00._splash | Splash |
| 01._welcome_consent | Welcome and consent |
| 02._default_phone_lite_mode | Default phone role and Lite fallback |
| 03._permissions | Permissions |
| 04._battery_autostart_guide | Battery and Autostart help |
| 05._voice_self_test | Voice self-test |
| 06._clean_capture_pairing | Clean capture pairing |
| 07._family_contact | Family contact setup |
| 08._keypad_sim_choice | Dial pad and SIM choice |
| 09._recents | Recents dashboard and status, add greeting |
| 10._contacts | Contacts, reuse list for picker |
| 11._call_detail_summary | Call summary |
| 12._incoming_call_variants | Incoming variants |
| 13._outgoing_call | Outgoing |
| 14._in_call | In-call controls |
| 15._second_incoming_call | Second call |
| 16._in_call_status_variants | Protected, Review, Not protected, Needs Wi-Fi, method switched |
| 17._full_screen_alert | Alert and full-screen takeover |
| 18._payment_app_warning | Payment warning |
| 19._notifications_family_sms | System notification examples and family SMS |
| 20._settings_protection_mode | Settings and protection mode |
| 21._never_protect_allow_list | Trusted numbers |
| 22._audio_method | Audio method |
| 23._upi_safe_mode | UPI-safe and always armed settings |
| 24._speech_engine_hindi_model | Speech engine |
| 25._ai_judge | AI judge |
| 26._family_contact_payment_apps | Family and payment apps |
| 27._data_delete_all | Privacy and delete all data |
| 28._about_research_notice | About and research notice |
| 29._debug_evaluation | Debug and evaluation |

## Design gaps

- Add a standalone contact picker with search, selection and cancel using screen 10. Add a time-based greeting above the status card in 09. Derive an inline Alert from 16 and 17. Split the combined debug and evaluation views as needed. The debug test kit has no mockup.
- Some screens show isolated examples or state selectors. Complete loading, empty, error, permission-denied and success states where relevant, plus large-font reflow and tablet layouts in both themes. Preserve Plus Jakarta Sans styling, indigo surfaces, 48 dp targets, tabular digits, and risk icons with text. The design system references absent components/{button,card,chip,list,modal,typography}.html. Use the screen exports.
- Use Compose motion with system duration scale, 120 ms state changes, 250/180 ms enter/exit, 40 ms row stagger and 2400 ms listening pulse. Never gate startup or calls on splash. Alert is immediate with a single pulse. Remove showcase controls and sample results. Only Phase 2 simulations carry Demo labels.

## Reference audit

The four required ports are present under reference/src/ (scam_rules.py, fraud_detector.py, llm_judge.py) and reference/app/static/app.js. The demo server, HTML, CSS and turn_model.py are present. Preserve R1–R6, caller filtering, safe contexts, negation exceptions, exact reasons and demo copy. CallSession requires independent support for a non-decisive judge alert. A REVIEW keyword alone is insufficient.

Neither reference nor the sibling pipeline provides the section 8 handoff. Missing items and impact follow.

- caller_model.onnx, receiver_model.onnx, corresponding tokenizer and model_config.json. Show rules-only operation with optional model interfaces. No synthetic probabilities. The Python ensemble deployment JSON contains alpha 0.3 and k 1 with ensemble-specific thresholds. These are not calibrated for the phone models.
- normalize.py, shared word and number mappings and normalizer_golden.jsonl (500 pairs). Implement specified ICU steps only until supplied. Exact parity remains open.
- rules_golden.jsonl (1,000 transcripts) and model_golden.jsonl (200 inputs). Start with at least 40 source-derived rule tests. Report missing parity checks separately.
- eval_calls/ (50 held-out calls), demo train/test/cross-domain Parquet inputs and WAV fixtures. The demo server alone cannot supply replays. Use only supplied ICFD scripts for evaluation.
- Phase 0 found no local Silero VAD or sherpa-compatible pack. Phase 1 added checksum-verified local provisioning of Whisper-Hindi2Hinglish-Swift for Test D. Silero remains outstanding for Phase 5.

## Conflicts and decisions

- Owner numbering takes precedence over P0 scaffolding and the guide calling the test kit Phase 0. Defer Gradle to Phase 1 and app modules to Phase 2. The owner permits implementation before phone results. Keep defaults configurable. No default inferred if only one device passes clean capture.
- Owner correction for Phase 1 — removed the all-calls setting from both settings exports. Never implement it. Saved contacts and trusted numbers are never analysed. Skip analysis if eligibility cannot be verified. Emergency calls are excluded. Use a consenting unsaved teammate for capture tests. Never test emergency numbers on a real phone.
- Screen 05's short self-test does not replace 30-second kit recordings or the separate screen-off minute. Screens 22–24 cannot dictate fallback order, speech priority or UPI behaviour. Include own-voice fallback and require explicit speaker choice. Verify re-pairing before offering UPI-safe automation. Lite mode must verify answer state before offering protection.
- Owner correction for Phase 6 — Groq defaults off. Only after clear consent, explicit opt-in and entry of their own API key may users send transcript text to Groq via the judge. Never send audio. This narrow exception supersedes the general transcript ban in AGENTS.md. Phase 1 contains no judge. Use local model provisioning instead of P4c network downloads. Keep debug evaluation exports local and exclude transcript uploads. No release audio persistence.
- Use guide §8 app assets over P5c detect assets. Keep inference in detect. P4b ICU4J and P6a WorkManager need approval before addition. Prefer platform ICU tests and scheduled platform jobs. Follow guide §7 for Room tables.
- Use Android notification surfaces, device capability checks and visible failures. Ignore mock claims of active protection, simulated alerts, sample versions and successful exports.

## Delivery sequence

Each build phase ends with assembleDebug, unit tests, applicable device checks, a scoped commit and a report. Stop for continue. Record failures and verified fixes in ISSUES.md.

1. Debug testkit, Tests A–E, WAV checks, local logs and JSON results. Collect §6 matrix per device.
2. app, telecom, capture, stt, detect, guard and data. Build both themes, components, navigation, all mapped screens and missing states. Exercise Demo flows with Compose tests.
3. Roles, Lite, call controls, second call, SIM, history, contacts and protection decision. Test eligibility and call transitions, then three days of phone use.
4. Reuse capture code, pairing, self-test, watchdog and fallback. Test silence, Wi-Fi loss, reboot and power modes.
5. System and sherpa STT plus Normalizer. Check WAV timing, concurrent sessions and golden parity.
6. Port rules, DigitGuard, policy, model adapters and optional judge. Check latch, replay and probability parity when available.
7. Alerts, vibration, payment watcher, opt-in family SMS, summaries, settings, Room, retention and deletion. Verify one SMS per alerting call.
8. Wire release flows, remove simulations, debug CSV evaluation and §9 tests. Measure 10 scam and 10 normal calls per main phone including three cross-domain scams. Report actual outcomes against §9.
