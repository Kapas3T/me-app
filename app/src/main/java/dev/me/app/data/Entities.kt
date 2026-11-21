package dev.me.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Un point quotidien : humeur, intention du jour, gratitude et note libre. Une entrée par jour. */
@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey val epochDay: Long,
    val mood: Int? = null,
    val intention: String = "",
    val gratitude: String = "",
    val note: String = "",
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
