# Architecture

Application à module unique (`:app`, package `dev.me.app`), écrite en Kotlin avec Jetpack Compose.
L'interface et les textes sont en français.

## Organisation du code

```
app/src/main/java/dev/me/app/
├── MeApp.kt              Application : instancie la base, les réglages, l'estimateur et les rappels (pas de DI)
├── MainActivity.kt       Lit le thème choisi, applique MeTheme et les barres système ; appui sur un rappel → Aujourd'hui
├── data/                 Persistance et accès réseau
│   ├── Entities.kt       Entités Room
│   ├── Daos.kt           DAO Room
│   ├── AppDatabase.kt    Base Room et migrations automatiques
│   ├── Settings.kt       Réglages (DataStore) : AppPrefs, LlmConfig
│   ├── JournalPhotos.kt  Fichiers des photos du journal : import réduit et redressé, décodage
│   └── PointsEstimator.kt Client HTTP minimal pour l'estimation des points par LLM
├── reminders/            Rappels du journal (notifications)
│   ├── JournalReminders.kt Alarme du prochain rappel, envoi et retrait des notifications
│   └── ReminderReceiver.kt Alarme, redémarrage, mise à jour, changement d'heure
├── domain/               Logique pure, sans dépendance Android, couverte par des tests JUnit
│   ├── Points.kt         Échelle de points, prompt et lecture de la réponse du LLM
│   ├── Progress.kt       Cumul quotidien des points (courbe des projets)
│   ├── Streaks.kt        Séries de jours consécutifs des habitudes
│   ├── Images.kt         Tailles et rotation EXIF des photos du journal
│   ├── JournalTree.kt    Rangement du journal par année, mois, semaine, jour
│   ├── JournalField.kt   Champs du journal qu'on choisit de remplir
│   ├── JournalStreak.kt  Journée complète, date de complétion, série 🔥 du journal et série à sauver
│   ├── Reminders.kt      Heures et ton des rappels, prochain rappel, messages
│   ├── Stats.kt          Périodes et chiffres des anneaux de la page Stats
│   └── RandomTasks.kt    Tâches aléatoires du mode développeur
└── ui/
    ├── MeNavHost.kt      Navigation : pager des onglets, page projet, barre d'onglets
    ├── Mood.kt           Échelle d'humeur et MoodPicker (Aujourd'hui, Journal)
    ├── components/       Design system (Duo.kt), balayage (Swipe.kt), champ autosauvegardé (AutoSavedTextField.kt)
    ├── theme/            Couleurs, typographie Nunito, MeTheme
    ├── tasks/            Pile
    ├── projects/         Liste, détail, dialogues, courbe d'avancement
    ├── today/            Page du jour : série 🔥, rattrapage d'hier (réutilise DayEditor et JournalViewModel)
    ├── habits/           Section habitudes (intégrée à Aujourd'hui)
    ├── journal/          Historique repliable, mode édition (textes, photos), choix des champs
    ├── stats/            Anneaux (ActivityRings.kt) et page Stats
    └── settings/         Réglages, section des rappels (RemindersSection.kt)
```

### Couches

- **UI** : chaque écran est un fichier qui contient son `ViewModel` et ses composables.
- **ViewModel** : expose des `StateFlow` construits à partir des `Flow` Room et DataStore (`stateIn`),
  et lance les écritures dans `viewModelScope`.
- **Injection** : pas de framework. Chaque ViewModel a un `Factory` (`viewModelFactory { initializer { … } }`)
  qui récupère ses dépendances sur `MeApp`.
- **Domaine** : les règles métier testables (séries, cumul, lecture des points) vivent dans `domain/`.

### Navigation

`MeNavHost` a deux destinations Navigation Compose :

- `home` : un `HorizontalPager` avec les six onglets (enum `Tab`, même ordre que la barre du bas). On passe
  d'un onglet à son voisin en glissant. Le `PagerState` est créé au-dessus du `NavHost`, si bien que la page
  courante survit à l'ouverture d'un projet. Les ViewModels des onglets sont rattachés à l'entrée `home`.
