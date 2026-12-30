# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 9+ (API 28), phone-side assistant for smart glasses.

## Implemented in 0.2.0
- Compose UI with Android speech recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic.
- Multilingual on-device ML Kit translation: source language auto-detected, user selects target from ML Kit's supported language list, translation model downloads once and runs locally; first model download requires internet. This is broad multilingual coverage, not literally every language on Earth.
- Functional conversation screen added with chat messages, asynchronous AI requests, spoken answers, and OpenRouter model routing (`openrouter/auto`). Users configure their own API key in the chat settings; it is stored in app-private SharedPreferences and is not committed to source.
- Small deterministic offline responder that explicitly declines unknown questions rather than inventing answers.
- Unit tests for basic responder safety.
- No paid API key or hosted AI backend required for these implemented functions.

## Selected open-source conversational AI project (integration source)
- Selected SmolChat-Android (Apache-2.0): https://github.com/shubham0204/SmolChat-Android . It is a maintained Android app released on Google Play and GitHub; the project documents offline GGUF chat, model management, custom system prompts/sampling settings, Markdown, voice input, inference benchmarking, and native llama.cpp JNI. Its GitHub page reports 949 stars and 160 forks at research time; releases include performance and stability fixes. This is a real project used/distributed by others, not a bare inference AAR.
- The previous llama-android AAR integration and our thin LocalLlmEngine wrapper have been removed. SmolChat is the source project to port its native JNI inference module, Kotlin API, model manager and chat flow into Vanilla while preserving the JARVIS GLASSES UI and existing camera/translation features. SmolChat's full app is not a drop-in Gradle library; the source-port still needs to be completed and built/tested. No API/cloud inference is planned.

## OpenUltron assistant integration target
- OpenUltron (https://github.com/codeWithNitish01/OpenUltron) is additionally tracked as the requested full conversational assistant candidate, not just an inference engine.
- Integration tracking and porting checklist: [docs/OPENULTRON_INTEGRATION.md](docs/OPENULTRON_INTEGRATION.md).
- **OpenUltron is not yet embedded or runnable inside Vanilla AI.** It requires source-level porting, license/dependency review, and Android build/device testing. This commit only records the target and the plan; it does not claim a completed merge.

## Conversational AI setup and limits
- Open the app's conversational chat screen, tap Settings, and enter an OpenRouter API key created at https://openrouter.ai/ . Internet access and provider/model availability are required for generative replies; provider costs or free-tier limits depend on the selected service. Never paste a key into GitHub or source code.
- The OpenRouter chat module is integrated, but **the OpenUltron project's own full assistant engine and workflows are not ported**. Chat history currently lives in the active screen session, not durable database storage. No APK build or runtime API test has been performed in this repository-edit session.

## Current limitations
Not yet a full generative JARVIS. A local LLM needs a model file, inference runtime (e.g. llama.cpp JNI), phone memory/latency/thermal testing, and model license verification. No LLM weights are included. Image labeling is not advanced reasoning/OCR; speech recognition may use Android services. Translation covers the language pairs provided by ML Kit; very low-resource languages and some regional variants may be unavailable. Model packs are downloaded per pair. Bluetooth audio uses Android system routing; no glasses control protocol yet.

## Build
Open in Android Studio, install Android SDK 36 and JDK 17+. Sync Gradle, run unit tests and assembleDebug from Android Studio. CI workflow is configured on pushes and pull requests.

## Open-source integration
AugmentOS / OpenSourceSmartGlasses and OpenGlass, VisionClaw, Smart-AI-Glasses-Assistant, Horizon AI Glasses, VisionQwen, GlassKit are reference projects, not drop-in Android modules. Each needs source/license/dependency review before porting. ML Kit Translation and Image Labeling are wired as Android dependencies. Offline Translator (DavidVentura/offline-translator) was evaluated as an open-source 62-language Android reference; its GPL-3.0-or-later license and large model/runtime footprint mean we have not imported its source wholesale. Instead, Vanilla now uses ML Kit's language detection and dynamically selectable target language. RTranslator (niedev/RTranslator) is another reference for offline speech translation, with its own model and dependency integration work. No upstream repository was blindly copied.

## Anti-hallucination
Do not claim image labels are certain. Do not fabricate answers for unknown prompts. Do not store secrets or tokens in source.
