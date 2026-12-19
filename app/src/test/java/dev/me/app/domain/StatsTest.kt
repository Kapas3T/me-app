package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private fun day(text: String) = LocalDate.parse(text).toEpochDay()
    private val today = day("2026-12-18") // un vendredi

    @Test
    fun `périodes en cours et précédentes`() {
        assertEquals(day("2026-12-14")..day("2026-12-20"), periodRange(StatsPeriod.Week, today, 0))
        assertEquals(day("2026-12-07")..day("2026-12-13"), periodRange(StatsPeriod.Week, today, -1))
        assertEquals(day("2026-11-01")..day("2026-11-30"), periodRange(StatsPeriod.Month, today, -1))
        assertEquals(day("2025-12-01")..day("2025-12-31"), periodRange(StatsPeriod.Month, today, -12))
        assertEquals(day("2026-01-01")..day("2026-12-31"), periodRange(StatsPeriod.Year, today, 0))
    }

    @Test
    fun `période vide`() {
        val stats = periodStats(periodRange(StatsPeriod.Week, today, 0), today, emptyList(), emptyList(), emptyList(), emptyList())
        assertNull(stats.moodAverage)
        assertEquals(0f, stats.moodProgress)
        assertEquals(0f, stats.completionProgress)
        assertEquals(0f, stats.projectShare(1))
    }

    @Test
    fun `humeur moyenne des jours de la période`() {
        val moods = listOf(day("2026-12-14") to 4, day("2026-12-15") to 5, day("2026-12-13") to 1)
        val stats = periodStats(periodRange(StatsPeriod.Week, today, 0), today, moods, emptyList(), emptyList(), emptyList())
        assertEquals(4.5, stats.moodAverage!!, 0.001)
        assertEquals(2, stats.moodDays)
        assertEquals(0.9f, stats.moodProgress, 0.001f)
    }

    @Test
    fun `habitudes attendues de leur création jusqu'à aujourd'hui`() {
        val habits = listOf(HabitFact(1, day("2026-01-01")), HabitFact(2, day("2026-12-17")), HabitFact(3, day("2026-12-25")))
        val checks = listOf(1L to day("2026-12-14"), 1L to day("2026-12-13"), 2L to day("2026-12-17"), 2L to day("2026-12-18"))
        val stats = periodStats(periodRange(StatsPeriod.Week, today, 0), today, emptyList(), habits, checks, emptyList())
        // Habitude 1 : du lundi 14 au vendredi 18 ; habitude 2 : du 17 au 18 ; habitude 3 : pas encore créée.
        assertEquals(7, stats.habitExpected)
        assertEquals(3, stats.habitChecks)
    }

    @Test
    fun `tâches dépilées, restantes et points des projets`() {
        val tasks = listOf(
            TaskFact(createdDay = day("2026-12-01"), doneDay = day("2026-12-15"), points = 5, projectId = 7),
            TaskFact(createdDay = day("2026-12-14"), doneDay = day("2026-12-16"), points = 3, projectId = null),
            TaskFact(createdDay = day("2026-12-16"), doneDay = null, points = 2, projectId = null),
            TaskFact(createdDay = day("2026-12-01"), doneDay = null, points = 4, projectId = null),
            TaskFact(createdDay = day("2026-12-01"), doneDay = day("2026-12-10"), points = 9, projectId = 7),
        )
        val habits = listOf(HabitFact(1, day("2026-12-18")))
        val checks = listOf(1L to day("2026-12-18"))
        val stats = periodStats(periodRange(StatsPeriod.Week, today, 0), today, emptyList(), habits, checks, tasks)

        assertEquals(2, stats.tasksDone)
        assertEquals(1, stats.tasksPending)
        assertEquals(8, stats.pointsEarned)
        assertEquals(mapOf(7L to 5), stats.projectPoints)
        assertEquals(5f / 8, stats.projectShare(7), 0.001f)
        // (2 tâches + 1 case) faites sur (2 + 1 tâches + 1 case) à faire.
        assertEquals(3f / 4, stats.completionProgress, 0.001f)
    }
}
