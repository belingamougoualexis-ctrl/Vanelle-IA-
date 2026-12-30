# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 9+ (API 28), phone-side assistant for smart glasses.

## Implemented in 0.2.0
- Compose UI with Android speech recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic.
- Multilingual on-device ML Kit translation: source language auto-detected, user selects target from ML Kit's supported language list, translation model downloads once and runs locally; first model download requires internet. This is broad multilingual coverage, not literally every language on Earth.
- Small deterministic offline responder that explicitly declines unknown questions rather than inventing answers.
- Unit tests for basic responder safety.
- No paid API key or hosted AI backend required for these implemented functions.

## Open-source local conversational AI integration
- Added the MIT-licensed `dev.ffmpegkit-maintained:llama-android:0.1.1` Android runtime (llama.cpp) and `LocalLlmEngine.kt` for real generative text chat with GGUF model files, fully on-device and without a paid API or hosted inference.
- Model weights are not included in the app; user must choose/download a GGUF model (typically around 0.4–3 GB for compact models). The engine currently reloads model for each request to simplify native memory management; this is a first integration layer and the Compose chat now exposes a GGUF model import button and a dedicated local-LLM ask button; build and device testing are still pending.
- The library targets ARM64 only; compatible device/build validation is required.

## Current limitations
Not yet a full generative JARVIS. A local LLM needs a model file, inference runtime (e.g. llama.cpp JNI), phone memory/latency/thermal testing, and model license verification. No LLM weights are included. Image labeling is not advanced reasoning/OCR; speech recognition may use Android services. Translation covers the language pairs provided by ML Kit; very low-resource languages and some regional variants may be unavailable. Model packs are downloaded per pair. Bluetooth audio uses Android system routing; no glasses control protocol yet.

## Build
Open in Android Studio, install Android SDK 36 and JDK 17+. Sync Gradle, run unit tests and assembleDebug from Android Studio. CI workflow is configured on pushes and pull requests.

## Open-source integration
AugmentOS / OpenSourceSmartGlasses and OpenGlass, VisionClaw, Smart-AI-Glasses-Assistant, Horizon AI Glasses, VisionQwen, GlassKit are reference projects, not drop-in Android modules. Each needs source/license/dependency review before porting. ML Kit Translation and Image Labeling are wired as Android dependencies. Offline Translator (DavidVentura/offline-translator) was evaluated as an open-source 62-language Android reference; its GPL-3.0-or-later license and large model/runtime footprint mean we have not imported its source wholesale. Instead, Vanilla now uses ML Kit's language detection and dynamically selectable target language. RTranslator (niedev/RTranslator) is another reference for offline speech translation, with its own model and dependency integration work. No upstream repository was blindly copied.

## Anti-hallucination
Do not claim image labels are certain. Do not fabricate answers for unknown prompts. Do not store secrets or tokens in source.
