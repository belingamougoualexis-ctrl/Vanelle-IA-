# Vanilla AI — Android companion for JARVIS GLASSES

Application Android native Kotlin + Jetpack Compose, API 29+, pensée pour fonctionner localement sur le téléphone/la tablette qui accompagne les lunettes.

## IA conversationnelle locale

- Qwen2.5-0.5B-Instruct GGUF Q4_K_M, embarqué dans les assets de l'APK.
- Inférence locale via llama.cpp et llama.kt.
- Aucun appel à une API d'IA cloud n'est nécessaire pour la conversation de base.
- Le modèle est compact : il reste limité et peut se tromper. Les consignes prudentes ne garantissent pas l'absence d'hallucinations.

## Compréhension visuelle locale

- SmolVLM2-500M-Video-Instruct GGUF Q4_K_M et son projecteur mmproj F16 correspondant sont ajoutés aux modèles embarqués.
- Le modèle visuel est distinct de Qwen : le projecteur doit correspondre exactement au modèle SmolVLM2.
- La couche native llama.cpp/mtmd est déjà présente dans le sous-module llama.kt. Le script `scripts/patch_llama_multimodal.py` expose l'initialisation mtmd et le passage de chemins d'images depuis Kotlin/JNI.
- Lorsqu'une photo est capturée, Vanilla peut envoyer le fichier image réel au modèle multimodal et recevoir une réponse libre sur la scène, les objets et le texte visible. Les étiquettes ML Kit et l'OCR sont des indices complémentaires, pas le substitut à l'image.
- Le patch JNI est appliqué après le bootstrap du sous-module, de façon idempotente. Il dépend de la version épinglée de llama.kt et échoue explicitement si les points d'ancrage du code ont changé.
- Cette intégration doit encore passer la compilation CI et un essai sur appareil. Ne pas considérer la compréhension visuelle comme validée tant que ces tests ne sont pas réussis.

## Traduction

- SMaLL-100 ONNX, paquet de traduction multilingue documenté pour 100 langues.
- ONNX Runtime Android et tokenizer Hugging Face.
- Les modèles sont copiés depuis les assets locaux ; pas de téléchargement de poids au premier lancement.
- SMaLL-100 ne couvre pas toutes les langues existantes et les paires non prises en charge doivent être signalées.

## Voix et OCR hors ligne

- Reconnaissance vocale française avec Vosk Android et son modèle compact embarqué.
- OCR français/anglais avec Tesseract4Android et les fichiers `fra.traineddata` et `eng.traineddata`.
- Les résultats de reconnaissance sont calculés localement.
- La synthèse vocale utilise le moteur Android configuré sur l'appareil.

## Matériel et compilation

- Cible arm64-v8a, Android 10+.
- NDK 27.2.12479018, JDK 21, Android SDK 36 et CMake 3.31.6.
- Les poids sont récupérés pendant la compilation GitHub Actions puis empaquetés dans l'APK ; l'application ne les télécharge pas depuis Internet après installation.
- L'APK sera volumineux : Qwen, SmolVLM2, mmproj, SMaLL-100, Vosk et Tesseract sont tous intégrés. Le poids exact final doit être relevé sur l'artifact CI.
- L'inférence visuelle et le moteur conversationnel utilisent des modèles distincts. La mémoire disponible et la vitesse dépendent fortement du matériel Android.

## Licence et attribution

- Qwen2.5-0.5B-Instruct : Apache-2.0 — https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
- SmolVLM2-500M-Video-Instruct GGUF : Apache-2.0 — https://huggingface.co/second-state/SmolVLM2-500M-Video-Instruct-GGUF
- SMaLL-100 ONNX : MIT — https://huggingface.co/casawolice/small100-onnx
- llama.kt : Apache-2.0 — https://github.com/tensai-app/llama.kt
- Vosk, Tesseract, ML Kit et les dépendances natives conservent leurs licences et attributions respectives.
