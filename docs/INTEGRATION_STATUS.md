# Integration status 0.2.1

## Implemented in this branch
- Native Compose home screen and Vanilla conversation UI.
- Chat screen uses the deterministic offline fallback only; no OpenRouter or hosted model endpoint is called.
- Android speech-recognition intent and Text-to-Speech.
- Camera intent plus ML Kit image labeling.
- ML Kit language identification and on-device translation model downloads.
- Unit tests for safe fallback behavior.

## Not implemented
- A complete generative conversational assistant application.
- SmolChat-Android source port (including its model manager, chat UX, settings, Gradle modules, native llama.cpp and cpu_features dependencies).
- Bundled model weights, offline ASR, continuous camera, OCR, advanced scene understanding, Bluetooth glasses protocol.

## Verification
The source edits in this commit are not a substitute for a successful Android build or a device test. Use the Android CI result for this branch before claiming build success.