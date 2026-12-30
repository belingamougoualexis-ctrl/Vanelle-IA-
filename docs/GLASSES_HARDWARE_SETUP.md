# JARVIS GLASSES — hardware integration handoff

This app is phone-first. There is no Raspberry Pi or second compute board in the design.

## Phone responsibilities
- Run Vanilla AI inference and assistant orchestration.
- Handle wake/voice commands, speech recognition, vision reasoning, OCR, translation, memory and network access.
- Play assistant replies through the phone or a supported glasses Bluetooth audio profile.
- Present truthful connection and sensor readiness; never display a fake connected state.

## Glasses responsibilities
Only features exposed by the actual glasses firmware can be used: camera, microphone, Bluetooth audio, BLE controls/telemetry, Wi-Fi camera stream, battery and hardware buttons.

## Required hardware details before coding the vendor link
Please provide the glasses make/model or a photo of the product label/manual, and any companion app name. If available, collect:
- Bluetooth device name and profile (A2DP/HFP/HSP/LE Audio).
- Whether the glasses expose BLE GATT; vendor service/characteristic UUIDs and read/write/notify behavior.
- Camera stream transport (Wi-Fi hotspot, RTSP, HTTP/MJPEG, WebRTC, vendor SDK, or another documented protocol).
- Camera stream address/authentication and video format/resolution/frame rate.
- Microphone capture path and whether Android receives it through HFP/LE Audio or a vendor API.
- Supported control commands and acknowledgements (camera shutter, capture, recording, wake, volume).
- Battery/charging telemetry format and availability.
- Firmware version and Android compatibility requirements.

## Integration plan once protocol is known
1. Implement Android runtime permissions and bonded-device discovery; report pairing separately from data connection.
2. Implement the documented BLE GATT session and command/notification handling.
3. Implement camera stream intake over the real supported Wi-Fi/vendor path; never assume Bluetooth carries video.
4. Route camera frames into the phone-side vision model and microphone/audio into the speech pipeline.
5. Route assistant speech to the available audio profile and handle reconnect, timeout and permission loss.
6. Add automated tests for state handling plus real-device tests for pairing, stream continuity, latency, heat, memory and battery.

## Current status
Android pairing currently opens the system Bluetooth settings. A custom GATT session, camera feed, glasses microphone stream, command channel and sensor telemetry have not been verified. The app must not pretend these are live until tested with the exact glasses.
