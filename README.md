# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 10+ (API 29), phone-side assistant for smart glasses.

## Conversational AI (local, no API)

- Qwen2.5-0.5B-Instruct in GGUF Q4_K_M (approximately 491 MB), Apache-2.0 model license.
- Native inference through llama.cpp via the Kotlin/Android JNI binding [llama.kt](https://github.com/tensai-app/llama.kt), Apache-2.0.
- The model is downloaded once, on user request, into app-private storage. After that first download, conversation inference is local and does not require a server, subscription, account, or API key.
- The app targets arm64-v8a. The llama.kt binding requires Android 10+, Android NDK 27.2.12479018 and JDK 21.
- The chat includes a conservative system instruction and low-temperature sampling. This reduces variability but cannot guarantee zero hallucinations.

## Native dependency setup

The llama.kt source is pinned as a Git submodule at `libs/llama.kt`. Clone with submodules or run:

```bash
git submodule update --init --recursive
bash libs/llama.kt/scripts/bootstrap.sh
```

Gradle's `preBuild` task runs the native bootstrap automatically. The bootstrap script fetches pinned upstream native sources; the first native build therefore requires an internet connection and can take several minutes.

## Existing capabilities

- Compose interface and Vanilla conversation screen.
- Android speech-recognition intent and Android Text-to-Speech.
- Camera capture through Android camera intent and on-device ML Kit image labeling. Labels are probabilistic, not verified facts.
- Hybrid translation: SMaLL-100 INT8 ONNX is the primary local engine (100 languages); ML Kit is retained as fallback. SMaLL-100 model files download on first use into app-private storage (about 609 MB).
- Deterministic offline fallback responder remains available outside the generative chat.

## Important limitations

- The Qwen model is not bundled in the APK: the user explicitly downloads it once (about 491 MB). The APK therefore remains smaller.
- Initial model download and native build require internet. After the model is installed, LLM inference is local.
- Qwen 0.5B is a small model. It is useful for basic conversations, but is not equivalent to a large cloud assistant and may make mistakes.
- Model inference is currently CPU-only for compatibility. Performance and memory use must be measured on the actual phone and Raspberry Pi 5.
- No real-device inference test or successful CI result is claimed until the new workflow passes and the app is exercised on hardware.
- The current speech-recognition intent may use Android services; it is not yet a bundled offline ASR engine.
- Camera intent commonly returns a thumbnail; image labeling is not OCR or advanced scene reasoning.
- Bluetooth audio routing uses Android system routing; no custom glasses control protocol is implemented.

## Translation

- Primary engine: [SMaLL-100 ONNX INT8](https://huggingface.co/casawolice/small100-onnx), MIT-licensed, direct translation among 100 languages.
- Android runtime: ONNX Runtime Android 1.20.0 and DJL Hugging Face tokenizers 0.30.0.
- The encoder, merged decoder, tokenizer and language-token map download on first use to app-private storage. Allow approximately 609 MB plus temporary download space and an internet connection for initial setup.
- After successful download, SMaLL-100 is intended to translate offline. ML Kit remains as a secondary engine and may download its own language packs.

## Build and test

Requires JDK 21, Android SDK 36, NDK 27.2.12479018 and CMake 3.31.6. GitHub Actions runs `gradle :app:assembleDebug :app:testDebugUnitTest` on pushes and pull requests to `Vanilla-AI`.

## Licenses

- Vanilla AI app code: repository license / project notices.
- Qwen2.5-0.5B-Instruct GGUF: Apache-2.0, model repository: https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
- llama.kt: Apache-2.0, source: https://github.com/tensai-app/llama.kt
- llama.cpp and its vendored dependencies retain their own license and attribution files in the submodule.
