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
crée à `no`) : on tape directement dans les champs. Le clavier virtuel d'Android peut encore s'afficher ;
la touche Retour le ferme.

Si l'émulateur se ferme avec « X connection to :0 broken », c'est l'affichage WSLg qui a été coupé
(fenêtre fermée, mise en veille) : relance simplement `scripts/emulator.sh`. Juste après le démarrage,
« System UI isn't responding » peut apparaître : appuie sur *Wait*, ce n'est pas l'app.

#### Arrêter l'émulateur sans perdre l'app

L'AVD démarre toujours à froid (pas de snapshot). Ce que le système invité n'a pas encore écrit sur disque est
perdu s'il est tué brutalement : un `adb emu kill` une minute après `adb install -r` a déjà fait disparaître
l'app (paquet enregistré mais dossier `/data/app/…` absent, `pm path dev.me.app` vide). Les données avaient
survécu et `adb install -r` a tout rétabli.

```bash
adb shell sync          # toujours avant un arrêt
adb shell reboot -p     # éteindre proprement (adb reboot pour redémarrer)
```

Ne jamais utiliser `adb emu kill` juste après une installation.

### Piloter l'app depuis le terminal

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n dev.me.app/.MainActivity
adb shell am force-stop dev.me.app
adb exec-out screencap -p > capture.png
adb shell uiautomator dump /sdcard/ui.xml && adb shell cat /sdcard/ui.xml   # trouver un bouton et ses bornes
adb shell input tap 454 2247
adb shell input text "mot%sun"                                               # %s = espace
```

- Écran du Pixel 7 : 1080 × 2400. Centres des onglets de la barre du bas (y ≈ 2247) : Tâches 111, Projets 283,
  Aujourd'hui 454, Journal 626, Stats 797, Réglages 969.
- `input text` passe par Gboard, qui corrige les mots (« Belle journee » devient « Bullet journey ») : préférer
  des mots simples.

### Tester sans toucher à ses propres données

Si l'émulateur sert aussi au quotidien, sauvegarder ses données avant de les remplacer par des données de
test, puis les restaurer :

```bash
# 1. Sauvegarde (dans le dossier de l'app)
adb shell am force-stop dev.me.app
adb shell "run-as dev.me.app sh -c 'mkdir backup-test && cp -a databases files backup-test/'"

# 2. Base vide : lancer l'app une fois (Room recrée la base), l'arrêter, puis injecter les données de test
adb shell "run-as dev.me.app sh -c 'rm -f databases/* files/datastore/*'"

# 3. Restauration
adb shell am force-stop dev.me.app
adb shell "run-as dev.me.app sh -c 'rm -f databases/* files/datastore/* files/journal/* \
  && cp -a backup-test/databases/. databases/ && cp -a backup-test/files/. files/ && rm -rf backup-test'"
adb shell sync
```

Une copie de secours sur le PC est possible (`adb exec-out run-as dev.me.app tar -C backup-test -cf - . >
backup.tar`) : elle contient le journal et la clé API, à supprimer une fois la restauration vérifiée.

### Tester les rappels du journal

Activer les rappels dans Réglages (avec le mode développeur, **Tester** envoie un rappel tout de suite, ton
suivant à chaque appui). Pour voir les vraies alarmes se déclencher, avancer l'horloge de l'émulateur juste
avant un rappel (le changement d'heure replanifie l'alarme) :

```bash
adb root && adb shell settings put global auto_time 0
adb shell date 122019592026.50                      # MMDDhhmmYYYY.ss : 20 déc. 2026, 19:59:50
adb shell dumpsys alarm | grep -A1 'walarm\*:dev.me.app' # prochaine alarme (origWhen)
adb shell dumpsys notification --noredact | grep -E 'android.title=|reminder_kind'
adb shell settings put global auto_time 1           # à la fin : heure automatique
```

- Un `am force-stop` efface les alarmes et bloque les événements système (changement d'heure, redémarrage)
  jusqu'au prochain lancement de l'app : la relancer avant de tester.
- Après un redémarrage, `BOOT_COMPLETED` peut arriver une minute après la fin du démarrage.
- L'autorisation des notifications accordée pendant un test se retire avec
  `adb shell pm revoke dev.me.app android.permission.POST_NOTIFICATIONS` puis
  `adb shell pm clear-permission-flags dev.me.app android.permission.POST_NOTIFICATIONS user-set user-fixed`.

### Captures de la documentation

Les images de `docs/images/` (1080 × 2400) sont prises sur l'émulateur avec des données fictives, injectées
selon la procédure ci-dessus. Barre d'état propre (9:30, batterie pleine, Wi-Fi) avec le mode démo :

```bash
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0930
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e fully true -e mobile hide
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell cmd uimode night yes     # thème sombre (réglage Thème = Système) ; « no » pour revenir
adb shell am broadcast -a com.android.systemui.demo -e command exit
```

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
- **Documentation** : mettre à jour `docs/`, `README.md` et `CLAUDE.md` avec chaque fonctionnalité.
- **Commits** : message en français à l'indicatif, du type « Ajoute … », « Corrige … », « Garde … », corps
  facultatif. Lancer `./gradlew assembleDebug testDebugUnitTest` avant.
- **Fichiers locaux** : `handoff.md` (notes de passation entre sessions) n'est pas versionné (`.gitignore`).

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

- Arrêter l'app (`am force-stop`) avant d'écrire dans la base : Room ne voit pas les écritures extérieures.
- Les jours sont des `epochDay` (`LocalDate.toEpochDay()`) ; les instants (`createdAt`, `doneAt`) sont en
  millisecondes, convertis en jour local. Pour placer un instant à midi d'un jour donné :
  `(epochDay × 86400 + 43200) × 1000`. Repère : le 18 décembre 2026 = epochDay 20805.
- Ne pas afficher le contenu du DataStore (`files/datastore/settings.preferences_pb`) : il contient la clé API.
