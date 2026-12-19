package dev.me.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ImagesTest {
    @Test
    fun `sous-échantillonne sans passer sous la taille visée`() {
        assertEquals(2, sampleSize(4000, 3000, 1600))
        assertEquals(8, sampleSize(3000, 12800, 1600))
    }

    @Test
    fun `ne sous-échantillonne pas une petite image`() {
        assertEquals(1, sampleSize(1000, 800, 1600))
    }

    @Test
    fun `réduit le plus grand côté sans jamais agrandir`() {
        assertEquals(0.8f, fitScale(2000, 1000, 1600), 0.0001f)
        assertEquals(1f, fitScale(800, 600, 1600), 0.0001f)
    }

    @Test
    fun `lit la rotation EXIF`() {
        assertEquals(listOf(0, 0, 180, 180, 90, 90, 270, 270), (1..8).map(::exifRotation))
        assertEquals(0, exifRotation(0))
    }
}
