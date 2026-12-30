# Vanilla AI / JARVIS GLASSES — Architecture phone-first

## System design
- No Raspberry Pi or other separate computer is part of the build.
- Smart glasses connect directly to the user's Android phone over supported Bluetooth and/or Wi-Fi.
- The Android phone is the system brain and runs the Vanilla AI app: assistant inference, voice command processing, vision analysis, translation, conversation memory, internet access and response generation.
- Glasses provide the physical camera, microphone, speaker/audio output and wearable controls, according to the actual model and firmware.
- Phone stays in the pocket; the glasses are the hands-free sensor/audio interface. Voice is the main interaction method, while the app UI is for pairing and configuring.

## Android companion
- Kotlin + Jetpack Compose, Material 3.
- Three simple areas: Home, Glasses, Settings.
- Preferences are stored locally with SharedPreferences.
- Bluetooth association currently opens Android system settings; the app does not yet claim a custom BLE connection or data stream.
- A real GLB eyewear model is rendered by SceneView/Filament; touch gestures provide orbit, pan and zoom.
- The CC0 model is fetched by CI into app assets before APK assembly and is available offline in the resulting APK.

## Glasses communication
- Bluetooth can provide pairing and audio profiles, and BLE/GATT may carry controls and telemetry if the glasses firmware supports it.
- Wi-Fi is the likely path for higher-bandwidth camera/video data, but only if the glasses expose a documented stream, hotspot or local endpoint.
- Do not invent UUIDs, camera URLs, pairing tokens or manufacturer commands. Obtain the glasses model and its actual protocol before enabling real camera/audio/command transfer.
- The app must report connected, camera-ready, microphone-ready and battery states only after reading real device state, never as demo success.

## AI and model code in this repository
- Qwen2.5, SmolVLM2, SMaLL-100, Vosk and Tesseract engine sources are present in this branch.
- Model weights are fetched by the Android CI workflow for packaging; confirm model size, runtime memory and device performance before promising that every model runs simultaneously on the phone.
- Vision, speech recognition, translation and response audio must be wired into a single phone-side orchestration pipeline using real incoming glasses data.
- Keep text generation, OCR labels and vision output distinguishable; OCR/object labels are fallible hints, not verified facts.
- Hallucination mitigation: prefer evidence, state uncertainty, ask when input is ambiguous, and never claim zero hallucinations.

## Quality and performance
- Compose layouts use dp and adaptive sizing rather than forcing a fixed 4K viewport.
- The glasses GLB uses 2K PBR textures; final perceived sharpness depends on the device display and GPU.
- Validate memory, thermals, model loading, battery use and latency on the target Android device.
- Test the actual glasses Bluetooth/Wi-Fi integration on real hardware before claiming hands-free operation is complete.
