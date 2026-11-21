# Me — bien-être & développement de soi

Application Android native (Kotlin + Jetpack Compose + Material 3), données 100 % locales (Room).

## Fonctionnalités (v0.1)

| Onglet | Contenu |
|---|---|
| **Aujourd'hui** | Check-in d'humeur (1–5), intention du jour, gratitude |
| **Habitudes** | Habitudes quotidiennes à cocher, avec série de jours consécutifs 🔥 |
| **Respirer** | Respiration guidée animée : cohérence cardiaque 5-5, carrée 4-4-4-4, 4-7-8 |
| **Journal** | Historique des check-ins |

## Stack

- AGP 9.5 / Gradle 9.9 / Kotlin 2.4 (Kotlin intégré à AGP)
- compileSdk 37.2, targetSdk 36, minSdk 26 (Android 8+)
- Compose BOM 2026.11, Navigation Compose, Room 2.8 (KSP)
- Versions centralisées dans `gradle/libs.versions.toml`

## Structure

```
app/src/main/java/dev/me/app/
├── MeApp.kt, MainActivity.kt
├── data/      entités Room, DAO, base
├── domain/    logique métier pure (testée : calcul des séries)
└── ui/        un dossier par écran (écran + ViewModel), thème, navigation
```

## Environnement (WSL)

Installé sans sudo dans le home :
- JDK 17 Temurin → `~/.local/jdk`
- Android SDK → `~/Android/Sdk` (cmdline-tools, platform-tools, platform 37.2, build-tools 36)
- Variables `JAVA_HOME`, `ANDROID_HOME`, `PATH` ajoutées à `~/.bashrc`

## Commandes

```bash
./gradlew assembleDebug        # APK : app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests unitaires
./gradlew installDebug         # installe sur l'appareil connecté (adb)
```

## Lancer sur un téléphone depuis WSL

L'émulateur Android ne tourne pas bien dans WSL2. Options :

1. **Téléphone en débogage sans fil** (le plus simple) : Options développeur → Débogage sans fil → « Associer avec un code », puis
   `adb pair <ip>:<port>` et `adb connect <ip>:<port>`, puis `./gradlew installDebug`.
2. **Android Studio côté Windows** : ouvrir le dossier `\\wsl$\<distro>\home\vdiseren\dev\me` et utiliser son émulateur.
3. Copier l'APK sur le téléphone et l'installer à la main.

## Pistes suivantes

- Rappels quotidiens (notifications WorkManager) pour le check-in
- Graphique d'humeur sur 30 jours
- Note libre / journal plus riche, édition des jours passés
- Export/sauvegarde des données, verrouillage biométrique
- Contenu de développement personnel (défis hebdo, citations, objectifs)
