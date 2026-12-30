# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 9+ (API 28), phone-side assistant for smart glasses.

## Current implementation (0.3.0)
- Compose interface and Vanilla conversation screen.
- Android speech-recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic, not verified facts.
- Hybrid translation: SMaLL-100 INT8 ONNX is the primary local engine (100 languages); ML Kit Translation is retained as fallback when SMaLL-100 does not cover a language pair or its model cannot run. The SMaLL-100 model files download on first use into app-private storage (about 609 MB), then inference is local.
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


## Translation engines (0.3.0)
- Primary engine: [SMaLL-100 ONNX INT8](https://huggingface.co/casawolice/small100-onnx), MIT-licensed, direct translation among 100 languages.
- Android runtime: ONNX Runtime Android 1.20.0 and DJL Hugging Face tokenizers 0.30.0.
- The encoder, merged decoder, tokenizer and language-token map download on first translation to the app-private `files/small100` directory. They are not bundled in the APK. Allow approximately 609 MB plus temporary download space and an internet connection for initial setup.
- After successful download, SMaLL-100 is intended to translate offline. ML Kit remains as a secondary engine and may download its own language packs.
- Source-language identification currently uses ML Kit. Translation is probabilistic; verify important results.
- The Android SMaLL-100 inference loop is adapted from the model publisher's reference implementation. A successful Android CI build and real-device inference test are still required before calling this integration verified.
