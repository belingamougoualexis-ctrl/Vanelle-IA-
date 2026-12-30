# JARVIS GLASSES — ESP32-S3-CAM OV3660 direct phone link

## Hardware target
Firmware targets the Waveshare ESP32-S3-CAM-OVxxxx with OV3660 camera pin map. If your carrier board differs, verify GPIO wiring before flashing. OV3660 supports up to 2048×1536 stills; VGA 640×480 JPEG is the live-preview default to reduce Wi-Fi bandwidth and phone AI load.

## Wi-Fi topology
- ESP32 creates a 2.4 GHz access point named JARVIS-GLASSES.
- Default password: JarvisCam-8264. Change it before use.
- IP: 192.168.4.1.
- /api/status returns device/camera readiness JSON.
- /capture returns one JPEG frame.
- Port 81 /stream serves MJPEG multipart.
- Android must join this AP. It may report no internet; app can use cellular routing for online services if supported.
- Android receiver: app/src/main/java/ai/vanilla/assistant/CameraMjpegClient.kt. Frame callback runs on worker thread; stop stream when not needed and handle Bitmap ownership.

## Firmware
firmware/esp32-s3-cam-ov3660/jarvis_camera.ino
Install Arduino ESP32 core and esp32-camera, select ESP32-S3 Dev Module, enable PSRAM/OPI as appropriate, then flash over USB-C.

## Current limits and validation
Firmware provides camera transport only, not BLE controls, mic I2S capture or audio response. The source has not been built/flashed/tested on physical hardware. MJPEG is unauthenticated on the local AP; use a unique password and don't bridge to untrusted networks. Android receiver is transport scaffolding; UI network selection and forwarding frames into the vision model remain to be connected. Never show camera connected until /api/status and real frame receipt succeed.
