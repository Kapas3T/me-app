package dev.me.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod { Week, Month, Year }

/** Jours (epochDay) de la période qui contient [today], décalée de [offset] périodes (-1 = la précédente). */
fun periodRange(period: StatsPeriod, today: Long, offset: Int): LongRange {
    val date = LocalDate.ofEpochDay(today)
    val start = when (period) {
        StatsPeriod.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset.toLong())
        StatsPeriod.Month -> date.withDayOfMonth(1).plusMonths(offset.toLong())
        StatsPeriod.Year -> date.withDayOfYear(1).plusYears(offset.toLong())
    }
    val next = when (period) {
        StatsPeriod.Week -> start.plusWeeks(1)
        StatsPeriod.Month -> start.plusMonths(1)
        StatsPeriod.Year -> start.plusYears(1)
    }
    return start.toEpochDay() until next.toEpochDay()
}

/** Une tâche vue par les stats : jours de création et de dépilage (null = encore dans la pile). */
data class TaskFact(val createdDay: Long, val doneDay: Long?, val points: Int, val projectId: Long?)

data class HabitFact(val id: Long, val createdDay: Long)

data class PeriodStats(
    /** Moyenne des humeurs notées (1 à 5), null si aucune. */
    val moodAverage: Double?,
    val moodDays: Int,
    val tasksDone: Int,
    /** Tâches créées dans la période et toujours dans la pile. */
    val tasksPending: Int,
    val habitChecks: Int,
    /** Cases d'habitude à cocher : un jour par habitude, de sa création (ou du début) jusqu'à aujourd'hui. */
    val habitExpected: Int,
    /** Points des tâches dépilées dans la période. */
    val pointsEarned: Int,
    /** Points de ces tâches archivés dans chaque projet. */
    val projectPoints: Map<Long, Int>,
) {
    /** Anneau humeur : la moyenne sur 5. */
    val moodProgress: Float get() = ((moodAverage ?: 0.0) / 5).toFloat()

    /** Anneau tâches et habitudes : ce qui est fait sur ce qui était à faire. */
    val completionProgress: Float
        get() {
            val todo = tasksDone + tasksPending + habitExpected
            return if (todo == 0) 0f else (tasksDone + habitChecks).toFloat() / todo
        }

    /** Part, dans l'anneau projets, des points gagnés qui vont au projet [projectId]. */
    fun projectShare(projectId: Long): Float =
        if (pointsEarned == 0) 0f else (projectPoints[projectId] ?: 0).toFloat() / pointsEarned
}

fun periodStats(
    range: LongRange,
    today: Long,
    moods: List<Pair<Long, Int>>,
    habits: List<HabitFact>,
    checks: List<Pair<Long, Long>>,
    tasks: List<TaskFact>,
): PeriodStats {
    val moodValues = moods.filter { it.first in range }.map { it.second }
    val lastDay = minOf(range.last, today)
    val habitDays = habits.associate { it.id to maxOf(range.first, it.createdDay)..lastDay }
    val done = tasks.filter { task -> task.doneDay?.let { it in range } == true }
    return PeriodStats(
        moodAverage = moodValues.takeIf { it.isNotEmpty() }?.average(),
        moodDays = moodValues.size,
        tasksDone = done.size,
        tasksPending = tasks.count { it.doneDay == null && it.createdDay in range },
        habitChecks = checks.count { (habitId, day) -> habitDays[habitId]?.contains(day) == true },
        habitExpected = habitDays.values.sumOf { days -> if (days.isEmpty()) 0 else (days.last - days.first + 1).toInt() },
        pointsEarned = done.sumOf { it.points },
        projectPoints = done.mapNotNull { task -> task.projectId?.let { it to task.points } }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.sum() }
            .filterValues { it > 0 },
    )
}
