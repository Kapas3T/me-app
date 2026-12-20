package dev.me.app.domain

import java.time.LocalDate
import java.time.LocalDateTime

const val MINUTES_PER_DAY = 24 * 60
const val DEFAULT_EVENING_REMINDER = 20 * 60
const val DEFAULT_MORNING_REMINDER = 9 * 60

/** Le dernier rappel du soir tombe au plus tard un quart d'heure avant minuit. */
private const val LAST_CALL_MINUTES = 15

/** Les rappels ajoutés après le premier tombent sur des multiples de 5 minutes. */
private const val ROUNDING_MINUTES = 5

/**
 * Heures des rappels du soir, en minutes depuis minuit : [first] (choisie dans les réglages), puis chaque rappel
 * à mi-chemin entre le précédent et minuit, arrondi aux 5 minutes inférieures. Ils se rapprochent à mesure que
 * minuit arrive ; le dernier tombe au plus tard à 23:45. Ex. 20:00 → 20:00, 22:00, 23:00, 23:30, 23:45.
 */
fun eveningReminderMinutes(first: Int): List<Int> {
    val times = mutableListOf(first)
    while (true) {
        val previous = times.last()
        val next = (previous + (MINUTES_PER_DAY - previous) / 2) / ROUNDING_MINUTES * ROUNDING_MINUTES
        if (next <= previous || MINUTES_PER_DAY - next < LAST_CALL_MINUTES) return times
        times += next
    }
}

/** Ton d'un rappel du soir, du plus gentil au plus dramatique. */
enum class ReminderTone { Friendly, Insistent, PassiveAggressive, Dramatic }

/** Ton du rappel n° [index] (à partir de 0) sur [count] : amical au premier, dramatique au dernier, de plus en plus insistant entre les deux. */
fun eveningTone(index: Int, count: Int): ReminderTone = when {
    index >= count - 1 -> ReminderTone.Dramatic
    index == 0 -> ReminderTone.Friendly
    (index - 1) * 2 / (count - 2) == 0 -> ReminderTone.Insistent
    else -> ReminderTone.PassiveAggressive
}

/** Un rappel prévu le jour [day], à [minute] (depuis minuit). */
sealed interface ReminderSlot {
    val day: Long
    val minute: Int

    /** Le soir : tant que la journée [day] n'est pas complète. [index] sur [count] donne le ton. */
    data class Evening(override val day: Long, override val minute: Int, val index: Int, val count: Int) : ReminderSlot {
        val tone: ReminderTone get() = eveningTone(index, count)
    }

    /** Le matin : si la veille manque et qu'une série est en jeu. */
    data class Morning(override val day: Long, override val minute: Int) : ReminderSlot
}

/** Rappels du jour [day], dans l'ordre de la journée. */
fun reminderSlots(day: Long, evening: Int, morning: Int): List<ReminderSlot> {
    val times = eveningReminderMinutes(evening)
    val evenings = times.mapIndexed { index, minute -> ReminderSlot.Evening(day, minute, index, times.size) }
    return (evenings + ReminderSlot.Morning(day, morning)).sortedBy { it.minute }
}

/** Rappels prévus exactement à [time] (le matin et un rappel du soir peuvent tomber ensemble). */
fun remindersAt(time: LocalDateTime, evening: Int, morning: Int): List<ReminderSlot> {
    val minute = time.hour * 60 + time.minute
    return reminderSlots(time.toLocalDate().toEpochDay(), evening, morning).filter { it.minute == minute }
}

/** Moment du prochain rappel, strictement après [now] : plus tard aujourd'hui, sinon demain. */
fun nextReminderTime(now: LocalDateTime, evening: Int, morning: Int): LocalDateTime {
    val today = now.toLocalDate()
    return listOf(today, today.plusDays(1))
        .flatMap { date -> reminderSlots(date.toEpochDay(), evening, morning).map { date.atMinute(it.minute) } }
        .first { it > now }
}

private fun LocalDate.atMinute(minute: Int): LocalDateTime = atStartOfDay().plusMinutes(minute.toLong())

