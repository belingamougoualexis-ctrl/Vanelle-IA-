# Vanilla AI — application compagnon de JARVIS GLASSES

Vanilla AI est l’application Android qui sert à configurer et accompagner les lunettes connectées. Le téléphone n’est pas l’assistant : les fonctions caméra, microphone, haut-parleur et intelligence artificielle sont destinées au matériel des lunettes.

## Interface compagnon

- Modèle de lunettes 3D interactif intégré via SceneView/Filament, avec rotation et zoom tactiles.
- Modèle GLB CC0 Round Glasses de Grab3D (environ 1 Mo, 9 196 triangles et textures PBR 2K) ; chargé depuis le point de téléchargement public, donc une connexion Internet est requise pour l’afficher.
- Rendu adaptatif Compose : l’interface utilise les unités dp et s’adapte aux densités/résolutions Android. « 4K » décrit la qualité des ressources/rendu, pas une résolution forcée sur chaque écran.

- Interface Android native Kotlin + Jetpack Compose.
- Design clair et chaleureux : ivoire, beige, terracotta et vert sauge, cartes arrondies et ombres douces.
- Trois espaces simples : Accueil, Lunettes et Réglages.
- Ouverture des paramètres Bluetooth Android pour associer les lunettes.
- Préférences de langue, voix, traduction et assistant conservées localement sur le téléphone.
- Aucune commande de prise de photo, d’enregistrement micro ou de conversation IA depuis le téléphone dans l’interface compagnon.
- Les permissions caméra et microphone ne sont pas demandées par l’application.

## Limite Bluetooth à résoudre

Le dépôt ne contient pas encore la documentation du protocole Bluetooth Low Energy (BLE/GATT) ou du protocole propriétaire des lunettes. À ce stade, l’application peut guider l’utilisateur vers l’association Bluetooth Android et enregistrer ses préférences localement. Elle ne prétend pas lire l’état de batterie, détecter une connexion active ni transmettre les réglages aux lunettes tant que le service et les caractéristiques Bluetooth correspondants ne sont pas connus et implémentés.

Pour finaliser la synchronisation, il faudra le nom du service GATT, les UUID des caractéristiques et le format des messages du firmware des lunettes, ou le SDK/protocole du fabricant.

## Code IA et modèles

Le dépôt conserve les moteurs locaux et les scripts d’empaquetage des modèles issus des étapes précédentes. Ils ne sont plus exposés par l’interface compagnon du téléphone. Leur emplacement d’exécution cible devra être confirmé dans l’architecture logicielle des lunettes (par exemple Raspberry Pi), puis les modèles et dépendances Android inutilisés pourront être retirés du paquet compagnon afin d’en réduire fortement la taille.

## Compilation

- Android API 29+ (Android 10+).
- Kotlin, Jetpack Compose et Material 3.
- Cible native historique arm64-v8a et sous-module llama.kt conservés dans cette branche.
- La compilation CI doit être validée après chaque changement. Une compilation réussie ne remplace pas un test Bluetooth sur les lunettes physiques.
