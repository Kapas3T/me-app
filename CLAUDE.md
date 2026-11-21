# Me — app Android bien-être

- Kotlin + Jetpack Compose, un seul module `:app`, package `dev.me.app`. UI et textes en français.
- AGP 9 : Kotlin est intégré à AGP — ne pas ajouter le plugin `org.jetbrains.kotlin.android`.
- compileSdk 37.2 (exigé par Compose/core récents) via `compileSdk { version = release(37) { minorApiLevel = 2 } }`.
- Pas de DI : les ViewModels récupèrent `MeApp.database` via leur `Factory`.
- Toute modif d'entité Room → incrémenter `version` dans `AppDatabase` et écrire une migration (schémas exportés dans `app/schemas`).
- Logique pure dans `domain/` avec tests JUnit dans `app/src/test`.
- Vérifier : `./gradlew assembleDebug testDebugUnitTest` (JDK dans `~/.local/jdk`, SDK dans `~/Android/Sdk`).
