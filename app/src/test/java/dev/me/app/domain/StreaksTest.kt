package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StreaksTest {
    @Test
    fun `aucun jour coché donne zéro`() {
        assertEquals(0, currentStreak(emptySet(), today = 100))
    }

    @Test
    fun `compte les jours consécutifs jusqu'à aujourd'hui`() {
        assertEquals(3, currentStreak(setOf(98, 99, 100), today = 100))
    }

    @Test
    fun `la série d'hier compte tant qu'aujourd'hui n'est pas coché`() {
        assertEquals(2, currentStreak(setOf(98, 99), today = 100))
    }

    @Test
    fun `un trou casse la série`() {
        assertEquals(1, currentStreak(setOf(97, 98, 100), today = 100))
        assertEquals(0, currentStreak(setOf(97, 98), today = 100))
    }
}
