# Firmware ESP32-S3-CAM

ESP-IDF firmware for the ESP32-S3-CAM + OV3660 module. It starts a WPA2 SoftAP named \`JARVIS-GLASSES\` and an HTTP server with \`/health\` and \`/capture\`.

## Build and flash

\`\`\`bash
cd firmware
idf.py set-target esp32s3
idf.py menuconfig
idf.py build
idf.py -p PORT flash monitor
\`\`\`

Before flashing, set a personal Wi-Fi password (at least 8 characters) and enter the exact camera GPIO map from your board schematic. The included values are placeholders only. Confirm PSRAM is enabled for the exact board.

Default address: \`192.168.4.1\`. Do not expose this prototype HTTP endpoint to the public Internet.
