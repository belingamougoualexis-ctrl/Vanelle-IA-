# Integration status — Vanilla-AI-bundled-models

## Target architecture
- Raspberry Pi has been removed from the project.
- Glasses connect directly to the Android phone.
- Android phone runs Vanilla AI and is responsible for assistant inference, voice commands, vision analysis, translation, memory and internet access.
- Glasses act as wireless camera/microphone/audio interface and wearable controls, according to supported hardware features.

## Companion application
- Native Android Kotlin + Jetpack Compose.
- Premium warm palette, simplified navigation, saved local preferences.
- Interactive GLB eyewear viewer powered by SceneView/Filament; users can orbit and zoom.
- CC0 Round Glasses model (about 1 MB, 9,196 triangles and 2K PBR textures). CI downloads it into app assets so the APK can display it offline.
- Bluetooth pairing opens Android system settings. A custom BLE connection, Wi-Fi camera stream and actual glasses command/data path are not yet verified.

## AI/model pipeline
- Qwen2.5, SmolVLM2, SMaLL-100, Vosk and Tesseract integration code exists in this branch.
- Model weights are fetched by the Android CI workflow at build time; confirm memory, runtime performance and packaged APK size on target phone.
- Phone-side AI orchestration must be wired to actual glasses camera/microphone streams and speaker output; the current app UI does not yet prove this full hands-free path.
- Do not promise zero hallucinations; use uncertainty wording and test factual accuracy.

## Immediate next implementation gate\n- The CI workflow no longer references or compiles any Raspberry Pi service.\n- Repository search for Raspberry Pi references in indexed code returned no results after cleanup.\n- Current Bluetooth action still opens Android pairing settings; the app does not yet read bonded-device state or connect to a custom BLE service.\n- Do not implement a guessed camera URL, BLE UUID, microphone endpoint or command set. Hardware protocol work is blocked until the exact glasses model and firmware protocol are supplied.\n\n## Hardware communication still required
- Identify the exact glasses model and supported Bluetooth audio/BLE GATT and Wi-Fi camera protocols.
- Implement actual pairing/session state, camera and microphone stream intake, command acknowledgements, audio output routing and battery telemetry where available.
- Do not fake a connected state or claim sensors work before real hardware verification.

## Verification
- Android CI triggers native bootstrap, model asset fetch, debug APK assembly and unit tests.
- Check the latest workflow before claiming compilation success.
- A successful CI build does not replace a real-device test, a Bluetooth firmware test, camera stream test, audio routing test or AI latency/thermal validation.
