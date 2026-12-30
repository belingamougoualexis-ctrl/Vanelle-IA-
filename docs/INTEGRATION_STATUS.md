# Integration status — Vanilla-AI-bundled-models

## Companion application
- Native Android Kotlin + Jetpack Compose companion UI.
- Premium warm palette, simplified navigation, saved local preferences.
- Interactive GLB eyewear viewer powered by SceneView/Filament; users can orbit and zoom.
- CC0 Round Glasses model from Grab3D (about 1 MB, 9,196 triangles and 2K PBR textures). CI downloads it into app assets so the APK can display it offline.
- No camera or microphone controls are exposed on the phone companion UI.

## Hardware integration status
- Android now has a Wi-Fi settings screen with a Raspberry Pi endpoint and a pairing-token field. The token is not stored on the phone.
- The client sends the selected assistant, voice, translation and language preferences to POST /api/v1/config and requires an explicit applied=true acknowledgement.
- A matching Python HTTP configuration service and systemd unit are now included in raspberry_pi/. The service must still be installed and tested on the physical Pi; end-to-end Wi-Fi synchronization is not yet verified.
- Bluetooth pairing still opens Android system settings. BLE data transfer, battery telemetry and remote command delivery remain blocked until the actual Pi firmware GATT UUIDs and characteristics are available.
- See docs/PI_TRANSPORT_PROTOCOL.md for the contract. Do not label either transport connected until a real acknowledgement is received.

## AI/model pipeline status
- Qwen2.5, SmolVLM2, SMaLL-100, Vosk and Tesseract integration code exists in this branch.
- Model weights are fetched by the Android CI workflow at build time; they are not present in the Git tree itself.
- The phone companion screen does not expose camera/microphone/AI actions. Runtime placement of AI workloads on the glasses/Raspberry Pi remains an architecture decision and is not yet validated on physical hardware.
- Do not promise zero hallucinations; use uncertainty wording and test factual accuracy.

## Verification
- A push to this branch triggers Android CI: native bootstrap, model asset fetch, debug APK assembly and unit tests.
- Build status must be checked on the latest workflow run before claiming compilation success.
- A successful CI build does not replace a real-device test, a Bluetooth firmware test, or a 3D model load test on a device.
