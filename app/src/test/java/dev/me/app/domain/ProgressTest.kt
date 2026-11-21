package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTest {
    @Test
    fun `aucun gain donne une courbe vide`() {
        assertEquals(emptyList<ProgressPoint>(), cumulativeByDay(emptyList(), today = 10))
    }

    @Test
    fun `part de zéro la veille, cumule et comble les jours sans activité`() {
        val result = cumulativeByDay(listOf(5L to 3, 5L to 2, 7L to 4), today = 8)
        assertEquals(
            listOf(ProgressPoint(4, 0), ProgressPoint(5, 5), ProgressPoint(6, 5), ProgressPoint(7, 9), ProgressPoint(8, 9)),
            result,
        )
    }
}
