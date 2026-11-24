# Développement

## Environnement (WSL, sans sudo)

Le projet a été mis en place sous WSL2 (Ubuntu), avec tout installé dans le dossier utilisateur.

| Outil | Emplacement |
|---|---|
| JDK 17 (Temurin) | `~/.local/jdk` |
| Android SDK | `~/Android/Sdk` : cmdline-tools, platform-tools, plateforme 37.2, build-tools 36, émulateur |
| Gradle | via le wrapper `./gradlew` (9.9) |

Variables à ajouter dans `~/.bashrc` :

```bash
export JAVA_HOME="$HOME/.local/jdk"
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
```

Installer les paquets du SDK :

```bash
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
```

Le fichier `local.properties` (non versionné) contient `sdk.dir=/home/<toi>/Android/Sdk`.

## Commandes

```bash
./gradlew assembleDebug                      # APK de debug
./gradlew testDebugUnitTest                  # tests unitaires (domain/)
./gradlew assembleDebug testDebugUnitTest    # vérification complète avant commit
./gradlew installDebug                       # installation sur l'appareil adb connecté
```

## Voir l'app tourner

Les scripts de `scripts/` chargent eux-mêmes les variables d'environnement (`scripts/env.sh`).

### Boucle de dev : `scripts/dev.sh`

Surveille `app/src`, recompile, réinstalle et relance l'app à chaque sauvegarde (environ 5 à 15 s), sur
l'appareil adb connecté (émulateur ou téléphone).

### Émulateur dans WSL

Une seule fois :

```bash
sudo usermod -aG kvm $USER                 # accès à l'accélération KVM, puis `wsl --shutdown` côté Windows
sudo apt install -y libxkbfile1 libsm6 libice6
sdkmanager "emulator" "system-images;android-36;google_apis;x86_64"
avdmanager create avd -n Me_Pixel -k "system-images;android-36;google_apis;x86_64" -d pixel_7
```

Puis :

```bash
scripts/emulator.sh &    # fenêtre WSLg
scripts/dev.sh
```

Le script active le clavier du PC dans l'AVD (`hw.keyboard = yes` dans son `config.ini`, que `avdmanager`
crée à `no`) : on tape directement dans les champs, et le clavier virtuel d'Android ne s'affiche plus.

Si l'émulateur se ferme avec « X connection to :0 broken », c'est l'affichage WSLg qui a été coupé
(fenêtre fermée, mise en veille) : relance simplement `scripts/emulator.sh`.

### Sur un téléphone (Wi-Fi)

1. Active les Options développeur (7 appuis sur « Numéro de build »).
2. Options développeur → **Débogage sans fil** → « Associer l'appareil avec un code ».
3. Dans le terminal :
   ```bash
   adb pair 192.168.x.x:PORT_ASSOCIATION
   adb connect 192.168.x.x:PORT_PRINCIPAL
   scripts/dev.sh
   ```

Pour du vrai *hot reload* (Live Edit) et les `@Preview`, il faut Android Studio.

## Conventions

- **AGP 9** : Kotlin est intégré à AGP ; ne pas ajouter le plugin `org.jetbrains.kotlin.android`.
- **compileSdk 37.2**, exigé par les versions récentes de Compose et de core :
  `compileSdk { version = release(37) { minorApiLevel = 2 } }`.
- Versions des dépendances centralisées dans `gradle/libs.versions.toml`.
- **UI** : utiliser les composants `ui/components/Duo.kt` et les couleurs `Duo.*` plutôt que Material.
  Ne pas reprendre de logo, de mascotte ni de police d'une marque existante.
- **Logique métier** dans `domain/`, avec un test JUnit dans `app/src/test`.
- **ViewModels** : un `Factory` par écran, dépendances prises sur `MeApp`.
- **Textes** en français.

## Modifier la base de données

1. Modifier l'entité dans `data/Entities.kt`. Une nouvelle colonne non nulle doit avoir
   `@ColumnInfo(defaultValue = …)`.
2. Incrémenter `version` dans `AppDatabase`.
3. Ajouter `AutoMigration(from = N, to = N + 1)` ; pour une suppression ou un renommage, une
   `AutoMigrationSpec` (`@DeleteColumn`, `@RenameColumn`…).
4. Compiler : le schéma `app/schemas/…/N+1.json` est généré. **Le versionner.**
5. Installer sur un appareil qui a des données de la version précédente pour vérifier la migration.

## Secrets

La clé API du LLM est saisie dans l'app et stockée dans le DataStore du téléphone. Elle n'apparaît ni dans le
code ni dans le dépôt : ne jamais en committer une.

## Inspecter la base sur l'émulateur

L'app de debug est lisible avec `run-as` :

```bash
adb shell "run-as dev.me.app sqlite3 databases/me.db 'SELECT id, title, points, doneAt, stackOrder FROM tasks;'"
```
