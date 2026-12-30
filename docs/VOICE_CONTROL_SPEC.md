# Vanilla AI — spécification du contrôle vocal des JARVIS GLASSES

## Objectif

Toutes les fonctions utilisateur doivent pouvoir être demandées à la voix, sans toucher au téléphone. Le Raspberry Pi 5 est l'hôte du microphone, de la détection du mot d'activation, de la reconnaissance vocale, du gestionnaire d'intentions et de la synthèse vocale. L'application Android reste un compagnon de configuration et de diagnostic.

**État actuel :** cette spécification décrit le contrat cible. Le dépôt Android ne contient pas encore le firmware/runtime complet des lunettes, le protocole BLE/GATT du matériel ni les modèles audio finalisés. Aucune commande vocale n'est donc déclarée opérationnelle tant que le runtime sur le Pi et les échanges avec les lunettes ne sont pas intégrés et testés.

## Parcours vocal

1. Le microphone des lunettes écoute localement un détecteur de mot-clé léger.
2. Après le mot d'activation configurable (mot par défaut proposé : « Vanilla »), le système émet un bref signal sonore et ouvre une fenêtre d'écoute.
3. La reconnaissance vocale convertit la phrase en texte sur le Pi, si le modèle choisi le permet.
4. Un gestionnaire d'intentions local classe la demande dans une liste blanche de commandes connues.
5. Le contrôleur vérifie les préconditions matérielles et les autorisations, puis exécute l'action.
6. La synthèse vocale répond dans la langue sélectionnée : confirmation, résultat ou explication claire si la fonction est indisponible.
7. L'écoute de commande se referme automatiquement après la réponse ou un délai d'inactivité.

Le détecteur de mot-clé est distinct du moteur de reconnaissance vocale : Vosk peut servir à reconnaître les phrases après activation, mais ne doit pas être présenté comme un détecteur de mot-clé dédié.

## Commandes vocales prévues

Les exemples ci-dessous sont des formulations naturelles, pas des commandes déjà fonctionnelles.

### Assistant et conversation
- « Vanilla, écoute-moi » / « Arrête d'écouter ».
- « Réponds-moi en français / anglais / espagnol ».
- « Parle plus lentement » / « Parle plus vite ».
- « Répète » / « Résume ».
- « Active l'assistant » / « Désactive l'assistant ».

### Traduction
- « Active la traduction » / « Désactive la traduction ».
- « Traduis en anglais » (ou toute langue prise en charge).
- « Détecte automatiquement la langue ».
- « Arrête la traduction ».
- « Répète la traduction ».

### Voix et audio
- « Active les réponses vocales » / « Réponds uniquement par texte si un écran compatible existe ».
- « Augmente le volume » / « Baisse le volume ».
- « Mets le volume à 40 pour cent ».
- « Parle avec la voix [nom disponible] ».
- « Règle la vitesse de parole à normale ».

### Vision et lecture
- « Décris ce que tu vois ».
- « Lis ce texte ».
- « Lis le panneau / le document devant moi ».
- « Prends une photo » uniquement si la caméra est installée, autorisée et si un signal clair indique la capture.
- « Arrête l'analyse ».

### Paramètres et état du matériel
- « Quel est le niveau de batterie ? »
- « Quel est l'état de la connexion ? »
- « Active le mode discret ».
- « Désactive le mode discret ».
- « Quels réglages sont actifs ? »
- « Aide : quelles commandes puis-je utiliser ? »

Une commande doit toujours produire une réponse honnête. Si un capteur, un modèle, un service ou une connexion manque, le système doit le dire et ne jamais inventer un résultat.

## Paramètres configurables

Le runtime doit exposer une configuration versionnée, synchronisable depuis l'application compagnon quand le protocole du matériel sera défini :

- `voice_control_enabled` : activation du contrôle vocal.
- `wake_phrase` : mot ou expression d'activation.
- `spoken_responses_enabled` : réponses audio activées.
- `preferred_language` : langue de dialogue et de réponse.
- `translation_enabled` : traduction autorisée.
- `translation_target_language` : langue cible.
- `auto_language_detection` : détection automatique.
- `speech_rate` : vitesse de parole dans une plage validée.
- `voice_id` : identifiant d'une voix réellement installée.
- `volume_percent` : volume audio (0–100), limité par le matériel.
- `assistant_enabled` : assistant autorisé.
- `vision_enabled` : fonctions de vision autorisées.
- `read_aloud_enabled` : lecture à voix haute autorisée.
- `privacy_mode` : désactive l'écoute de veille et les traitements non nécessaires.

Les choix faits dans Android doivent être enregistrés localement jusqu'à ce qu'une liaison authentifiée et le protocole BLE/GATT soient disponibles. L'application ne doit pas afficher « synchronisé » avant un accusé de réception réel du Pi.

## Sécurité, confidentialité et fiabilité

- Le mot d'activation est détecté localement ; ne pas envoyer l'audio ambiant vers un service distant en veille.
- Ajouter un signal sonore ou vocal lorsque la fenêtre de commande commence et se termine.
- Prévoir une commande vocale immédiate pour arrêter l'écoute.
- Ne conserver aucun enregistrement audio par défaut. Si une journalisation de diagnostic est ajoutée, elle doit être désactivée par défaut et soumise à consentement explicite.
- Exiger une confirmation vocale pour les actions sensibles, destructives, coûteuses ou partageant des données.
- Ne pas confirmer une action avant son exécution et son accusé de réception matériel.
- Limiter les commandes à une liste blanche d'intentions et valider les paramètres (langue, volume, voix, etc.).
- En cas de mauvaise compréhension, demander de répéter plutôt que deviner.
- Prévoir un mode de fonctionnement sans réseau pour les commandes locales et les fonctions disposant de modèles embarqués.

## Architecture logicielle cible sur le Pi

```
Microphone
  -> Détection locale du mot d'activation
  -> Capture de la phrase
  -> Reconnaissance vocale (ASR)
  -> Normalisation / détection de langue
  -> Gestionnaire d'intentions à liste blanche
  -> Vérification des permissions et préconditions
  -> Services (assistant, traduction, vision, lecture, paramètres)
  -> Synthèse vocale (TTS)
  -> Haut-parleur des lunettes
```

Chaque service expose une interface claire et retourne un résultat structuré (succès, erreur, état, message à prononcer). Le gestionnaire vocal ne doit pas appeler directement des commandes système arbitraires.

## Conditions nécessaires avant activation réelle

1. Identifier précisément le microphone et le haut-parleur accessibles au Raspberry Pi.
2. Intégrer et tester le détecteur de mot d'activation et les modèles ASR/TTS sur le Pi 5 4 Go.
3. Définir le protocole de communication Pi ↔ lunettes et Android ↔ Pi (BLE/GATT ou autre transport).
4. Relier chaque intention à un service réellement présent (traduction, vision, lecture, assistant).
5. Tester le bruit ambiant, les faux déclenchements, les accents, les langues, la latence, l'autonomie et les cas d'erreur.

## Critères d'acceptation

- L'utilisateur peut activer l'assistant et modifier les paramètres pris en charge à la voix.
- Les changements sont appliqués par le runtime et confirmés par une réponse vocale après succès.
- Une commande non prise en charge est expliquée clairement.
- Le mode confidentialité arrête effectivement l'écoute de veille.
- Aucun état de batterie, caméra, microphone ou connexion n'est simulé.
- Les réglages Android ne sont marqués synchronisés qu'après confirmation du matériel.
