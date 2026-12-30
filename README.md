# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 9+ (API 28), phone-side assistant for smart glasses.

## Current implementation (0.2.1)
- Compose interface and Vanilla conversation screen.
- Android speech-recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic, not verified facts.
- Multilingual on-device ML Kit translation. Language detection is automatic; the user chooses a target language from the languages supported by ML Kit. Translation model packs download once and then run locally.
- Deterministic offline fallback responder. It recognizes a few simple intents and explicitly declines unknown questions.
- Unit tests for the fallback responder.

## Conversation AI status — important
The chat interface is present, but a full generative conversational AI is not yet integrated. The fallback is not a language model and must not be presented as one. This branch no longer calls OpenRouter or another hosted AI service and no longer asks for a cloud API key.

## Candidate full conversational app source reviewed
SmolChat-Android (Apache-2.0): https://github.com/shubham0204/SmolChat-Android

SmolChat is a complete Android chat application with local GGUF model management, a chat interface, conversation settings, and offline inference. It is more than a bare inference engine. Its code depends on its own Gradle modules and native llama.cpp/cpu_features submodules. It is not yet ported into this app. A proper source integration must include the app-level chat/model-management code, compatible Gradle dependencies, native submodules, license notices, and an Android build on the target SDK. Merely adding a llama.cpp library or naming SmolChat would not complete that work.

## Current limitations
- No generative conversational model or model weights are bundled.
- No offline ASR engine is bundled; the speech recognition intent may use Android services.
- Camera intent commonly returns a thumbnail; CameraX is required for full-resolution continuous capture.
- Image labeling is not OCR or advanced scene reasoning.
- Bluetooth audio routing uses Android system routing; no custom glasses control protocol is implemented.
- No claim of a successful APK build or runtime device test is made until CI/device results are available.

## Build
Open in Android Studio with JDK 17+ and the Android SDK required by the Gradle configuration. Run unit tests and assembleDebug. The GitHub Actions workflow builds and runs unit tests on pushes and pull requests to Vanilla-AI.

## Anti-hallucination and privacy
- The offline fallback does not invent answers to unknown prompts.
- Image labels are always described as probable.
- No hosted chat API is called and no API key is requested.
- Do not claim that a model, camera, microphone, or Bluetooth feature works unless it has been tested on the target device.
