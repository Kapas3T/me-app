package dev.me.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Database(
    entities = [DailyEntry::class, JournalPhoto::class, Habit::class, HabitCheck::class, Task::class, Project::class],
    version = 8,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = AppDatabase.DropHiddenColumn::class),
        AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8, spec = AppDatabase.StampCompletedDays::class),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailyEntryDao(): DailyEntryDao
    abstract fun journalPhotoDao(): JournalPhotoDao
    abstract fun habitDao(): HabitDao
    abstract fun taskDao(): TaskDao
    abstract fun projectDao(): ProjectDao

    /** La suppression d'une tâche grisée retire de nouveau ses points : plus besoin de masquer. */
    @DeleteColumn(tableName = "tasks", columnName = "hidden")
    class DropHiddenColumn : AutoMigrationSpec

    /**
     * Ajout de `completedOn` (série 🔥 du journal) : les journées déjà complètes comptent comme remplies à temps,
     * sinon la mise à jour effacerait la série. Même règle que `isJournalComplete` (humeur + note non vide).
     */
    class StampCompletedDays : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
            connection.execSQL(
                "UPDATE daily_entries SET completedOn = epochDay " +
                    "WHERE mood IS NOT NULL AND TRIM(note, ' ' || char(9) || char(10) || char(13)) <> ''",
            )
        }
    }

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "me.db").build()
    }
}
