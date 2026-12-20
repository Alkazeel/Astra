package pt.weightwatcher.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import pt.weightwatcher.app.data.AppDatabase

/** Quem já tem a v1 instalada tem de manter os registos ao atualizar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class MigrationTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun v1ToV2KeepsData() {
        helper.createDatabase("mig.db", 1).apply {
            execSQL("INSERT INTO weight_entries (timestamp, weightKg, source) VALUES (1, 92.4, 'manual')")
            execSQL("INSERT INTO food_entries (timestamp, meal, name, calories) VALUES (1, 'JANTAR', 'Francesinha', 1200)")
            close()
        }
        val db = helper.runMigrationsAndValidate("mig.db", 2, true)
        db.query("SELECT weightKg FROM weight_entries").use { c -> c.moveToFirst(); assertEquals(92.4, c.getDouble(0), 0.0) }
        db.query("SELECT COUNT(*) FROM food_entries").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.execSQL("INSERT INTO workout_sessions (startedAt) VALUES (5)")
        db.execSQL("INSERT INTO workout_sets (sessionId, exercise, weightKg, reps, timestamp) VALUES (1, 'Leg press', 100, 10, 6)")
    }
}
