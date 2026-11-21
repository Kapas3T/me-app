# Me — app Android bien-être

- Kotlin + Jetpack Compose, un seul module `:app`, package `dev.me.app`. UI et textes en français.
- AGP 9 : Kotlin est intégré à AGP — ne pas ajouter le plugin `org.jetbrains.kotlin.android`.
- compileSdk 37.2 (exigé par Compose/core récents) via `compileSdk { version = release(37) { minorApiLevel = 2 } }`.
- Pas de DI : les ViewModels récupèrent `MeApp.database` via leur `Factory`.
- Toute modif d'entité Room → incrémenter `version` dans `AppDatabase` et écrire une migration (schémas exportés dans `app/schemas`).
- Logique pure dans `domain/` avec tests JUnit dans `app/src/test`.
- Vérifier : `./gradlew assembleDebug testDebugUnitTest` (JDK dans `~/.local/jdk`, SDK dans `~/Android/Sdk`).
- Écran Tâches = pile (`TaskDao.observeStack`, triée par `Task.stackOrder` décroissant ; une nouvelle tâche prend max+1 donc se pose au sommet). Réordonnable par appui long + glisser (bibliothèque `sh.calvin.reorderable`, `TaskDao.reorderStack`). Points 1..10 (`domain/Points.kt`).
- LLM : client HTTP minimal (`data/PointsEstimator.kt`, API compatible OpenAI), config dans DataStore (`data/Settings.kt`). Ne jamais committer de clé.
- Dev sur appareil : `scripts/dev.sh` (rebuild + install + relance auto), `scripts/emulator.sh` (AVD Me_Pixel).
- Style « Duolingo-like » : utiliser les composants de `ui/components/Duo.kt` (DuoButton, DuoCard, DuoToggle, DuoTextField, DuoCheck) et les couleurs `Duo.*` de `ui/theme/Theme.kt` plutôt que les composants Material (pas de ripple, boutons en relief, police Nunito). Ne pas reprendre de logo/mascotte/police de la marque Duolingo.
- Tâches dépilées : restent affichées grisées sous la pile (`TaskDao.observeDone`).
- Projets : `Project` (nom + couleur ARGB) ; une tâche dépilée y est archivée via `Task.projectId` (FK SET NULL). Sur l'écran Tâches, glisser une tâche terminée à gauche = la supprimer (ses points quittent le score), à droite = archiver (elle quitte « Terminées » après une courte animation aux couleurs du projet).
- Graphique de projet = cumul quotidien des points (`domain/Progress.kt`), Canvas maison dans `ui/projects/ProgressChart.kt` (une série, pas de légende, sélection au doigt).
- Suppression définitive (`TaskDao.delete`) = les points quittent le score : pour toute tâche (pile, terminées, archivées).
- Réglages (`ui/settings`, dernier onglet de la barre du bas) : thème, points par défaut, vibrations, texte du bouton Dépiler (`AppPrefs`), IA (`LlmConfig`) avec bouton Tester. Tout est dans le DataStore `settings` (`data/Settings.kt`).
- Mode développeur (7 appuis sur la version dans Réglages, `AppPrefs.devMode`) : score modifiable via `AppPrefs.scoreAdjustment` (écart ajouté à la somme réelle), points des tâches sans plafond en saisie manuelle, bouton 🎲 dans l'en-tête de la pile qui empile des tâches aléatoires (`domain/RandomTasks.kt`, sans appel au LLM).
- Documentation utilisateur et technique dans `docs/` (guide-utilisation, architecture, developpement) : la mettre à jour avec chaque fonctionnalité.
