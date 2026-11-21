package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomTasksTest {
    @Test
    fun `génère le nombre demandé de tâches distinctes aux points valides`() {
        val tasks = randomTasks(5, Random(42))
        assertEquals(5, tasks.size)
        assertEquals(5, tasks.map { it.first }.distinct().size)
        assertTrue(tasks.all { it.second in MIN_POINTS..MAX_POINTS })
    }

    @Test
    fun `ne dépasse pas le nombre d'exemples disponibles`() {
        assertTrue(randomTasks(1_000, Random(1)).size < 1_000)
    }
}
