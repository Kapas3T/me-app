package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JournalTreeTest {
    private fun day(text: String) = LocalDate.parse(text).toEpochDay()

    @Test
    fun `range par année, mois, semaine et jour, le plus récent d'abord`() {
        val tree = journalTree(listOf(day("2026-11-21"), day("2026-12-18"), day("2026-12-15"), day("2025-06-02")))

        assertEquals(listOf(2026, 2025), tree.map { it.year })
        assertEquals(listOf(12, 11), tree[0].months.map { it.month })
        val december = tree[0].months[0]
        assertEquals(1, december.weeks.size)
        assertEquals(51, december.weeks[0].weekNumber)
        assertEquals(day("2026-12-14"), december.weeks[0].monday)
        assertEquals(listOf(day("2026-12-18"), day("2026-12-15")), december.weeks[0].days)
        assertEquals(3, tree[0].dayCount)
    }

    @Test
    fun `une semaine à cheval sur deux mois apparaît dans chacun`() {
        val tree = journalTree(listOf(day("2026-11-30"), day("2026-12-01")))
        val (december, november) = tree[0].months

        assertEquals(listOf(day("2026-12-01")), december.weeks.single().days)
        assertEquals(listOf(day("2026-11-30")), november.weeks.single().days)
        assertEquals(day("2026-11-30"), december.weeks.single().monday)
        assertTrue(december.weeks.single().key != november.weeks.single().key)
    }

    @Test
    fun `numéro de semaine ISO autour du nouvel an`() {
        val tree = journalTree(listOf(day("2027-01-01")))
        assertEquals(53, tree.single().months.single().weeks.single().weekNumber)
    }

    @Test
    fun `les sections autour d'un jour sont celles de l'arbre`() {
        val today = day("2026-12-18")
        val tree = journalTree(listOf(today))
        val year = tree.single()
        val month = year.months.single()
        assertEquals(setOf(year.key, month.key, month.weeks.single().key), sectionsAround(today))
    }
}
