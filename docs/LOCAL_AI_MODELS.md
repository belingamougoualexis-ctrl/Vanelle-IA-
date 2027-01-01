# JARVIS — moteurs IA locaux Android

- Qwen 2.5 0.5B Instruct Q4_K_M : inférence GGUF CPU via llama.cpp, module Android :llama, JNI.
- Whisper tiny multilingual : transcription PCM 16 kHz mono via whisper.cpp, module Android :whisper, JNI.
- ML Kit OCR et détection d'objets : traitement local des images reçues des lunettes.
- ML Kit Translation : modèles téléchargés par paire de langues ; traduction locale après installation.

Les bibliothèques C++ sont récupérées depuis des commits upstream épinglés dans les CMakeLists, puis compilées pour Android par le NDK. Les poids sont téléchargés dans le stockage privé de l'application et ne sont jamais commités.

| Modèle | Usage | Taille indicative |
|---|---|---:|
| Qwen 2.5 0.5B Q4_K_M | Assistant local | ~491 MB |
| Whisper tiny multilingual | Reconnaissance vocale | ~75 MiB |

Total indicatif : environ 566 MB, hors bibliothèques natives, cache et modèles de traduction.

Limites : Qwen 0.5B convient aux demandes simples et n'égale pas un grand modèle cloud. Whisper tiny est léger mais moins précis que des modèles plus grands dans le bruit. La détection ML Kit reconnaît des catégories d'objets courants ; ce n'est pas une compréhension visuelle multimodale complète. Le premier téléchargement des poids et des langues de traduction nécessite Internet. Le firmware ESP32 doit exposer /health et /capture ; la compatibilité OV3660 doit être testée sur le matériel réel.

Références :
- https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- https://github.com/ggml-org/whisper.cpp/tree/master/examples/whisper.android
- https://developers.google.com/ml-kit/vision/text-recognition/v2/android
- https://developers.google.com/ml-kit/vision/object-detection/android
- https://developers.google.com/ml-kit/language/translation/android
