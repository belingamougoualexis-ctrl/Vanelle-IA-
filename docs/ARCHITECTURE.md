# Vanilla AI / JARVIS GLASSES — Architecture

## Phone companion (this Android app)
- Kotlin + Jetpack Compose, Material 3.
- Three simple areas: Home, Glasses, Settings.
- Preferences are stored locally with SharedPreferences.
- Bluetooth association is opened through Android system settings.
- A real GLB eyewear model is rendered by SceneView/Filament; touch gestures provide orbit, pan and zoom.
- The CC0 model is fetched by CI into app assets before APK assembly and is available offline in the resulting APK.
- The phone companion does not request camera or microphone permissions and does not pretend to operate the glasses' sensors.

## Glasses-side runtime (hardware integration still pending)
- Intended hardware: Raspberry Pi 5 with camera, microphone, battery and audio output; existing Bluetooth glasses/speaker can be used for audio where compatible.
- Camera capture, microphone capture, speech recognition, assistant inference, translation and spoken responses belong to the glasses-side runtime, not to the phone companion UI.
- Android now includes an authenticated Wi-Fi configuration client. It posts versioned settings to the Pi `/api/v1/config` endpoint and accepts success only after an explicit `applied=true` acknowledgement. HTTPS is preferred; HTTP is restricted in app code to private LAN hosts.
- A matching authenticated Python configuration service and systemd unit are now included under `raspberry_pi/`. They must be installed and tested on the actual Pi before end-to-end Wi-Fi sync is considered verified.
- BLE/GATT data transfer remains gated on the actual firmware UUIDs, characteristics, authentication and command acknowledgements. Android Bluetooth settings currently provide OS-level pairing only.

## Raspberry Pi configuration service\n- `raspberry_pi/vanilla_config_server.py` receives authenticated settings, validates them and atomically stores the configuration file. Install instructions and a systemd unit are in `raspberry_pi/README.md`. This service is configuration-only; it is not the complete glasses AI runtime.\n\n## Transport protocol\n- See [PI_TRANSPORT_PROTOCOL.md](PI_TRANSPORT_PROTOCOL.md) for the Wi-Fi JSON contract and BLE implementation gate.\n\n## AI and model code in this repository
- Qwen2.5, SmolVLM2, SMaLL-100, Vosk and Tesseract engine sources are present.
- The Android CI workflow fetches model weights for packaging; this does not prove those engines are deployed on the Raspberry Pi.
- Keep text generation, OCR labels and vision output distinguishable; OCR/object labels are fallible hints, not verified facts.
- Hallucination mitigation: prefer evidence, state uncertainty, ask when input is ambiguous, and never claim zero hallucinations.

## Quality and performance
- Compose layouts use dp and adaptive sizing rather than forcing a fixed 4K viewport.
- The glasses GLB uses 2K PBR textures; final perceived sharpness depends on the device display and GPU.
- Validate memory, thermals, frame rate and model loading on the target Android device and glasses hardware.
