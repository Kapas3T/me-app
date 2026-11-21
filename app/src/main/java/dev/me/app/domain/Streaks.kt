package dev.me.app.domain

/**
 * Nombre de jours consécutifs cochés jusqu'à [today] inclus.
 * Si aujourd'hui n'est pas encore coché, la série d'hier reste valable (on a encore la journée pour la prolonger).
 */
fun currentStreak(checkedDays: Set<Long>, today: Long): Int {
    var day = if (today in checkedDays) today else today - 1
    var streak = 0
    while (day in checkedDays) {
        streak++
        day--
    }
    return streak
}
