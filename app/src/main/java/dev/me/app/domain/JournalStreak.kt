package dev.me.app.domain

/** Champs toujours proposés, ici comme sur Aujourd'hui : ce sont eux qui font une journée complète. */
val REQUIRED_JOURNAL_FIELDS: Set<JournalField> = setOf(JournalField.Mood, JournalField.Note)

/** Une journée est complète quand l'humeur est choisie et « comment s'est passée ma journée » écrit. */
fun isJournalComplete(mood: Int?, note: String): Boolean = mood != null && note.isNotBlank()

/**
 * Jour où une journée est devenue complète pour la première fois. Une fois posé, il ne bouge plus, même si la
 * journée redevient incomplète le temps de réécrire la note (l'autosauvegarde enregistre alors un champ vide).
 */
fun completionStamp(previous: Long?, complete: Boolean, today: Long): Long? = previous ?: today.takeIf { complete }

/** Une journée compte pour la série 🔥 si elle est complète et l'est devenue au plus tard le lendemain, avant minuit. */
fun countsForStreak(epochDay: Long, complete: Boolean, completedOn: Long?): Boolean =
    complete && completedOn != null && completedOn <= epochDay + 1

/**
 * Série qu'on sauve en rattrapant hier ([countedDays] : jours qui comptent). 0 si hier compte déjà, ou si
 * avant-hier ne compte pas non plus : il n'y a alors rien à sauver.
 */
fun streakAtStake(countedDays: Set<Long>, today: Long): Int {
    if (today - 1 in countedDays || today - 2 !in countedDays) return 0
    return currentStreak(countedDays, today - 2)
}
