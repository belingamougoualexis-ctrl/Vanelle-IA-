# Integration status 0.2.0

Added: Compose interface wired to Android speech recognition, Text-to-Speech, camera capture, ML Kit on-device image labeling and EN→FR translation, safe unknown-query fallback, and basic unit tests.

Not yet complete: local generative LLM runtime/model, wake word, truly offline ASR/TTS, continuous camera, OCR, scene understanding, streaming interpreter translation, Bluetooth glasses control protocol, and build verification. Camera intent usually returns a thumbnail; CameraX is needed for full-resolution in-app capture.

Upstream projects listed in README are references, not wholesale merges. Port modules only after checking their platform, license, security, dependencies and attribution. GitHub Actions must report success before claiming tests/build passed.
