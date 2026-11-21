package dev.me.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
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

    @Upsert
    suspend fun upsert(entry: DailyEntry)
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
    @Query("SELECT * FROM tasks WHERE doneAt IS NULL ORDER BY createdAt DESC, id DESC")
    fun observeStack(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE doneAt IS NOT NULL ORDER BY doneAt DESC")
    fun observeDone(): Flow<List<Task>>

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

    @Query("UPDATE tasks SET doneAt = :at WHERE id = :id")
    suspend fun markDone(id: Long, at: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}
