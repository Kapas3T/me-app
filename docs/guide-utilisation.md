# Guide d'utilisation

## Se déplacer

L'app a six onglets, dans cet ordre : **Tâches**, **Projets**, **Aujourd'hui**, **Journal**, **Stats**, **Réglages**.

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

- **🔥 à côté de la date** — ta série de journées de journal remplies d'affilée (voir
  [Rappels et série 🔥](#rappels-et-série-)). Pâle tant qu'aujourd'hui n'est pas rempli, orange une fois fait.
- **⏳ Hier — rattrape ta série** — n'apparaît que si hier est vide alors qu'avant-hier était rempli : remplis
  l'humeur et la journée d'hier avant minuit pour sauver ta série. La carte devient alors « ✅ Série sauvée ! ».
- **Comment te sens-tu ?** — ton humeur du jour, de 😞 à 😄.
- **Mes habitudes** — coche ce que tu as fait aujourd'hui. Chaque habitude affiche sa série de jours
  consécutifs 🔥 (la série d'hier tient tant que la journée n'est pas finie). Le compteur en haut (ex. 2/3)
  passe au vert quand tout est coché. Ajoute une habitude en bas de la liste.
- Puis les mêmes champs que dans le Journal : **🎯 Mon intention du jour**, **📝 Comment s'est passée ma
  journée ?**, **🙏 Je suis reconnaissant·e pour…** et **📷 Photos**. Pas de bouton : le texte s'enregistre
  tout seul dès que tu arrêtes de taper.

Les champs affichés sont ceux cochés avec le bouton ⚙️ du Journal (l'humeur et « comment s'est passée ma
journée » sont toujours là) : les deux pages restent toujours raccord.

## Journal

L'historique de tes check-ins : humeur, intention, comment s'est passée ta journée, gratitude et photos.

<img src="images/journal.png" width="260" alt="Journal">

### Année, mois, semaine, jour

Le journal est rangé par **année**, puis **mois**, puis **semaine** (du lundi au dimanche), puis **jour**, du
plus récent au plus ancien. Chaque en-tête indique combien de journées il contient.

- **Appuie sur un en-tête** pour l'ouvrir ; appuie de nouveau pour le replier.
- Une journée repliée montre son humeur, sa date et un aperçu (🎯 📝 🙏 📷) ; appuie dessus pour la lire.
  Appuie sur une photo pour la voir en grand.
- À l'ouverture de l'app, seuls l'année, le mois et la semaine en cours sont ouverts.
- Une semaine à cheval sur deux mois apparaît dans chacun, avec les jours de ce mois-là.

### Écrire dans le journal

Appuie sur **✏️ Modifier** en haut de la page : les journées ouvertes deviennent modifiables, pour écrire
aujourd'hui ou revenir corriger un autre jour. La journée d'aujourd'hui s'ouvre et apparaît même si tu n'as
encore rien écrit.

- **Les 5 smileys** — ton humeur du jour ;
- **🎯 Mon intention du jour** — la direction que tu te donnes ;
- **📝 Comment s'est passée ma journée ?**
- **🙏 Je suis reconnaissant·e pour…**
- **📷 Photos** — **+** ouvre le sélecteur de photos du téléphone (plusieurs à la fois) ; la croix ✕ retire
  une photo.

Pas de bouton Enregistrer : tout s'enregistre au fil de la saisie. Appuie sur **✓ Terminé** pour revenir à la
lecture. L'humeur, l'intention et la gratitude sont les mêmes que sur la page **Aujourd'hui**.

### Choisir les champs à remplir

Le bouton **⚙️** à côté de Modifier ouvre la liste des champs facultatifs : intention du jour, gratitude,
photos. Décoche ceux que tu ne veux pas remplir : ils ne sont plus proposés, ni dans le journal ni sur la page
Aujourd'hui. Ce qui est déjà écrit reste visible dans le journal. L'humeur et « comment s'est passée ma
journée » sont toujours demandées : ce sont elles qui font une journée complète pour la série 🔥.

## Rappels et série 🔥

Une journée est **complète** quand l'humeur est choisie et « 📝 Comment s'est passée ma journée ? » écrit
(l'intention, la gratitude et les photos sont en plus). Chaque journée complète d'affilée allonge ta **série
🔥**, affichée sur la page Aujourd'hui.

- Une journée compte si tu la remplis **le jour même ou le lendemain, avant minuit**. Oublié hier ? Rattrape-le
  aujourd'hui (carte « Hier » de la page Aujourd'hui, ou le Journal) et ta série est sauvée. Remplie plus tard,
  la journée reste dans le journal mais ne compte plus pour la série.
- Tant qu'aujourd'hui n'est pas rempli, la série d'hier tient encore.

Les **rappels** sont des notifications, désactivées au départ. Active-les dans **Réglages → Rappels du
journal** (Android demande alors l'autorisation d'envoyer des notifications) :

- **Le soir, à partir de** (20:00 par défaut) : tant que ta journée n'est pas complète, un premier rappel à
  cette heure, puis d'autres de plus en plus rapprochés jusqu'à minuit, chacun à mi-chemin entre le précédent
  et minuit (ex. 20:00, 22:00, 23:00, 23:30, 23:45). Le ton monte à chaque fois, du gentil au dramatique.
  Chaque rappel remplace le précédent.
- **Le matin, si hier est oublié** (09:00 par défaut) : un rappel si hier est vide et que ta série est en jeu.
  Il reste affiché jusqu'au premier rappel du soir, qui le remplace.
- Il n'y a pas de bouton « Plus tard » : un rappel disparaît dès que la journée est remplie, et tout seul à
  minuit. Toucher un rappel ouvre la page Aujourd'hui.

## Stats

<img src="images/stats.png" width="260" alt="Page Stats : trois anneaux pour la semaine">

Trois anneaux concentriques résument une période, de l'extérieur vers l'intérieur :

| Anneau | Ce qu'il montre | Plein quand… |
|---|---|---|
| 🟠 **Humeur** | La moyenne des humeurs notées (sur 5), aussi au centre en smiley | ta moyenne est 😄 (5/5) |
| 🟢 **Tâches et habitudes** | Tâches dépilées + habitudes cochées, sur ce qu'il y avait à faire | tout est fait |
| 🟣 **Projets** | Les points gagnés qui vont à tes projets, en couleurs de projet | tous tes points vont à des projets |

« À faire » compte une case par habitude et par jour (depuis sa création, jusqu'à aujourd'hui), plus les
tâches dépilées et celles ajoutées pendant la période qui sont encore dans la pile. Sous les anneaux, la
légende détaille chaque chiffre, et les points de chaque projet.

- **Semaine / Mois / Année** choisit la période ; ce choix est gardé d'une ouverture de l'app à l'autre.
- **‹** remonte à la période précédente, **›** revient vers la période en cours.

## Réglages

<img src="images/reglages.png" width="260" alt="Réglages"> <img src="images/pile-sombre.png" width="260" alt="Thème sombre">

| Section | Réglage |
|---|---|
| Apparence | Thème : Système, Clair ou Sombre |
| Rappels du journal | Rappels activés ou non, heure du premier rappel du soir, heure du rappel du matin |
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
- un bouton **🎲 +5** dans l'en-tête de la pile empile 5 tâches aléatoires (sans appel à l'IA) ;
- un bouton **Tester** dans Réglages → Rappels du journal (rappels activés) envoie tout de suite un rappel :
  chaque appui passe au ton suivant (amical, insistant, passif-agressif, dramatique), puis au rappel du matin.

Une section « Mode développeur » apparaît dans les Réglages pour le désactiver et réinitialiser un score modifié.

## Tes données

Tout est stocké **uniquement sur le téléphone** : pas de compte, pas de synchronisation. Les photos du journal
sont copiées dans l'app (réduites) : supprimer l'originale de ta galerie ne les efface pas du journal.
Désinstaller l'app efface ses données du téléphone. Si la sauvegarde Android est activée sur ton téléphone,
elle peut copier les données de l'app (réglages et clé API compris) et les restaurer à la réinstallation.
