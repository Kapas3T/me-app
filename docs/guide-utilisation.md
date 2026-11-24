# Guide d'utilisation

## Se déplacer

L'app a cinq onglets, dans cet ordre : **Tâches**, **Projets**, **Aujourd'hui**, **Journal**, **Réglages**.

- **Glisse vers la gauche ou la droite** n'importe où sur la page pour passer à l'onglet voisin.
- Ou **appuie sur une icône** de la barre du bas : la page glisse depuis le côté de son onglet.
- La page d'un projet arrive par la droite ; le bouton retour (ou la flèche ←) la renvoie vers la droite.
- Depuis un autre onglet, le bouton retour ramène d'abord à la pile, puis quitte l'app.

Sur une tâche terminée, glisser agit sur la tâche (supprimer ou archiver, voir plus bas) : pour changer
d'onglet, glisse ailleurs sur la page.

## La pile (onglet Tâches)

La pile est le cœur de l'app : une liste de tâches où seule celle du **sommet** est « active ».

<img src="images/pile.png" width="260" alt="La pile de tâches">

### Empiler une tâche

1. Écris la tâche dans **Nouvelle tâche**.
2. Choisis comment fixer ses points :
   - **Auto ✨** : un LLM estime l'effort de la tâche (1 à 10). Un petit indicateur tourne pendant l'estimation ;
     en cas d'échec, un bouton ↻ permet de relancer.
   - **Manuel** : règle les points avec **−** / **+**.
3. Appuie sur **+**. La tâche se pose **au sommet** de la pile.

Le mode proposé par défaut (Auto ou Manuel) se règle dans les Réglages.

### Dépiler

La tâche du sommet a un gros bouton **DÉPILER** (texte personnalisable dans les Réglages). Appuie dessus quand
elle est faite : ses points s'ajoutent à ton score ⚡ et elle descend dans la section **Terminées**.

En haut à droite : ton score total et les points gagnés aujourd'hui (remis à zéro chaque jour ; la pile, elle,
n'est jamais réinitialisée).

### Modifier, supprimer, réordonner

| Geste | Effet |
|---|---|
| Crayon ✏️ (sommet) ou appui sur une tâche | Modifier le titre et les points, ou **Supprimer** la tâche |
| Appui sur les points | Modifier les points |
| **Appui long + glisser** | Déplacer la tâche dans la pile (la carte grossit et vibre quand tu l'attrapes) |

### Tâches terminées

Les tâches dépilées restent visibles, grisées et barrées, sous la pile :

| Geste | Effet |
|---|---|
| Glisser **vers la gauche** 🗑️ | Supprimer la tâche — **ses points sont retirés du score** |
| Glisser **vers la droite** ⭐ | L'archiver dans un projet (choix d'un projet existant ou création à la volée) |

Une tâche archivée prend la couleur de son projet, puis quitte la liste pour rejoindre son projet.

## Projets

<img src="images/projets.png" width="260" alt="Liste des projets"> <img src="images/projet.png" width="260" alt="Page d'un projet et sa courbe">

- **+** crée un projet : un nom et une couleur parmi 8.
- Chaque carte affiche les points cumulés et le nombre de tâches archivées.
- La page d'un projet montre :
  - la **courbe des points validés** : le cumul des points archivés jour après jour, en partant de 0.
    Pose ou glisse le doigt sur la courbe pour lire le total à une date ;
  - la liste des **tâches archivées** : glisser à gauche pour en supprimer une (ce qui retire ses points).
- Le crayon permet de renommer, recolorer ou supprimer le projet. Supprimer un projet ne supprime pas ses
  tâches : elles reviennent dans « Terminées ».

## Aujourd'hui

<img src="images/aujourdhui.png" width="260" alt="Page du jour">

La page du quotidien :

- **Comment te sens-tu ?** — ton humeur du jour, de 😞 à 😄.
- **Mes habitudes** — coche ce que tu as fait aujourd'hui. Chaque habitude affiche sa série de jours
  consécutifs 🔥 (la série d'hier tient tant que la journée n'est pas finie). Le compteur en haut (ex. 2/3)
  passe au vert quand tout est coché. Ajoute une habitude en bas de la liste.
- **Mon intention du jour** et **Je suis reconnaissant·e pour…** — à enregistrer avec leur bouton.

## Journal

L'historique de tes check-ins : humeur, intention et gratitude, jour par jour.

<img src="images/journal.png" width="260" alt="Journal">

## Réglages

<img src="images/reglages.png" width="260" alt="Réglages"> <img src="images/pile-sombre.png" width="260" alt="Thème sombre">

| Section | Réglage |
|---|---|
| Apparence | Thème : Système, Clair ou Sombre |
| Tâches | Points par défaut (Auto ✨ / Manuel), vibrations au dépilage, texte du bouton « Dépiler » |
| Estimation IA des points | Clé API, modèle, URL ; **Tester** vérifie la configuration avant d'**Enregistrer** |
| À propos | Version de l'app |

### Configurer l'estimation automatique

N'importe quel fournisseur compatible OpenAI fonctionne. Par défaut : **Groq**, gratuit et sans carte bancaire.

1. Crée une clé sur <https://console.groq.com/keys>.
2. Colle-la dans **Clé API**, appuie sur **Tester** : tu dois voir « ✓ Ça marche ».
3. **Enregistrer**.

Exemple d'autre fournisseur : Gemini, avec l'URL `https://generativelanguage.googleapis.com/v1beta/openai`.

## Mode développeur

Dans **Réglages → À propos**, appuie **7 fois** sur « Me · version … ». Une fois activé :

- un appui sur le score ⚡ permet de le **modifier** ;
- les points d'une tâche ne sont **plus plafonnés à 10** (saisie directe au clavier) ;
- un bouton **🎲 +5** dans l'en-tête de la pile empile 5 tâches aléatoires (sans appel à l'IA).

Une section « Mode développeur » apparaît dans les Réglages pour le désactiver et réinitialiser un score modifié.

## Tes données

Tout est stocké **uniquement sur le téléphone** : pas de compte, pas de synchronisation. Désinstaller l'app
efface ses données.
