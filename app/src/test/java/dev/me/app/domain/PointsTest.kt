package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PointsTest {
    @Test
    fun `lit un entier seul`() {
        assertEquals(7, parsePoints("7"))
    }

    @Test
    fun `lit le premier entier d'une réponse bavarde`() {
        assertEquals(3, parsePoints("Je dirais 3 points, car c'est rapide."))
    }

    @Test
    fun `ramène le score dans les bornes`() {
        assertEquals(MAX_POINTS, parsePoints("42"))
        assertEquals(MIN_POINTS, parsePoints("0"))
    }

    @Test
    fun `renvoie null sans nombre`() {
        assertNull(parsePoints("difficile"))
    }
}
