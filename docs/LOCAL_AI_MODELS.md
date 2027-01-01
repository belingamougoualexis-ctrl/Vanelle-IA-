# JARVIS local AI models

Model weights are stored on the phone, not committed to Git.

| Model | Purpose | Approximate size |
|---|---|---:|
| Qwen2.5-0.5B-Instruct Q4_K_M | Local text assistant weights | 491 MB |
| Whisper tiny multilingual | Offline speech-recognition weights | 75 MiB |
| ML Kit Latin OCR | Offline text extraction | about 4 MB |
| ML Kit object detection | On-device object localisation / coarse categories | bundled |
| ML Kit translation | Offline after downloading each language pair | on demand |

Qwen is Apache-2.0 and multilingual, including French. Whisper tiny is multilingual. Qwen and Whisper weights total about 566 MB, leaving substantial room below the 4 GB target.

## Runtime truth

- OCR and object detection are connected to the Android app using bundled ML Kit models.
- Translation is connected; the first language-pair download requires Internet, then translation runs on-device.
- Android speech recognition is requested in offline-preferred mode; availability depends on the speech provider and its installed French pack.
- Qwen and Whisper weights are catalogued but their native llama.cpp / whisper.cpp Android inference runtimes are not linked yet. The LLM and Whisper therefore must not be described as operational in this version.

Official references:
- https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
- https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- https://github.com/ggml-org/whisper.cpp/tree/master/examples/whisper.android
- https://github.com/ggml-org/whisper.cpp/blob/master/models/README.md
- https://developers.google.com/ml-kit/vision/text-recognition/v2/android
- https://developers.google.com/ml-kit/vision/object-detection/android
- https://developers.google.com/ml-kit/language/translation/android
