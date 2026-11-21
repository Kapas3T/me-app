package dev.me.app.ui

/** Échelle d'humeur 1..5 partagée entre les écrans. */
val moodEmojis = listOf("😞", "😕", "😐", "🙂", "😄")

fun moodEmoji(mood: Int?): String = mood?.let { moodEmojis.getOrNull(it - 1) } ?: "·"
