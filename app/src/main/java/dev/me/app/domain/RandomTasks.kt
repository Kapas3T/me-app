package dev.me.app.domain

import kotlin.random.Random

/** Tâches plausibles pour remplir la pile en mode développeur. */
private val SAMPLE_TASKS = listOf(
    "Faire la vaisselle", "Répondre aux mails", "Appeler le médecin", "Lire 20 pages",
    "Faire 30 minutes de sport", "Ranger le bureau", "Préparer le repas", "Méditer 10 minutes",
    "Payer les factures", "Arroser les plantes", "Faire une lessive", "Écrire dans le journal",
    "Courir 5 km", "Réviser une leçon", "Passer l'aspirateur", "Planifier la semaine",
    "Boire 2 L d'eau", "Trier les photos", "Faire les courses", "Sortir les poubelles",
    "Apprendre 10 mots d'anglais", "Nettoyer la salle de bain", "Faire un appel vidéo à un ami",
    "Corriger un bug", "Écrire un article", "Faire des étirements", "Changer les draps",
    "Mettre à jour le CV", "Prendre rendez-vous chez le coiffeur", "Cuisiner une nouvelle recette",
)

/** [count] tâches distinctes (titre, points) tirées au hasard ; au plus autant que d'exemples disponibles. */
fun randomTasks(count: Int, random: Random = Random): List<Pair<String, Int>> =
    SAMPLE_TASKS.shuffled(random).take(count).map { it to random.nextInt(MIN_POINTS, MAX_POINTS + 1) }
