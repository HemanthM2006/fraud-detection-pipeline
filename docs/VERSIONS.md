# Versions

Version 0.6.1 (7) adds a debug-only financial vocabulary comparison. It reuses the Phase 5 models and sherpa-onnx 2.0.4 without new permissions or dependencies. See [speech trials](SPEECH.md).

Phase 1 builds only :testkit (debug). Package com.scamcallguard.testkit, version 0.1 (1).

| Component | Version used |
| --- | --- |
| Android SDK | min 30, compile and target 37, installed 37.0 revision 2, build tools 36.0.0 |
| JDK | Eclipse Adoptium 17.0.16 |
| Gradle / Android Gradle plugin | 9.8.2 / 9.5.3 |
| Kotlin / Compose compiler plugin | 2.4.20 |
| Compose BOM / Material 3 | 2026.02.01 / 1.4.0 |
| Activity Compose | 1.13.0 |
| Coroutines Android | 1.11.0 |
| Kadb | 2.1.5 (its transitive spake2-java 1.1.1 is resolved via module-restricted JitPack) |
| sherpa-onnx | [Official Android AAR 2.0.4](https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.4), SHA-256 pinned in testkit/build.gradle.kts. No speech weights bundled. |
| JUnit Jupiter / Platform launcher | 5.14.4 / 1.14.4 |

Use guide §5 plus navigation-compose. Obtain approval before introducing other libraries.
Run .\gradlew.bat :testkit:dependencies for transitive dependency versions.

The offline Test D model is the [third-party sherpa-onnx conversion of Oriserve Whisper-Hindi2Hinglish-Swift](https://huggingface.co/parismitaglobalsolutions/indicconformer-sherpa-onnx/tree/9721eb71eea141fae0982cfcdb9dd2e3d4953c4a/hi-hinglish-swift). Prepare-Whisper.ps1 pins the revision and SHA-256 hashes for its INT8 encoder, decoder and tokens (160,719,803 bytes). Model files stay outside Git and the APK.

## Phase 2 · Compose demo

Only debug builds of the app are enabled. Package com.scamcallguard.demo version 0.2 (2). API 30–37, AGP 9.5.3, Gradle 9.8.2 and Kotlin 2.4.20 as above. The app uses the same Compose BOM 2026.02.01, Material 3 1.4.0, Activity Compose 1.13.0, coroutines 1.11.0 and JUnit 5.14.4 as the kit. The Compose UI test dependency uses that BOM and constrains its existing transitive Espresso core to 3.7.0 for Android 17. Navigation is a temporary screen stack with Compose AnimatedContent and Android back handling.

Bundled assets from [Plus Jakarta Sans](https://github.com/google/fonts/tree/main/ofl/plusjakartasans), [Spline Sans Mono](https://github.com/google/fonts/tree/main/ofl/splinesansmono) and [Material Icons](https://github.com/google/material-design-icons/tree/master/font) are stored under app/src/debug/res/font. License texts are under app/src/debug/assets/licenses. No runtime font downloads.

## Phase 3 · Phone core

Version 0.3 (3). The debug APK updates com.scamcallguard.demo and opens the real phone UI. Only the debug source set has the simulated activity. The unsigned release APK uses com.scamcallguard. AndroidX DataStore Preferences 1.3.0 persists local phone settings. Other versions remain as in Phase 2. See [the phone trial guide](PHONE.md).

## Phase 4 · Audio capture

Version 0.4 (4). The app and test kit now use the same capture module, Kadb 2.1.5, coroutines 1.11.0 and Android AudioRecord. The capture module constrains existing transitive AndroidX Core and ProfileInstaller dependencies to 1.18.0 and 1.4.1 for offline builds. No new capture library. See [the audio trial guide](CAPTURE.md).

## Phase 5 · Speech

Version 0.5 (5). The app reuses the test kit's checksum-pinned sherpa-onnx 2.0.4 and Whisper-Hindi2Hinglish-Swift files. The [Silero model](https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx) has SHA-256 9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6. Model preparation runs on the PC. Android imports and verifies local files without network requests. See [speech trials](SPEECH.md).
