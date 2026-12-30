# Vanilla AI — Android companion for JARVIS GLASSES

Native Kotlin + Jetpack Compose app, Android 10+ (API 29), phone-side assistant for smart glasses.

## Model packaging policy

Model weights are downloaded by the GitHub Actions build and packaged inside the APK assets. The installed app does not fetch the Qwen or SMaLL-100 model weights from the network. The first activation copies bundled assets into app-private storage for the native runtimes; this is a local file copy, not a model download.

The two currently packaged model families require roughly 1.1 GB of raw weights before APK and native-library overhead. Expect a very large APK and substantial install/storage requirements. The GitHub Actions artifact, not the Git repository, carries the assembled binary weights.

## Conversational AI (local, no API)

- Qwen2.5-0.5B-Instruct GGUF Q4_K_M (approximately 491 MB), Apache-2.0.
- Native inference through llama.cpp via the Kotlin/Android JNI binding [llama.kt](https://github.com/tensai-app/llama.kt), Apache-2.0.
- Model inference is local after installation. The 0.5B model is small and can make mistakes; low-temperature sampling and a cautious prompt reduce but do not eliminate hallucinations.
- arm64-v8a only; Android 10+, Android NDK 27.2.12479018 and JDK 21.

## Translation

- SMaLL-100 ONNX INT8, MIT-licensed, packaged with the app; supports its documented 100-language set, not every language in existence.
- ONNX Runtime Android 1.20.0 and DJL Hugging Face tokenizers 0.30.0.
- Encoder, merged decoder, tokenizer and language map are included in APK assets. Translation does not download these model files at runtime.

## Other existing capabilities and limitations

- Jetpack Compose interface and Vanilla conversation screen.
- Android speech-recognition intent and Android Text-to-Speech are still used; the speech recognizer may rely on Android services and is not yet a bundled offline ASR model.
- Camera capture currently uses Android camera intent and ML Kit image labeling. It is not yet OCR or advanced scene reasoning.
- PaddleOCR, SmolVLM2 and a dedicated bundled offline speech-recognition model are not yet integrated. They must be selected, licensed, packaged and tested before claiming those capabilities.
- Bluetooth audio uses Android system routing; a custom glasses control protocol is not implemented.
- No real-device inference test is claimed until the APK is installed and exercised on hardware.

## Build

Requires JDK 21, Android SDK 36, NDK 27.2.12479018 and CMake 3.31.6. GitHub Actions fetches the model weights during the build, packages them into the APK, runs the Android unit tests, and uploads the APK as a workflow artifact.

## Licenses

- Qwen2.5-0.5B-Instruct GGUF: Apache-2.0, https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
- SMaLL-100 ONNX: MIT, https://huggingface.co/casawolice/small100-onnx
- llama.kt: Apache-2.0, https://github.com/tensai-app/llama.kt
- llama.cpp and vendored dependencies retain their own license and attribution files.


## Reconnaissance vocale et vision embarquées

- **Parole vers texte (français)** : Vosk Android avec le modèle `vosk-model-small-fr-0.22`, inclus dans les assets de l'APK et exécuté localement. Le micro ne transmet pas l'audio à un service cloud.
- **OCR français/anglais** : Tesseract 5 via Tesseract4Android, avec les fichiers `fra.traineddata` et `eng.traineddata` embarqués.
- **Analyse d'image** : ML Kit Image Labeling utilise son modèle bundled et fournit des étiquettes d'objets probables. L'OCR Tesseract lit le texte visible.
- Les modèles Vosk et Tesseract sont récupérés pendant la compilation CI puis intégrés à l'APK. Aucun téléchargement de modèle n'est requis par l'utilisateur.
- La capture caméra actuelle utilise l'aperçu bitmap fourni par l'application caméra; une capture haute résolution et la compréhension visuelle descriptive avancée restent des améliorations distinctes.
