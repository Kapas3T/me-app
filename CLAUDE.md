# Me — app Android bien-être

- Kotlin + Jetpack Compose, un seul module `:app`, package `dev.me.app`. UI et textes en français.
- AGP 9 : Kotlin est intégré à AGP — ne pas ajouter le plugin `org.jetbrains.kotlin.android`.
- compileSdk 37.2 (exigé par Compose/core récents) via `compileSdk { version = release(37) { minorApiLevel = 2 } }`.
- Pas de DI : les ViewModels récupèrent `MeApp.database` via leur `Factory`.
- Toute modif d'entité Room → incrémenter `version` dans `AppDatabase` et écrire une migration (schémas exportés dans `app/schemas`).
- Logique pure dans `domain/` avec tests JUnit dans `app/src/test`.
- Vérifier : `./gradlew assembleDebug testDebugUnitTest` (JDK dans `~/.local/jdk`, SDK dans `~/Android/Sdk`).
- Écran Tâches = pile LIFO (`TaskDao.observeStack`, sommet = plus récent). Points 1..10 (`domain/Points.kt`).
- LLM : client HTTP minimal (`data/PointsEstimator.kt`, API compatible OpenAI), config dans DataStore (`data/Settings.kt`). Ne jamais committer de clé.
- Dev sur appareil : `scripts/dev.sh` (rebuild + install + relance auto), `scripts/emulator.sh` (AVD Me_Pixel).
- Style « Duolingo-like » : utiliser les composants de `ui/components/Duo.kt` (DuoButton, DuoCard, DuoToggle, DuoTextField, DuoCheck) et les couleurs `Duo.*` de `ui/theme/Theme.kt` plutôt que les composants Material (pas de ripple, boutons en relief, police Nunito). Ne pas reprendre de logo/mascotte/police de la marque Duolingo.
- Tâches dépilées : restent affichées grisées sous la pile (`TaskDao.observeDone`).
