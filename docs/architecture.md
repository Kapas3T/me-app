# Architecture

Application à module unique (`:app`, package `dev.me.app`), écrite en Kotlin avec Jetpack Compose.
L'interface et les textes sont en français.

## Organisation du code

```
app/src/main/java/dev/me/app/
├── MeApp.kt              Application : instancie la base, les réglages et l'estimateur (pas de DI)
├── MainActivity.kt       Lit le thème choisi, applique MeTheme et les barres système
├── data/                 Persistance et accès réseau
│   ├── Entities.kt       Entités Room
│   ├── Daos.kt           DAO Room
│   ├── AppDatabase.kt    Base Room et migrations automatiques
│   ├── Settings.kt       Réglages (DataStore) : AppPrefs, LlmConfig
│   └── PointsEstimator.kt Client HTTP minimal pour l'estimation des points par LLM
├── domain/               Logique pure, sans dépendance Android, couverte par des tests JUnit
│   ├── Points.kt         Échelle de points, prompt et lecture de la réponse du LLM
│   ├── Progress.kt       Cumul quotidien des points (courbe des projets)
│   ├── Streaks.kt        Séries de jours consécutifs des habitudes
│   └── RandomTasks.kt    Tâches aléatoires du mode développeur
└── ui/
    ├── MeNavHost.kt      Navigation et barre d'onglets
    ├── components/       Design system (Duo.kt) et balayage (Swipe.kt)
    ├── theme/            Couleurs, typographie Nunito, MeTheme
    ├── tasks/            Pile
    ├── projects/         Liste, détail, dialogues, courbe d'avancement
    ├── today/            Page du jour
    ├── habits/           Section habitudes (intégrée à Aujourd'hui)
    ├── journal/          Historique
    └── settings/         Réglages
```

### Couches

- **UI** : chaque écran est un fichier qui contient son `ViewModel` et ses composables.
- **ViewModel** : expose des `StateFlow` construits à partir des `Flow` Room et DataStore (`stateIn`),
  et lance les écritures dans `viewModelScope`.
- **Injection** : pas de framework. Chaque ViewModel a un `Factory` (`viewModelFactory { initializer { … } }`)
  qui récupère ses dépendances sur `MeApp`.
- **Domaine** : les règles métier testables (séries, cumul, lecture des points) vivent dans `domain/`.

## Modèle de données

| Entité | Rôle | Champs notables |
|---|---|---|
| `Task` | Tâche de la pile | `points` (null pendant l'estimation), `autoPoints`, `doneAt` (null = encore dans la pile), `projectId`, `stackOrder` |
| `Project` | Projet | `name`, `color` (ARGB) |
| `Habit` / `HabitCheck` | Habitude et ses jours cochés | `HabitCheck(habitId, epochDay)` |
| `DailyEntry` | Check-in du jour | `epochDay` (clé), `mood`, `intention`, `gratitude` |

### Règles de la pile

- Pile = tâches avec `doneAt IS NULL`, triées par `stackOrder` décroissant (sommet en premier).
- Une nouvelle tâche reçoit `max(stackOrder) + 1`, donc se pose toujours au sommet.
- Réordonner réécrit les rangs de toute la pile dans une transaction (`TaskDao.reorderStack`).
- Dépiler renseigne `doneAt`. Le **score** est la somme des points des tâches dépilées, plus l'ajustement
  éventuel du mode développeur (`AppPrefs.scoreAdjustment`).
- Supprimer une tâche (pile, terminée ou archivée) la retire de la base : ses points quittent le score.
- Archiver = renseigner `projectId` ; la clé étrangère est en `SET NULL`, donc supprimer un projet
  renvoie ses tâches dans « Terminées ».

### Migrations

La base est versionnée (version 6), avec des schémas exportés dans `app/schemas/`. Toutes les migrations
sont des `AutoMigration` Room :

| Version | Changement |
|---|---|
| 1 → 2 | Table `tasks` |
| 2 → 3 | Table `projects`, `tasks.projectId` |
| 3 → 4 | `tasks.hidden` (masquage, abandonné ensuite) |
| 4 → 5 | Suppression de `tasks.hidden` (`DropHiddenColumn`) |
| 5 → 6 | `tasks.stackOrder` |

Toute modification d'entité doit incrémenter `version` et ajouter une migration.

## Réglages

`SettingsRepository` (DataStore `settings`) expose deux flux :

- `AppPrefs` : thème, vibrations, mode de points par défaut, texte du bouton Dépiler, mode développeur,
  ajustement du score. Appliqués immédiatement.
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
| `DuoToggle` / `DuoToggleLabel` | Choix exclusif (bleu quand sélectionné) |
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
| Navigation Compose | Onglets et page projet (`project/{id}`) |
| `sh.calvin.reorderable` | Glisser-déposer de la pile |
| `material-icons-core` | Icônes de base |
