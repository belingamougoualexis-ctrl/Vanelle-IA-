# Local conversational model setup

1. Build the app from the `Vanilla-AI` branch with JDK 21, Android SDK 36, NDK 27.2.12479018 and CMake 3.31.6.
2. Install the debug APK on an Android 10+ arm64-v8a device.
3. Open the Vanilla chat screen and choose **Télécharger et activer l'IA**.
4. Keep the app open and connected to the internet until the approximately 491 MB Qwen2.5-0.5B-Instruct Q4_K_M model has downloaded and loaded.
5. Send a message. Once the model is stored in app-private files, chat inference runs locally without a network connection.

The GGUF file is stored under the application's private `files/models` directory and is not added to Git or bundled in the APK. Uninstalling the app removes that private model file.

## Native build

The llama.kt JNI binding is pinned as a submodule. The Gradle `preBuild` dependency initializes nested submodules, runs the vendor bootstrap and builds the OpenCL loader. This first build requires internet access and can be lengthy.

## Scope and limitations

- This is a small 0.5B-parameter language model, not a frontier-scale assistant.
- CPU inference is selected for broad compatibility; actual speed and memory use need device testing.
- Low-temperature sampling and a conservative system prompt reduce, but do not eliminate, incorrect answers.
- The Qwen model license and llama.kt runtime license are both Apache-2.0; see their upstream repositories for full notices.
