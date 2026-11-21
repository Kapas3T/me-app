# Me — bien-être & développement de soi

Application Android native (Kotlin + Jetpack Compose + Material 3), données 100 % locales (Room).

## Fonctionnalités (v0.1)

| Onglet | Contenu |
|---|---|
| **Tâches** | Une pile (LIFO) : on empile ses tâches, on dépile celle du sommet une fois faite, et on peut réordonner la pile par appui long + glisser. Chaque tâche vaut 1–10 points, fixés à la main ou estimés par un LLM ✨. Les tâches terminées restent visibles, grisées : glisser à gauche pour supprimer (retire ses points), à droite pour archiver dans un projet |
| **Projets** | Créer / modifier / supprimer des projets (nom + couleur). Chaque projet affiche la courbe cumulée des points validés et ses tâches archivées (glisser à gauche pour en supprimer une, ce qui retire ses points) |
| **Aujourd'hui** | Page d'accueil du quotidien : check-in d'humeur (1–5), habitudes à cocher avec série de jours consécutifs 🔥, intention du jour, gratitude |
| **Journal** | Historique des check-ins |
| **Réglages** | Thème (système/clair/sombre), mode de points par défaut, vibrations, texte du bouton « Dépiler », configuration de l'IA avec test. 7 appuis sur la version activent le mode développeur (score modifiable, points sans plafond, bouton 🎲 qui empile 5 tâches aléatoires) |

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

## Estimation automatique des points (LLM)

N'importe quelle API compatible OpenAI (`POST {url}/chat/completions`). Par défaut **Groq** (offre gratuite, sans carte) :
1. Crée une clé sur https://console.groq.com/keys
2. Dans l'app : ⚙️ Réglages → Estimation IA → colle la clé → Tester → Enregistrer.

La clé est stockée uniquement sur le téléphone (DataStore), jamais dans le code.
Modèle et URL sont modifiables dans les réglages (ex. Gemini : `https://generativelanguage.googleapis.com/v1beta/openai`).

## Voir l'app tourner

### A. Émulateur dans WSL (fenêtre WSLg)

Une seule fois : `sudo usermod -aG kvm $USER`, puis dans PowerShell `wsl --shutdown` et rouvre le terminal.

```bash
scripts/emulator.sh &     # démarre l'AVD « Me_Pixel » (Android 16)
scripts/dev.sh            # recompile + réinstalle + relance à chaque sauvegarde
```

### B. Directement sur ton téléphone (Wi-Fi, même réseau)

1. Téléphone : Paramètres → À propos → appuie 7× sur « Numéro de build » pour activer les Options développeur.
2. Options développeur → **Débogage sans fil** → activer → « Associer l'appareil avec un code ».
3. Dans le terminal :
   ```bash
   adb pair 192.168.x.x:PORT_ASSOCIATION     # saisir le code à 6 chiffres
   adb connect 192.168.x.x:PORT_PRINCIPAL    # le port affiché sur l'écran « Débogage sans fil »
   scripts/dev.sh
   ```

`scripts/dev.sh` donne un cycle « sauvegarde → app relancée » d'environ 5–15 s.
Pour du vrai *hot reload* (modifs Compose visibles sans relancer, et `@Preview` dans l'éditeur), il faut
**Android Studio** et sa fonction *Live Edit*, sur le même appareil adb.

## Pistes suivantes

- Historique des tâches dépilées et graphique des points
- Rappels quotidiens (notifications WorkManager) pour le check-in
- Graphique d'humeur sur 30 jours
- Note libre / journal plus riche, édition des jours passés
- Export/sauvegarde des données, verrouillage biométrique
- Contenu de développement personnel (défis hebdo, citations, objectifs)