- `project/{id}` : le détail d'un projet, ouvert par-dessus. Il entre et sort en glissant horizontalement
  (`slideIntoContainer` / `slideOutOfContainer`), avec le même ressort que le pager.

Un rappel touché ouvre `MainActivity` (`singleTop`, extra `open_today`) : `onCreate` ou `onNewIntent`
incrémente un compteur passé à `MeNavHost`, qui revient alors à `home` et affiche l'onglet Aujourd'hui.
Relancée depuis les apps récentes (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`), l'activité ignore l'extra.

Un appui sur la barre appelle `PagerState.slideTo` : une page voisine est atteinte en glissant, une page
lointaine par un saut sur sa voisine suivi d'une seule page de glissement (les pages intermédiaires ne
défilent pas). Pendant cette animation, la barre montre déjà l'onglet visé (`PendingTab`). Depuis le détail
d'un projet, la barre dépile jusqu'à `home` après `requestScrollToPage`. Un `BackHandler` ramène à l'onglet
Tâches avant de quitter l'app.

Les gestes horizontaux des enfants sont prioritaires sur le pager. Glisser une tâche terminée ne change donc
pas de page, et la courbe d'un projet ne pose pas de problème car elle est hors du pager.

Une page dont un champ texte a le focus reste composée hors de l'écran, clavier ouvert : `MeNavHost` lâche
donc le focus à chaque changement de page. Le `NavHost` consomme les marges du `Scaffold`
(`consumeWindowInsets`), si bien qu'un `imePadding()` d'écran ne compte pas la barre d'onglets en double.

## Modèle de données

| Entité | Rôle | Champs notables |
|---|---|---|
| `Task` | Tâche de la pile | `points` (null pendant l'estimation), `autoPoints`, `doneAt` (null = encore dans la pile), `projectId`, `stackOrder` |
| `Project` | Projet | `name`, `color` (ARGB) |
| `Habit` / `HabitCheck` | Habitude et ses jours cochés | `HabitCheck(habitId, epochDay)` |
| `DailyEntry` | Check-in du jour | `epochDay` (clé), `mood`, `intention`, `note` (« comment s'est passée ma journée »), `gratitude`, `completedOn` (jour de la première complétion) |
| `JournalPhoto` | Photo d'une journée | `epochDay`, `fileName` (JPEG dans `filesDir/journal`) |

### Règles de la pile

- Pile = tâches avec `doneAt IS NULL`, triées par `stackOrder` décroissant (sommet en premier).
- Une nouvelle tâche reçoit `max(stackOrder) + 1`, donc se pose toujours au sommet.
- Réordonner réécrit les rangs de toute la pile dans une transaction (`TaskDao.reorderStack`).
- Dépiler renseigne `doneAt`. Le **score** est la somme des points des tâches dépilées, plus l'ajustement
  éventuel du mode développeur (`AppPrefs.scoreAdjustment`).
- Supprimer une tâche (pile, terminée ou archivée) la retire de la base : ses points quittent le score.
- Archiver = renseigner `projectId` ; la clé étrangère est en `SET NULL`, donc supprimer un projet
  renvoie ses tâches dans « Terminées ».

### Position des listes (`LazyColumn`)

Un `LazyColumn` garde sa position en suivant la **clé du premier élément visible** : si cet élément change de
place dans la liste (même clé ailleurs), la liste défile pour le suivre. C'est ce qui faisait défiler la pile
quand la tâche du sommet, dépilée, descendait dans « Terminées », et apparaître hors de l'écran la journée
d'aujourd'hui ajoutée par le mode Modifier du Journal. Contre-mesure : figer la position avec
`listState.requestScrollToItem(index, offset)` juste avant que les données changent (pile : dans un
`SideEffect` quand la tâche dépilée a quitté la pile ; Journal : au clic sur Modifier si la liste est en haut).

### Migrations

La base est versionnée (version 8), avec des schémas exportés dans `app/schemas/`. Toutes les migrations
sont des `AutoMigration` Room :

| Version | Changement |
|---|---|
| 1 → 2 | Table `tasks` |
| 2 → 3 | Table `projects`, `tasks.projectId` |
| 3 → 4 | `tasks.hidden` (masquage, abandonné ensuite) |
| 4 → 5 | Suppression de `tasks.hidden` (`DropHiddenColumn`) |
| 5 → 6 | `tasks.stackOrder` |
| 6 → 7 | Table `journal_photos` |
| 7 → 8 | `daily_entries.completedOn` ; les journées déjà complètes le reçoivent égal à leur jour (`StampCompletedDays`), donc comptent comme remplies à temps |

Toute modification d'entité doit incrémenter `version` et ajouter une migration.

## Journal

- **Hiérarchie** : `journalTree` (`domain/JournalTree.kt`) range les jours en années › mois › semaines ISO ›
  jours ; une semaine à cheval sur deux mois est coupée entre eux. Chaque section a une clé ; l'écran garde
  l'ensemble des clés ouvertes (`rememberSaveable`, donc perdu à la fermeture de l'app) et l'initialise avec
  `sectionsAround(aujourd'hui)` : année, mois et semaine en cours. La liste est aplatie dans un `LazyColumn`
  (`animateItem` pour ouvrir et replier).
- **Mode édition** : un bouton bascule les journées ouvertes en éditeurs et ouvre celle d'aujourd'hui, ajoutée
  si elle n'a pas encore d'entrée (rien n'est écrit tant qu'on ne saisit rien).
- **Champs** : `AppPrefs.journalFields` (ensemble de `JournalField`, tous par défaut) dit quels champs
  l'éditeur et la page Aujourd'hui proposent. Humeur et note (`REQUIRED_JOURNAL_FIELDS`) y sont toujours
  ajoutées à la lecture du DataStore et n'apparaissent pas dans le dialogue ⚙️. La lecture montre tout ce qui
  est écrit.
- **Éditeur partagé** : `ui/journal/DayEditor.kt` (champs choisis, photos) sert au mode Modifier du Journal et
  à la page Aujourd'hui. Aujourd'hui n'a pas de ViewModel à lui : il prend le `JournalViewModel` (même instance,
  rattachée à l'entrée `home`) et n'affiche rien tant que `entries` vaut `null` (base pas encore lue).
- **Textes** : `AutoSavedTextField` garde le texte en local, l'enregistre 500 ms après la dernière frappe et
  aussitôt quand le champ disparaît (Terminé, journée repliée). Il s'initialise à sa première composition :
  ne le composer qu'une fois l'entrée chargée. Les écritures du `JournalViewModel` passent par un `Mutex` :
  deux champs enregistrés ensemble relisent chacun l'entrée à jour au lieu de s'écraser.
- **Série 🔥** (`domain/JournalStreak.kt`) : une journée est complète avec `mood` et une `note` non vide.
  `JournalViewModel.save` pose `completedOn` (jour courant) la première fois qu'elle le devient, et ne le
  change plus ensuite, même si la note est effacée le temps de la réécrire. Une journée compte si elle est
  complète et `completedOn <= epochDay + 1` (remplie au plus tard le lendemain avant minuit) ;
  `countedDays()` (`data/Entities.kt`) donne ces jours et `currentStreak` la série. `streakAtStake` = la série
  qu'on sauve en rattrapant hier (0 si hier compte déjà ou si avant-hier ne compte pas). La page Aujourd'hui
  affiche la carte de rattrapage tant que `streakAtStake > 0`, puis la garde (état « sauvée ») le temps de la
  session pour qu'elle ne disparaisse pas sous les doigts à l'autosauvegarde.
- **Photos** : choisies avec le sélecteur de photos système (`PickMultipleVisualMedia`, aucune permission).
  `JournalPhotos` copie chacune dans `filesDir/journal`, réduite à 1600 px (`domain/Images.kt`) et redressée
  selon son EXIF, en JPEG. Retirer une photo supprime la ligne et le fichier. Les vignettes sont décodées
  sous-échantillonnées, sans bibliothèque d'images.

## Stats

- `periodRange` (`domain/Stats.kt`) donne les jours d'une semaine (ISO), d'un mois ou d'une année, décalée de
  `offset` périodes ; `periodStats` calcule les chiffres à partir de faits simples (`TaskFact`, `HabitFact`,
  humeurs et cases cochées en epochDay) : testable sans Android.
- Anneaux : humeur = moyenne / 5 ; tâches et habitudes = (tâches dépilées + cases cochées) / (tâches
  dépilées + tâches créées dans la période encore dans la pile + cases attendues) ; projets = points archivés
  dans chaque projet / points gagnés, un arc par projet. Les dates viennent de `createdAt` / `doneAt` (jour
  local).
- `ActivityRings` (Canvas) dessine les anneaux, les remplit depuis zéro à chaque changement de chiffres et pose
  l'icône de chaque anneau à son départ.
- La période choisie est dans `AppPrefs.statsPeriod` ; le décalage reste dans le `StatsViewModel` (on revient à
  la période en cours au lancement, et jamais au-delà).

## Réglages

`SettingsRepository` (DataStore `settings`) expose deux flux :

- `AppPrefs` : thème, vibrations, mode de points par défaut, texte du bouton Dépiler, mode développeur,
  ajustement du score, période des stats, champs du journal, rappels (activés, heure du soir, heure du matin,
  en minutes depuis minuit). Appliqués immédiatement.

## Rappels du journal

`JournalReminders` (`reminders/`, instance unique sur `MeApp`) pose **une seule alarme exacte à la fois**, celle
du prochain rappel (`nextReminderTime`), avec `setExactAndAllowWhileIdle` (`USE_EXACT_ALARM` à partir
d'Android 13, `SCHEDULE_EXACT_ALARM` sur 12 ; repli sur une alarme approximative si l'autorisation manque).

- **Heures** (`domain/Reminders.kt`) : le soir, l'heure choisie puis chaque rappel à mi-chemin entre le
  précédent et minuit, arrondi aux 5 minutes inférieures, jusqu'à 23:45 au plus tard
  (`eveningReminderMinutes`) ; le ton (`eveningTone`) va d'amical (premier) à dramatique (dernier). Le matin,
  un rappel à l'heure choisie. Les deux peuvent tomber à la même minute (`remindersAt` les renvoie ensemble).
- **Déclenchement** : `ReminderReceiver` reçoit l'alarme (extras `day`, `minute`) et appelle `onAlarm`, qui
  pose d'abord l'alarme suivante, puis vérifie avec la base : rappel du soir si aujourd'hui ne compte pas
  encore, rappel du matin si `streakAtStake > 0`. Une alarme arrivée après minuit est ignorée.
- **Replanification** (`refresh`) : au démarrage de l'app (un arrêt forcé efface les alarmes), à chaque
  changement de réglage, et via le receiver sur `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`,
  `TIMEZONE_CHANGED` et le changement d'autorisation des alarmes exactes. Un `Mutex` sérialise ces appels.
- **Notifications** : canal `journal_reminders` (importance haute). Une seule notification à la fois (même
  identifiant) : chaque rappel remplace le précédent, celui du matin compris. À deux, Android les regrouperait
  sous un résumé automatique dont l'appui ouvre l'app par son intent de lancement (pas d'Aujourd'hui) et efface
  tout. L'extra `dev.me.app.reminder_kind` (`Evening` / `Morning`) dit de quoi parle le rappel affiché :
  `JournalViewModel.save` appelle `journalChanged()`, qui le retire si aujourd'hui compte (soir) ou si hier
  n'est plus à sauver (matin). `setTimeoutAfter` l'efface à minuit. Toucher un rappel ouvre Aujourd'hui.
- **Autorisation** : `POST_NOTIFICATIONS` est demandée en activant l'interrupteur (Android 13+) ; refusée,
  l'interrupteur reste éteint. Les notifications bloquées ensuite (app ou canal) sont signalées dans la
  section, avec un bouton vers les réglages d'Android (`canNotify`, relu à chaque retour dans l'app).
- `LlmConfig` : URL, modèle et clé API du fournisseur LLM. Enregistrés explicitement.

## Estimation des points par LLM

`PointsEstimator` envoie un `POST {baseUrl}/chat/completions` (format OpenAI) avec un prompt qui demande
un entier de 1 à 10 (`domain/Points.kt`), puis lit le premier entier de la réponse (`parsePoints`).
Pas de bibliothèque réseau : `HttpURLConnection` + `org.json`. L'estimation est asynchrone : la tâche est
empilée tout de suite, avec ses points à `null`, puis mise à jour.

## Design system

L'interface n'utilise pas les composants Material visibles : tout passe par `ui/components/Duo.kt`.

| Composant | Rôle |
|---|---|
| `DuoPressable` | Brique de base : une face posée sur une « ombre » pleine, qui s'enfonce à l'appui (pas de ripple) |
| `DuoButton` | Bouton en relief (Primary vert, Secondary bleu, Danger rouge, Outline) |
| `DuoCard` | Carte à bordure et socle |
| `DuoToggle` / `DuoToggleLabel` | Choix exclusif (bleu quand sélectionné), désactivable |
| `AutoSavedTextField` | Champ multiligne enregistré tout seul quand on arrête de taper |
| `DuoTextField` | Champ texte arrondi |
| `DuoCheck`, `DuoSwitch` | Case à cocher et interrupteur |
| `PointsPill`, `SectionLabel` | Pastille de points, titre de section |
| `SwipeBackground`, `SwipeToDelete` | Fond et comportement du balayage |

Couleurs dans l'objet `Duo` (`ui/theme/Theme.kt`), avec `shade()` pour la teinte d'ombre et `onColor()` pour
un texte lisible sur une couleur de projet. Police Nunito (variable, OFL). Les thèmes clair et sombre sont
définis à la main.

## Bibliothèques

| Bibliothèque | Usage |
|---|---|
| Room (KSP) | Base locale, migrations automatiques |
| DataStore Preferences | Réglages |
| Navigation Compose | Destination des onglets (`home`, pager de Foundation) et page projet (`project/{id}`) |
| `sh.calvin.reorderable` | Glisser-déposer de la pile |
| `material-icons-core` | Icônes de base |

## Limites connues

- Dépiler, supprimer une tâche et supprimer une habitude se font **sans annulation**. Supprimer une habitude
  efface tout son historique (`HabitCheck` en `CASCADE`) ; `Habit.archived` existe mais l'interface ne s'en sert
  pas.
- `android:allowBackup="true"` sans règles d'exclusion : la sauvegarde Android emporte le DataStore (clé API
  comprise), la base et les photos du journal.
- La pile (`observeStack`) et « Terminées » (`observeDone`) sont deux flux : si « Terminées » se mettait à jour
  avant la pile, la même clé apparaîtrait deux fois dans le `LazyColumn` (plantage « Key was already used »).
  Jamais observé.
- Pas de tests de migration Room : seuls les calculs de `domain/` sont testés.
- La page Aujourd'hui lit la date à la composition : restée ouverte après minuit, elle montre encore la veille.
- `ui/tasks/TasksScreen.kt` (~700 lignes) est à découper avant d'y ajouter des fonctionnalités.
