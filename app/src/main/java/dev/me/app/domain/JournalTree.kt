package dev.me.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/**
 * Semaine du journal (ISO, du lundi au dimanche), rangée dans un mois : une semaine à cheval sur deux mois
 * apparaît dans chacun, avec les jours de ce mois-là.
 */
data class JournalWeek(val key: String, val monday: Long, val weekNumber: Int, val days: List<Long>)

data class JournalMonth(val key: String, val year: Int, val month: Int, val weeks: List<JournalWeek>) {
    val dayCount: Int get() = weeks.sumOf { it.days.size }
}

data class JournalYear(val key: String, val year: Int, val months: List<JournalMonth>) {
    val dayCount: Int get() = months.sumOf { it.dayCount }
}

/** Range les jours (epochDay) par année, mois, semaine puis jour ; le plus récent d'abord à chaque niveau. */
fun journalTree(days: Collection<Long>): List<JournalYear> =
    days.distinct().sortedDescending().map(LocalDate::ofEpochDay)
        .groupBy { it.year }
        .map { (year, inYear) ->
            val months = inYear.groupBy { it.monthValue }.map { (month, inMonth) ->
                val weeks = inMonth.groupBy(::mondayOf).map { (monday, inWeek) ->
                    JournalWeek(
                        key = weekKey(year, month, monday),
                        monday = monday.toEpochDay(),
                        weekNumber = monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                        days = inWeek.map { it.toEpochDay() },
                    )
                }
                JournalMonth(monthKey(year, month), year, month, weeks)
            }
            JournalYear(yearKey(year), year, months)
        }

/** Clés des sections qui contiennent [day] : son année, son mois et sa semaine. */
fun sectionsAround(day: Long): Set<String> {
    val date = LocalDate.ofEpochDay(day)
    return setOf(yearKey(date.year), monthKey(date.year, date.monthValue), weekKey(date.year, date.monthValue, mondayOf(date)))
}

fun dayKey(day: Long): String = "d$day"

private fun yearKey(year: Int) = "y$year"

private fun monthKey(year: Int, month: Int) = "m$year-$month"

private fun weekKey(year: Int, month: Int, monday: LocalDate) = "w$year-$month-${monday.toEpochDay()}"

private fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
