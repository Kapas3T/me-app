package dev.me.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.me.app.domain.countsForStreak
import dev.me.app.domain.isJournalComplete

/** Un point quotidien : humeur, intention du jour, gratitude et note libre. Une entrée par jour. */
@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey val epochDay: Long,
    val mood: Int? = null,
    val intention: String = "",
    val gratitude: String = "",
    val note: String = "",
    /** Jour (epochDay) où la journée est devenue complète pour la première fois ; voir `completionStamp`. */
    val completedOn: Long? = null,
)

/** Humeur choisie et « comment s'est passée ma journée » écrit. */
val DailyEntry.isComplete: Boolean get() = isJournalComplete(mood, note)

/** Jours qui comptent pour la série 🔥 du journal : complets, et complétés au plus tard le lendemain. */
fun List<DailyEntry>.countedDays(): Set<Long> =
    filter { countsForStreak(it.epochDay, it.isComplete, it.completedOn) }.mapTo(HashSet()) { it.epochDay }

/** Photo d'une journée du journal ; le fichier JPEG [fileName] est dans `filesDir/journal` (voir JournalPhotos). */
@Entity(tableName = "journal_photos", indices = [Index("epochDay")])
data class JournalPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val fileName: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
)

@Entity(
    tableName = "habit_checks",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("epochDay")],
)
data class HabitCheck(
    val habitId: Long,
    val epochDay: Long,
)

/** Un objectif vers lequel on archive des tâches dépilées. */
@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Couleur ARGB, choisie dans la palette des projets. */
    val color: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Une tâche de la pile. La pile se lit du plus récent (sommet) au plus ancien. */
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("projectId")],
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** null tant que l'estimation automatique n'a pas abouti. */
    val points: Int? = null,
    val autoPoints: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Renseigné quand la tâche est dépilée. */
    val doneAt: Long? = null,
    /** Projet auquel la tâche dépilée a été archivée. */
    val projectId: Long? = null,
    /** Rang dans la pile, le plus grand au sommet ; modifié quand on réordonne par glisser-déposer. */
    @ColumnInfo(defaultValue = "0") val stackOrder: Long = 0,
)
