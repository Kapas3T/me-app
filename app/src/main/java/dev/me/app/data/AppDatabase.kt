package dev.me.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [DailyEntry::class, JournalPhoto::class, Habit::class, HabitCheck::class, Task::class, Project::class],
    version = 7,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = AppDatabase.DropHiddenColumn::class),
        AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7),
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

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "me.db").build()
    }
}
