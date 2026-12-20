package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RemindersTest {
    private fun at(hour: Int, minute: Int = 0) = hour * 60 + minute

    @Test
    fun `les rappels du soir se rapprochent de minuit`() {
        assertEquals(listOf(at(20), at(22), at(23), at(23, 30), at(23, 45)), eveningReminderMinutes(at(20)))
        assertEquals(listOf(at(21), at(22, 30), at(23, 15), at(23, 35), at(23, 45)), eveningReminderMinutes(at(21)))
        assertEquals(listOf(at(22), at(23), at(23, 30), at(23, 45)), eveningReminderMinutes(at(22)))
    }

    @Test
    fun `une heure tardive ne donne qu'un rappel`() {
        assertEquals(listOf(at(23, 50)), eveningReminderMinutes(at(23, 50)))
        assertEquals(listOf(at(23, 59)), eveningReminderMinutes(at(23, 59)))
    }

    @Test
    fun `les rappels sont croissants et le dernier tombe au plus tard à 23h45`() {
        for (first in 0 until at(23, 45) step 7) {
            val times = eveningReminderMinutes(first)
            assertEquals(first, times.first())
            assertTrue("$first : $times", times.zipWithNext().all { (a, b) -> b > a })
            assertTrue("$first : $times", times.last() <= at(23, 45))
            assertTrue("$first : $times", times.drop(1).all { it % 5 == 0 })
        }
    }

    @Test
    fun `le ton monte du premier au dernier rappel`() {
        val tones = List(5) { eveningTone(it, 5) }
        assertEquals(
            listOf(ReminderTone.Friendly, ReminderTone.Insistent, ReminderTone.Insistent, ReminderTone.PassiveAggressive, ReminderTone.Dramatic),
            tones,
        )
        assertEquals(listOf(ReminderTone.Friendly, ReminderTone.Dramatic), List(2) { eveningTone(it, 2) })
    }

    @Test
    fun `un rappel unique est le dernier appel`() {
        assertEquals(ReminderTone.Dramatic, eveningTone(0, 1))
    }

    @Test
    fun `beaucoup de rappels passent par tous les tons dans l'ordre`() {
        val tones = List(8) { eveningTone(it, 8) }
        assertEquals(ReminderTone.entries.toList(), tones.distinct())
        assertTrue(tones.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `le prochain rappel est le suivant de la journée`() {
        val day = LocalDate.of(2026, 12, 20)
        assertEquals(day.atTime(9, 0), nextReminderTime(day.atTime(8, 0), evening = at(20), morning = at(9)))
        assertEquals(day.atTime(20, 0), nextReminderTime(day.atTime(9, 0), evening = at(20), morning = at(9)))
        assertEquals(day.atTime(23, 30), nextReminderTime(day.atTime(23, 10), evening = at(20), morning = at(9)))
    }

    @Test
    fun `après le dernier rappel, le prochain est demain matin`() {
        val day = LocalDate.of(2026, 12, 20)
        assertEquals(day.plusDays(1).atTime(9, 0), nextReminderTime(day.atTime(23, 45), evening = at(20), morning = at(9)))
    }

    @Test
    fun `le rappel du matin peut tomber en même temps qu'un rappel du soir`() {
        val time = LocalDateTime.of(2026, 12, 20, 22, 0)
        val slots = remindersAt(time, evening = at(20), morning = at(22))
        assertEquals(2, slots.size)
        assertTrue(slots.any { it is ReminderSlot.Morning })
        assertTrue(slots.any { it is ReminderSlot.Evening && it.index == 1 })
    }

    @Test
    fun `aucun rappel à une heure qui n'est pas prévue`() {
        assertTrue(remindersAt(LocalDateTime.of(2026, 12, 20, 21, 0), evening = at(20), morning = at(9)).isEmpty())
    }

    @Test
    fun `les messages du soir parlent de la série`() {
        ReminderTone.entries.forEach { tone ->
            repeat(6) { variant ->
                val message = eveningMessage(tone, streak = 12, variant = variant)
                assertTrue("$tone $variant : $message", "12 jours" in message.text || "12 jours" in message.title)
            }
        }
    }

    @Test
    fun `sans série, les messages ne parlent pas de zéro jour`() {
        ReminderTone.entries.forEach { tone ->
            repeat(6) { variant ->
                val message = eveningMessage(tone, streak = 0, variant = variant)
                assertFalse("$tone $variant : $message", "0 jour" in message.text || "0 jour" in message.title)
                assertTrue(message.title.isNotBlank() && message.text.isNotBlank())
            }
        }
    }

    @Test
    fun `une série d'un jour est au singulier`() {
        repeat(6) { variant ->
            val message = morningMessage(streak = 1, variant = variant)
            assertTrue(message.text, "1 jour" in message.text && "1 jours" !in message.text)
        }
    }

    @Test
    fun `deux rappels du même ton dans la soirée ont des messages différents`() {
        val day = 20_000L
        ReminderTone.entries.forEach { tone ->
            assertTrue(eveningMessage(tone, 5, reminderVariant(day, 1)) != eveningMessage(tone, 5, reminderVariant(day, 2)))
        }
    }

    @Test
    fun `les heures s'affichent sur 24 heures`() {
        assertEquals("09:05", formatMinuteOfDay(at(9, 5)))
        assertEquals("23:45", formatMinuteOfDay(at(23, 45)))
    }
}
