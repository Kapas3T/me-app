package dev.me.app.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyEntryDao {
    @Query("SELECT * FROM daily_entries WHERE epochDay = :epochDay")
    fun observe(epochDay: Long): Flow<DailyEntry?>

    @Query("SELECT * FROM daily_entries ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<DailyEntry>>

    @Query("SELECT * FROM daily_entries WHERE epochDay = :epochDay")
    suspend fun get(epochDay: Long): DailyEntry?

    @Query("SELECT * FROM daily_entries")
    suspend fun getAll(): List<DailyEntry>

    @Upsert
    suspend fun upsert(entry: DailyEntry)
}

@Dao
interface JournalPhotoDao {
    @Query("SELECT * FROM journal_photos ORDER BY createdAt, id")
    fun observeAll(): Flow<List<JournalPhoto>>

    @Insert
    suspend fun insert(photo: JournalPhoto): Long

    @Query("DELETE FROM journal_photos WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY createdAt")
    fun observeActive(): Flow<List<Habit>>

    @Insert
    suspend fun insert(habit: Habit): Long

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM habit_checks")
    fun observeChecks(): Flow<List<HabitCheck>>

    @Insert
    suspend fun check(check: HabitCheck)

    @Query("DELETE FROM habit_checks WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun uncheck(habitId: Long, epochDay: Long)
}

@Dao
interface TaskDao {
    /** La pile, du sommet vers le bas : rang décroissant, puis la plus récente à rang égal. */
    @Query("SELECT * FROM tasks WHERE doneAt IS NULL ORDER BY stackOrder DESC, createdAt DESC, id DESC")
    fun observeStack(): Flow<List<Task>>

    @Query("SELECT COALESCE(MAX(stackOrder), 0) FROM tasks WHERE doneAt IS NULL")
    suspend fun maxStackOrder(): Long

    @Query("UPDATE tasks SET stackOrder = :order WHERE id = :id")
    suspend fun setStackOrder(id: Long, order: Long)

    /** [idsTopFirst] : la pile complète dans son nouvel ordre, sommet en premier. */
    @Transaction
    suspend fun reorderStack(idsTopFirst: List<Long>) {
        idsTopFirst.forEachIndexed { index, id -> setStackOrder(id, (idsTopFirst.size - index).toLong()) }
    }

    @Query("SELECT * FROM tasks WHERE doneAt IS NOT NULL ORDER BY doneAt DESC")
    fun observeDone(): Flow<List<Task>>

    /** Toutes les tâches, dans la pile ou dépilées (stats). */
    @Query("SELECT * FROM tasks")
    fun observeAll(): Flow<List<Task>>

    @Query("SELECT COALESCE(SUM(points), 0) FROM tasks WHERE doneAt IS NOT NULL")
    fun observeTotalPoints(): Flow<Int>

    @Query("SELECT COALESCE(SUM(points), 0) FROM tasks WHERE doneAt >= :since")
    fun observePointsSince(since: Long): Flow<Int>

    @Insert
    suspend fun insert(task: Task): Long

    @Query("UPDATE tasks SET title = :title WHERE id = :id")
    suspend fun setTitle(id: Long, title: String)

    @Query("UPDATE tasks SET points = :points, autoPoints = :auto WHERE id = :id")
    suspend fun setPoints(id: Long, points: Int, auto: Boolean)

    @Query("UPDATE tasks SET projectId = :projectId WHERE id = :id")
    suspend fun setProject(id: Long, projectId: Long?)

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND doneAt IS NOT NULL ORDER BY doneAt DESC")
    fun observeArchived(projectId: Long): Flow<List<Task>>

    @Query("UPDATE tasks SET doneAt = :at WHERE id = :id")
    suspend fun markDone(id: Long, at: Long = System.currentTimeMillis())

    /** Les points de la tâche quittent le score. */
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

data class ProjectSummary(
    @Embedded val project: Project,
    val points: Int,
    val taskCount: Int,
)

@Dao
interface ProjectDao {
    @Query(
        """
        SELECT p.*, COALESCE(SUM(t.points), 0) AS points, COUNT(t.id) AS taskCount
        FROM projects p LEFT JOIN tasks t ON t.projectId = p.id AND t.doneAt IS NOT NULL
        GROUP BY p.id ORDER BY p.createdAt DESC
        """,
    )
    fun observeSummaries(): Flow<List<ProjectSummary>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observe(id: Long): Flow<Project?>

    @Insert
    suspend fun insert(project: Project): Long

    @Update
    suspend fun update(project: Project)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: Long)
}
