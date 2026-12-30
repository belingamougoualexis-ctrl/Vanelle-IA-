# Vanilla AI — Repository Audit & Integration Decision

Date: 2026-12-30
Target: `belingamougoualexis-ctrl/Vanelle-IA-`
Working branch: `Vanilla-AI`

## Important finding

The current repository is **not an Android smart-glasses application**. Its root README and package manifest identify it as the legacy Node.js package `phonegap-build`, a client for Adobe PhoneGap Build. It has a Node module entry point (`lib/main.js`), Jasmine tests, and dependencies such as `phonegap-build-api`, `shelljs`, and `optimist`.

Therefore, directly copying Horizon AI Glasses' Android Kotlin app into the root would mix two unrelated build systems and likely break the existing project. No upstream app has been merged in this commit.

## Best Android foundation to port

[Horizon AI Glasses](https://github.com/Lewis-L-C/Horizon-AI-Glasses) is the closest reviewed Android/Kotlin starting point for the phone-first smart-glasses direction. It describes offline Vosk speech recognition, on-device TFLite/ML Kit vision, cloud LLM integrations, translation and voice actions. Its source is MIT-licensed, but several external SDKs/models have separate licenses and are not bundled. The project currently requires JDK 17+, Android Studio/Gradle, compileSdk 36, minSdk 28, and arm64 device testing; Rokid and AMap SDK files/license assets must be restored for full builds.

[OpenGlass (BasedHardware)](https://github.com/BasedHardware/openglass) is MIT but its original repository is marked unsupported/moved to Omi and its documented stack is ESP32-S3 Sense + Expo/TypeScript with API/Ollama configuration. It is not a drop-in Kotlin Android module.

[AugmentOS](https://github.com/kvanlier/AugmentOS) is MIT and offers smart-glasses apps/SDK patterns for assistant, translation, captions and notifications, but it is a broader glasses ecosystem—not a direct Android library for Vanilla AI.

## Safe implementation path

1. Decide whether `Vanelle-IA-` should remain the PhoneGap Node package or become the Android app repository.
2. If preserving it, place the Android application in a separate `android/` directory or a dedicated repository, without replacing the Node package.
3. Port Kotlin capability modules selectively: voice/ASR, camera & image pipeline, vision/OCR, translation, LLM provider interface, and speech output.
4. Remove or abstract Rokid-only SDK dependencies for compatibility with ordinary Android phones and Bluetooth audio glasses; camera hardware integration must be validated against the actual camera.
5. Add license notices, keep API keys out of Git, then build and test on a real arm64 Android device.

## Status

- `Vanilla-AI` branch exists.
- Repository type and upstream compatibility have been audited.
- No upstream source code has been merged yet.
- No APK build or device test has been run.
