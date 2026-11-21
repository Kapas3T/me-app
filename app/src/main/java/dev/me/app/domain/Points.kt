package dev.me.app.domain

const val MIN_POINTS = 1
const val MAX_POINTS = 10

/** Extrait le score de la réponse du LLM : premier entier trouvé, ramené dans [MIN_POINTS]..[MAX_POINTS]. */
fun parsePoints(reply: String): Int? =
    Regex("""\d+""").find(reply)?.value?.toIntOrNull()?.coerceIn(MIN_POINTS, MAX_POINTS)

fun pointsPrompt(taskTitle: String): String = """
    Tu évalues des tâches personnelles pour une application de motivation.
    Donne un score de $MIN_POINTS à $MAX_POINTS selon l'effort et la difficulté de la tâche :
    $MIN_POINTS = trivial (moins de 5 minutes, aucun effort), $MAX_POINTS = très exigeant (plusieurs heures ou gros effort mental).
    Réponds uniquement par l'entier, sans aucun autre texte.

    Tâche : $taskTitle
""".trimIndent()
