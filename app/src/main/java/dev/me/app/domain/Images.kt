package dev.me.app.domain

/** Plus grand côté, en pixels, d'une photo du journal une fois importée. */
const val PHOTO_MAX_SIDE = 1600

/**
 * Sous-échantillonnage (puissance de 2) pour décoder une image de [width]×[height] sans descendre sous
 * [maxSide] px sur son plus grand côté : on décode moins de pixels, puis on ajuste avec [fitScale].
 */
fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
    var sample = 1
    while (maxOf(width, height) / (sample * 2) >= maxSide) sample *= 2
    return sample
}

/** Échelle (au plus 1) qui ramène le plus grand côté à [maxSide] px. */
fun fitScale(width: Int, height: Int, maxSide: Int): Float = minOf(1f, maxSide.toFloat() / maxOf(width, height))

/** Rotation en degrés d'une orientation EXIF (1 à 8) ; l'effet miroir des valeurs 2, 4, 5 et 7 est ignoré. */
fun exifRotation(orientation: Int): Int = when (orientation) {
    3, 4 -> 180
    5, 6 -> 90
    7, 8 -> 270
    else -> 0
}
