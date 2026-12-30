# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 9+ (API 28), phone-side assistant for smart glasses.

## Implemented in 0.2.0
- Compose UI with Android speech recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic.
- On-device English-to-French translation with ML Kit. Model downloads once, then runs locally; first download needs internet.
- Small deterministic offline responder that explicitly declines unknown questions rather than inventing answers.
- Unit tests for basic responder safety.
- No paid API key or hosted AI backend required for these implemented functions.

## Current limitations
Not yet a full generative JARVIS. A local LLM needs a model file, inference runtime (e.g. llama.cpp JNI), phone memory/latency/thermal testing, and model license verification. No LLM weights are included. Image labeling is not advanced reasoning/OCR; speech recognition may use Android services. Translation currently EN→FR only. Bluetooth audio uses Android system routing; no glasses control protocol yet.

## Build
Open in Android Studio, install Android SDK 36 and JDK 17+. Sync Gradle, run unit tests and assembleDebug from Android Studio. CI workflow is configured on pushes and pull requests.

## Open-source integration
AugmentOS / OpenSourceSmartGlasses and OpenGlass, VisionClaw, Smart-AI-Glasses-Assistant, Horizon AI Glasses, VisionQwen, GlassKit are reference projects, not drop-in Android modules. Each needs source/license/dependency review before porting. ML Kit Translation and Image Labeling are wired as Android dependencies. No upstream repository was blindly copied.

## Anti-hallucination
Do not claim image labels are certain. Do not fabricate answers for unknown prompts. Do not store secrets or tokens in source.
