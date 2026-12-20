package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalStreakTest {
    @Test
    fun `une journée est complète avec une humeur et une note`() {
        assertTrue(isJournalComplete(mood = 3, note = "Bonne journée"))
        assertFalse(isJournalComplete(mood = null, note = "Bonne journée"))
        assertFalse(isJournalComplete(mood = 3, note = ""))
        assertFalse(isJournalComplete(mood = 3, note = "  \n"))
    }

    @Test
    fun `la date de complétion est posée la première fois que la journée est complète`() {
        assertEquals(12L, completionStamp(previous = null, complete = true, today = 12))
        assertNull(completionStamp(previous = null, complete = false, today = 12))
    }

    @Test
    fun `la date de complétion ne bouge plus une fois posée`() {
        assertEquals(10L, completionStamp(previous = 10, complete = true, today = 12))
        // Note effacée le temps de la réécrire : la date reste.
        assertEquals(10L, completionStamp(previous = 10, complete = false, today = 12))
    }

    @Test
    fun `une journée compte si elle est complétée le jour même ou le lendemain`() {
        assertTrue(countsForStreak(epochDay = 10, complete = true, completedOn = 10))
        assertTrue(countsForStreak(epochDay = 10, complete = true, completedOn = 11))
    }

    @Test
    fun `une journée complétée trop tard ne compte pas`() {
        assertFalse(countsForStreak(epochDay = 10, complete = true, completedOn = 12))
    }

    @Test
    fun `une journée incomplète ne compte pas`() {
        assertFalse(countsForStreak(epochDay = 10, complete = false, completedOn = 10))
        assertFalse(countsForStreak(epochDay = 10, complete = true, completedOn = null))
    }

    @Test
    fun `la série à sauver est celle qui finit avant-hier quand hier manque`() {
        assertEquals(3, streakAtStake(setOf(96L, 97L, 98L), today = 100))
    }

    @Test
    fun `rien à sauver si hier compte déjà`() {
        assertEquals(0, streakAtStake(setOf(98L, 99L), today = 100))
    }

    @Test
    fun `rien à sauver si avant-hier ne compte pas non plus`() {
        assertEquals(0, streakAtStake(setOf(95L, 96L, 97L), today = 100))
    }

    @Test
    fun `remplir aujourd'hui ne sauve pas hier`() {
        assertEquals(2, streakAtStake(setOf(97L, 98L, 100L), today = 100))
    }
}
