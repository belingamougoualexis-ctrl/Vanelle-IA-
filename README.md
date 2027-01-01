# JARVIS GLASSES

Companion Android + firmware ESP-IDF pour des lunettes intelligentes construites autour d'un ESP32-S3-CAM et d'un capteur OV3660.

## Architecture choisie

- **Lunettes :** ESP32-S3-CAM + caméra OV3660.
- **Téléphone Android :** interface de configuration, affichage caméra, commandes vocales et futur moteur IA local.
- **Liaison image/commande :** Wi-Fi local entre le téléphone et le point d'accès des lunettes.
- **Audio :** haut-parleur Bluetooth déjà associé au téléphone ; l'application laisse Android gérer la sortie audio.
- **Pas de Raspberry Pi.** Le téléphone est le calculateur principal.

## Déjà présent dans ce dépôt

- Application Android native Kotlin : connexion, vérification d'état, capture JPEG, aperçu et commandes vocales de base en français.
- Firmware ESP-IDF : point d'accès Wi-Fi protégé, serveur HTTP local, endpoints \`/health\` et \`/capture\`, pilote caméra ESP32.
- Configuration des broches caméra pour éviter d'utiliser un brochage supposé.
- Workflow GitHub Actions pour lancer une compilation Android.

## Ce qui reste à intégrer

Cette livraison est une base technique fonctionnelle, pas encore la version finale JARVIS. Elle ne contient pas encore de poids de modèles IA, de LLM local, de détection d'objets, d'OCR, de traduction hors ligne, ni de reconnaissance vocale hors ligne garantie. La reconnaissance vocale actuelle utilise le service Android installé, qui peut nécessiter Internet selon le fournisseur.

Pour le budget demandé, les futurs modèles devront être quantifiés et leur taille installée cumulée restera sous **4 Go**. Les fichiers de modèles sont exclus du dépôt.

## Construire l'application Android

1. Installer Android Studio, JDK 17 et Android SDK Platform 35.
2. Ouvrir le dossier \`android/\` dans Android Studio.
3. Laisser Gradle synchroniser puis lancer la configuration \`app\`.
4. Sur le téléphone, rejoindre le Wi-Fi \`JARVIS-GLASSES\` émis par l'ESP32, puis utiliser l'adresse \`192.168.4.1\`.

CI : GitHub Actions exécute \`gradle :app:assembleDebug\` avec Gradle 8.9 et JDK 17.

## Construire le firmware

Utiliser ESP-IDF 5.3 ou plus récent, cible ESP32-S3 :

\`\`\`bash
cd firmware
idf.py set-target esp32s3
idf.py menuconfig
idf.py build
idf.py -p PORT flash monitor
\`\`\`

Dans \`menuconfig\`, saisir le brochage réel de la carte pour XCLK, SIOD/SIOC, D0-D7, VSYNC, HREF et PCLK. Les broches optionnelles PWDN et RESET peuvent rester à -1 si elles ne sont pas reliées. Remplacer impérativement le mot de passe Wi-Fi par défaut avant flash.

La prise en charge logicielle du capteur OV3660 ne détermine pas le câblage physique du module. Ne pas flasher avant d'avoir confirmé le brochage de la carte et l'alimentation/PSRAM.

## Sécurité et limites

- Le serveur HTTP est conçu pour le réseau local protégé des lunettes ; ne pas l'exposer à Internet.
- Le prototype n'implémente pas encore l'appairage cryptographique ni l'authentification applicative.
- La caméra reste inactive tant que les GPIO obligatoires n'ont pas été configurés.
- Aucun résultat de compilation matérielle ou de test sur les lunettes réelles n'est revendiqué dans cette livraison.
