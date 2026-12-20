# Me : développement de soi & organisation

Application Android native pour avancer sur ce qui compte, une tâche à la fois.
Tes tâches forment une **pile** : tu empiles, tu dépiles le sommet, chaque tâche rapporte des **points** ⚡,
et tu les ranges dans des **projets** dont tu suis l'avancement. Le tout avec une interface ludique,
inspirée du style flat et « boutons en relief » des applis d'apprentissage.

Kotlin · Jetpack Compose · Room · 100 % local (aucun compte, aucun serveur).

<p align="center">
  <img src="docs/images/pile.png" width="160" alt="La pile de tâches">
  <img src="docs/images/projet.png" width="160" alt="Courbe d'avancement d'un projet">
  <img src="docs/images/aujourdhui.png" width="160" alt="Page du jour : humeur, habitudes et journal">
  <img src="docs/images/stats.png" width="160" alt="Stats : anneaux de la semaine">
  <img src="docs/images/pile-sombre.png" width="160" alt="La pile en thème sombre">
</p>

## Fonctionnalités

On passe d'un onglet à l'autre en glissant à gauche ou à droite, ou par la barre du bas.

| Onglet | Contenu |
|---|---|
| **Tâches** | La pile : on empile, on dépile le sommet, on réordonne par appui long + glisser. Points de 1 à 10, fixés à la main ou estimés par un LLM ✨. Tâches terminées : glisser à gauche pour supprimer, à droite pour archiver dans un projet. |
| **Projets** | Projets colorés, courbe cumulée des points validés, tâches archivées. |
| **Aujourd'hui** | Série 🔥 du journal et rattrapage de la veille, humeur du jour, habitudes à cocher avec séries 🔥, puis les champs du journal (intention, récit de la journée, gratitude, photos), enregistrés automatiquement. |
| **Journal** | Historique rangé par année, mois, semaine et jour (sections repliables) ; mode édition pour l'humeur, l'intention, le récit de la journée, la gratitude et des photos ; choix des champs à remplir. |
| **Stats** | Anneaux concentriques (humeur, tâches et habitudes, projets) par semaine, mois ou année, avec navigation entre les périodes. |
| **Réglages** | Thème clair/sombre, rappels du journal (notifications de plus en plus insistantes tant que la journée n'est pas remplie), préférences de la pile, configuration de l'IA, mode développeur caché. |

Détails dans le [guide d'utilisation](docs/guide-utilisation.md).

## Démarrage rapide

Prérequis : JDK 17 et Android SDK (plateforme 37.2). L'installation complète sous WSL est décrite dans
[développement](docs/developpement.md).

```bash
./gradlew assembleDebug        # APK : app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests unitaires
./gradlew installDebug         # installe sur l'appareil adb connecté
```

Pour l'estimation automatique des points, crée une clé gratuite sur [Groq](https://console.groq.com/keys)
puis colle-la dans **Réglages → Estimation IA des points**. La clé reste sur le téléphone.

## Documentation

- [Guide d'utilisation](docs/guide-utilisation.md) — toutes les fonctionnalités, gestes et réglages
- [Architecture](docs/architecture.md) — organisation du code, modèle de données, design system
- [Développement](docs/developpement.md) — environnement, émulateur, téléphone, conventions, migrations

## Stack

- AGP 9.5 · Gradle 9.9 · Kotlin 2.4 (Kotlin intégré à AGP)
- compileSdk 37.2 · targetSdk 36 · minSdk 26 (Android 8+)
- Compose BOM 2026.11 · Navigation Compose · Room 2.8 (KSP) · DataStore
- [Reorderable](https://github.com/Calvin-LL/Reorderable) pour le glisser-déposer de la pile

## Licences

La police [Nunito](https://github.com/googlefonts/nunito) est distribuée sous licence SIL Open Font License 1.1
(voir [`licenses/Nunito-OFL.txt`](licenses/Nunito-OFL.txt)).
