package dev.me.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.me.app.ui.components.DuoToggle

/** Échelle d'humeur 1..5 partagée entre les écrans. */
val moodEmojis = listOf("😞", "😕", "😐", "🙂", "😄")

fun moodEmoji(mood: Int?): String = mood?.let { moodEmojis.getOrNull(it - 1) } ?: "·"

/** Les cinq smileys ; celui de [selected] est en bleu. */
@Composable
fun MoodPicker(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        moodEmojis.forEachIndexed { index, emoji ->
            val value = index + 1
            DuoToggle(
                selected = selected == value,
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                Text(emoji, fontSize = 28.sp, textAlign = TextAlign.Center)
            }
        }
    }
}
