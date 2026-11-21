package dev.me.app.domain

/** Un point de la courbe d'avancement : cumul des points gagnés jusqu'au jour [epochDay] inclus. */
data class ProgressPoint(val epochDay: Long, val cumulative: Int)

/**
 * Cumul quotidien des points, de la veille du premier gain (à 0, pour que la courbe parte du bas)
 * jusqu'à [today]. Les jours sans activité sont présents (plateau), pour que l'axe du temps soit régulier.
 */
fun cumulativeByDay(gains: List<Pair<Long, Int>>, today: Long): List<ProgressPoint> {
    if (gains.isEmpty()) return emptyList()
    val perDay = gains.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
    val first = perDay.keys.min() - 1
    val last = maxOf(today, perDay.keys.max())
    var total = 0
    return (first..last).map { day ->
        total += perDay[day] ?: 0
        ProgressPoint(day, total)
    }
}
