package pt.weightwatcher.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workout_sessions", indices = [Index("startedAt")])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    /** null enquanto o treino está a decorrer. */
    val endedAt: Long? = null,
    val programId: String? = null,
    val dayName: String? = null,
    /** Exercícios planeados, codificados com [pt.weightwatcher.app.workout.PlanItem.encode]. */
    val plan: String? = null,
    val note: String? = null,
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [ForeignKey(entity = WorkoutSession::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exercise")],
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exercise: String,
    val weightKg: Double,
    val reps: Int,
    val timestamp: Long,
)

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun session(id: Long): WorkoutSession?

    @Query("SELECT * FROM workout_sets ORDER BY timestamp")
    fun observeAllSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_sets ORDER BY timestamp")
    suspend fun allSets(): List<WorkoutSet>

    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    suspend fun allSessions(): List<WorkoutSession>

    @Insert suspend fun insertSession(s: WorkoutSession): Long
    @Update suspend fun updateSession(s: WorkoutSession)
    @Delete suspend fun deleteSession(s: WorkoutSession)
    @Insert suspend fun insertSet(s: WorkoutSet): Long
    @Update suspend fun updateSet(s: WorkoutSet)
    @Delete suspend fun deleteSet(s: WorkoutSet)
}
