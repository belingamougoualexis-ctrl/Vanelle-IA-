# Vanilla AI Architecture

Native Android Kotlin + Compose phone companion; glasses may be Bluetooth audio accessories or supported camera/display peripherals. Avoid assumptions about proprietary Meta/Rokid SDKs.

Planned capability modules: assistant orchestrator; voice (Android capture, offline ASR candidates Vosk/Whisper, TTS); vision (CameraX, OCR/ML Kit, image-to-model); LLM provider interface (local and optional cloud, secrets via Android Keystore); translation (offline pack + optional online fallback); glasses Bluetooth/audio adapter; privacy and explicit permission UX.

Hallucination mitigation: distinguish generated text from retrieved facts, cite sources where possible, clarify ambiguous input, admit uncertainty, test accuracy; never promise zero hallucinations.

Scaffold limitation: voice button is a demo toggle and text field is not wired to an inference engine. Camera, ASR, TTS, translation, Bluetooth and LLM adapters remain unimplemented.