/** Heure sur 24 heures, ex. « 09:05 ». */
fun formatMinuteOfDay(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

data class ReminderMessage(val title: String, val text: String)

/** Choix du message : change d'un jour à l'autre et d'un rappel à l'autre de la même soirée. */
fun reminderVariant(day: Long, index: Int): Int = Math.floorMod(day + index, Int.MAX_VALUE.toLong()).toInt()

private fun days(count: Int) = if (count > 1) "$count jours" else "$count jour"

/** Message d'un rappel du soir ; [streak] = série en cours (sans aujourd'hui), 0 s'il n'y en a pas. */
fun eveningMessage(tone: ReminderTone, streak: Int, variant: Int): ReminderMessage {
    val pool = if (streak > 0) withStreak(tone, days(streak), days(streak + 1)) else withoutStreak(tone)
    return pool[Math.floorMod(variant, pool.size)]
}

/** Message du rappel du matin ; [streak] = série qu'on sauve en rattrapant hier. */
fun morningMessage(streak: Int, variant: Int): ReminderMessage {
    val d = days(streak)
    val pool = listOf(
        ReminderMessage("😱 Tu as oublié hier !", "Ton journal d'hier est vide. Rattrape-le avant minuit pour sauver ta série de $d 🔥"),
        ReminderMessage("⏳ Hier n'est pas rempli", "Bonne nouvelle : ta série de $d peut encore être sauvée. Mauvaise nouvelle : seulement jusqu'à minuit."),
        ReminderMessage("🩹 Série en danger", "Il manque ton journal d'hier. Deux minutes, et ta série de $d est sauvée."),
    )
    return pool[Math.floorMod(variant, pool.size)]
}

private fun withStreak(tone: ReminderTone, d: String, next: String): List<ReminderMessage> = when (tone) {
    ReminderTone.Friendly -> listOf(
        ReminderMessage("📝 Petit moment journal ?", "Comment s'est passée ta journée ? Deux minutes pour l'écrire, et ta série de $d continue 🔥"),
        ReminderMessage("🌙 C'est l'heure du journal", "Ta série de $d t'attend : une humeur, quelques mots sur ta journée, et ça fera $next d'affilée."),
        ReminderMessage("✍️ Ton journal t'attend", "Raconte ta journée 🙂 Ta série de $d compte sur toi."),
    )
    ReminderTone.Insistent -> listOf(
        ReminderMessage("👀 Toujours rien ?", "Ton journal est encore vide. Ta série de $d aimerait bien continuer."),
        ReminderMessage("⏰ Petit rappel (encore)", "Une humeur et une phrase sur ta journée : c'est tout ce qu'il faut pour garder ta série de $d 🔥"),
        ReminderMessage("📝 Le journal, c'est maintenant", "Plus tu attends, plus tu oublies ta journée. Et ta série de $d attend aussi."),
    )
    ReminderTone.PassiveAggressive -> listOf(
        ReminderMessage("🙂 Pas de pression", "Vraiment aucune. C'est juste ta série de $d qui tremble un peu."),
        ReminderMessage("😐 Je ne dis rien…", "…mais ton journal est toujours vide, et ta série de $d le remarque."),
        ReminderMessage("🫠 Tout va bien ?", "Le temps de scroller, tu l'as. Trois mots sur ta journée pour sauver ta série de $d, non ?"),
    )
    ReminderTone.Dramatic -> listOf(
        ReminderMessage("🚨 Dernier appel", "Minuit approche. Dans quelques minutes, ta série de $d disparaît. Pour toujours."),
        ReminderMessage("💔 C'est la fin ?", "Ta série de $d, envolée à minuit. Sauf si tu écris ton journal maintenant."),
        ReminderMessage("🔥 Ta série va s'éteindre", "Plus que quelques minutes avant minuit. Ta série de $d ne mérite pas de partir comme ça."),
    )
}

private fun withoutStreak(tone: ReminderTone): List<ReminderMessage> = when (tone) {
    ReminderTone.Friendly -> listOf(
        ReminderMessage("📝 Petit moment journal ?", "Comment s'est passée ta journée ? Deux minutes pour l'écrire."),
        ReminderMessage("🌙 C'est l'heure du journal", "Une humeur, quelques mots sur ta journée : c'est le premier jour d'une série 🔥"),
        ReminderMessage("✍️ Ton journal t'attend", "Raconte ta journée, même en une phrase 🙂"),
    )
    ReminderTone.Insistent -> listOf(
        ReminderMessage("👀 Toujours rien ?", "Ton journal est encore vide. Une phrase suffit."),
        ReminderMessage("⏰ Petit rappel (encore)", "Une humeur et une phrase sur ta journée. C'est tout."),
        ReminderMessage("📝 Le journal, c'est maintenant", "Plus tu attends, plus tu oublies ce qui s'est passé aujourd'hui."),
    )
    ReminderTone.PassiveAggressive -> listOf(
        ReminderMessage("🙂 Pas de pression", "Vraiment aucune. Ton journal est juste… vide."),
        ReminderMessage("😐 Je ne dis rien…", "…mais ton journal, lui, est toujours vide."),
        ReminderMessage("🫠 Tout va bien ?", "Le temps de scroller, tu l'as. Trois mots sur ta journée, non ?"),
    )
    ReminderTone.Dramatic -> listOf(
        ReminderMessage("🚨 Dernier appel", "Minuit approche et ton journal est vide. Cette journée va disparaître sans laisser de trace."),
        ReminderMessage("💔 Encore une journée oubliée ?", "Dans quelques minutes, il sera trop tard pour la raconter."),
        ReminderMessage("🕛 Minuit arrive", "Dernière chance d'écrire ta journée. Après, elle sera derrière toi, sans un mot."),
    )
}
