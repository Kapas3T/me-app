package dev.me.app.ui.journal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.me.app.data.DailyEntry
import dev.me.app.data.JournalPhoto
import dev.me.app.data.decodePhoto
import dev.me.app.domain.JournalField
import dev.me.app.ui.MoodPicker
import dev.me.app.ui.components.AutoSavedTextField
import dev.me.app.ui.components.DuoCard
import dev.me.app.ui.theme.Duo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Champs d'une journée, seulement ceux de [fields] (choisis avec ⚙️ dans le Journal) : le même éditeur sert
 * au mode Modifier du Journal et à la page Aujourd'hui. Les textes s'enregistrent tout seuls.
 * L'appelant ne le compose qu'une fois [entry] chargée (les champs s'initialisent à leur première composition).
 */
@Composable
fun DayEditor(
    entry: DailyEntry,
    photos: List<JournalPhoto>,
    fields: Set<JournalField>,
    photoFile: (JournalPhoto) -> File,
    onSave: ((DailyEntry) -> DailyEntry) -> Unit,
    onAddPhotos: () -> Unit,
    onDeletePhoto: (JournalPhoto) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        if (JournalField.Mood in fields) {
            MoodPicker(entry.mood, onSelect = { mood -> onSave { it.copy(mood = mood) } })
        }
        if (JournalField.Intention in fields) {
            LabeledField("🎯 Mon intention du jour", entry.intention) { text -> onSave { it.copy(intention = text) } }
        }
        if (JournalField.Note in fields) {
            LabeledField("📝 Comment s'est passée ma journée ?", entry.note) { text -> onSave { it.copy(note = text) } }
        }
        if (JournalField.Gratitude in fields) {
            LabeledField("🙏 Je suis reconnaissant·e pour…", entry.gratitude) { text -> onSave { it.copy(gratitude = text) } }
        }
        if (JournalField.Photos in fields) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("📷 Photos", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    photos.forEach { photo ->
                        key(photo.id) { PhotoThumb(photoFile(photo), 88.dp, onRemove = { onDeletePhoto(photo) }) }
                    }
                    DuoCard(Modifier.size(88.dp), onClick = onAddPhotos, contentPadding = PaddingValues(0.dp)) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Ajouter des photos",
                            tint = Duo.Blue,
                            modifier = Modifier.align(Alignment.Center).size(32.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledField(label: String, value: String, onSave: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        AutoSavedTextField(value, onSave, Modifier.fillMaxWidth())
    }
}

/** Vignette carrée ; avec [onRemove], une croix pour retirer la photo. */
@Composable
internal fun PhotoThumb(file: File, size: Dp, onClick: (() -> Unit)? = null, onRemove: (() -> Unit)? = null) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(null, file, px) {
        value = withContext(Dispatchers.IO) { decodePhoto(file, px)?.asImageBitmap() }
    }
    val noRipple = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (onClick != null) Modifier.clickable(noRipple, indication = null, onClick = onClick) else Modifier),
    ) {
        bitmap?.let { Image(it, contentDescription = "Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        if (onRemove != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(26.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .clickable(noRipple, indication = null, onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Retirer la photo", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
