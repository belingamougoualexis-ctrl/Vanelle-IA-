# Vanilla AI — Android Smart Glasses Assistant

Fresh native Android Kotlin + Jetpack Compose project for a phone-first AI assistant designed for Bluetooth audio glasses and camera/microphone peripherals. The legacy PhoneGap Node package is replaced in this branch's current tree; its commits remain in Git history.

## Status
Foundation scaffold only: app shell, permissions, architecture notes and CI workflow. AI model, camera, speech, translation and glasses adapters are not yet connected.

## Build
Android Studio, JDK 17+, Android SDK 36, Gradle 9.3.1. Open in Android Studio and sync. Commands: `gradle :app:assembleDebug` and `gradle :app:testDebugUnitTest`. Gradle wrapper JAR is not included yet.

## Principles
Local-first where practical, cloud optional, no secrets in source, uncertainty and sources surfaced, privacy-first, hardware adapters, upstream licenses respected.

References: [Horizon AI Glasses](https://github.com/Lewis-L-C/Horizon-AI-Glasses), [AugmentOS](https://github.com/PyThaGoAI/AugmentOS) (MIT), [OpenGlass](https://github.com/BasedHardware/OpenGlass). No upstream source code is claimed to be merged in this scaffold.