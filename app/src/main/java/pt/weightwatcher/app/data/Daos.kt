package pt.weightwatcher.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<WeightEntry>>

    @Query("SELECT * FROM weight_entries ORDER BY timestamp DESC")
    suspend fun all(): List<WeightEntry>

    @Insert
    suspend fun insert(entry: WeightEntry): Long

    @Delete
    suspend fun delete(entry: WeightEntry)
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MeasurementEntry>>

    @Query("SELECT * FROM measurements ORDER BY timestamp DESC")
    suspend fun all(): List<MeasurementEntry>

    @Insert
    suspend fun insertAll(entries: List<MeasurementEntry>)

    @Delete
    suspend fun delete(entry: MeasurementEntry)

    @Query("SELECT * FROM measurement_guides")
    fun observeGuides(): Flow<List<MeasurementGuide>>

    @Query("SELECT * FROM measurement_guides WHERE type = :type")
    suspend fun guide(type: String): MeasurementGuide?

    @Upsert
    suspend fun upsertGuide(guide: MeasurementGuide)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entries WHERE timestamp >= :from AND timestamp < :to ORDER BY timestamp")
    fun observeRange(from: Long, to: Long): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries WHERE timestamp >= :from ORDER BY timestamp DESC")
    fun observeSince(from: Long): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries ORDER BY timestamp DESC")
    suspend fun all(): List<FoodEntry>

    @Query("SELECT * FROM food_entries WHERE timestamp >= :from AND timestamp < :to ORDER BY timestamp")
    suspend fun range(from: Long, to: Long): List<FoodEntry>

    /** Último registo de cada alimento diferente (para sugerir ao escrever). */
    @Query("SELECT * FROM food_entries WHERE id IN (SELECT MAX(id) FROM food_entries GROUP BY LOWER(name)) ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentDistinct(): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries WHERE id = :id")
    suspend fun byId(id: Long): FoodEntry?

    /** REPLACE: com o mesmo id, atualiza o registo existente (usado ao editar). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FoodEntry): Long

    @Delete
    suspend fun delete(entry: FoodEntry)
}
