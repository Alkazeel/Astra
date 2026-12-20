package pt.weightwatcher.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Origem de um registo. Preparado para a futura sincronização com a balança Bluetooth. */
object Sources {
    const val MANUAL = "manual"
    /** Ex.: "bluetooth:MI_SCALE2:AA:BB:CC:DD:EE:FF" */
    fun bluetooth(deviceId: String) = "bluetooth:$deviceId"
}

@Entity(tableName = "weight_entries", indices = [Index("timestamp")])
data class WeightEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val weightKg: Double,
    // Campos de composição corporal que as balanças Bluetooth costumam enviar (opcionais).
    val bodyFatPct: Double? = null,
    val waterPct: Double? = null,
    val musclePct: Double? = null,
    val boneMassKg: Double? = null,
    val visceralFat: Double? = null,
    val source: String = Sources.MANUAL,
    val note: String? = null,
)

@Entity(tableName = "measurements", indices = [Index("type"), Index("timestamp")])
data class MeasurementEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    /** Nome do [MeasurementType]. */
    val type: String,
    val valueCm: Double,
    val note: String? = null,
)

/** Fotografia de referência (onde tirar a medida) e notas pessoais por tipo de medida. */
@Entity(tableName = "measurement_guides")
data class MeasurementGuide(
    @PrimaryKey val type: String,
    val photoPath: String? = null,
    val notes: String? = null,
)

@Entity(tableName = "food_entries", indices = [Index("timestamp")])
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    /** Nome do [Meal]. */
    val meal: String,
    val name: String,
    val calories: Int,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val quantity: String? = null,
)

enum class Meal(val label: String, val usualHour: Int) {
    PEQUENO_ALMOCO("Pequeno-almoço", 8),
    ALMOCO("Almoço", 13),
    LANCHE("Lanche", 16),
    JANTAR("Jantar", 20),
    SNACK("Snack / outro", 17);

    companion object {
        fun of(name: String) = entries.firstOrNull { it.name == name } ?: SNACK
        fun forNow(hour: Int) = when (hour) {
            in 5..10 -> PEQUENO_ALMOCO
            in 11..14 -> ALMOCO
            in 15..18 -> LANCHE
            in 19..22 -> JANTAR
            else -> SNACK
        }
    }
}

enum class MeasurementType(val label: String, val howTo: String, /** posição vertical (0 = topo da cabeça, 1 = pés) */ val bodyY: Float, val bodyWidth: Float) {
    PESCOCO("Pescoço", "Logo abaixo da maçã de Adão, com a fita ligeiramente inclinada para baixo à frente. Olha em frente e não contraias.", 0.165f, 0.13f),
    PEITO("Peito", "Na linha dos mamilos, com os braços relaxados ao lado do corpo, no final de uma expiração normal.", 0.27f, 0.34f),
    BRACO("Braço", "No ponto mais largo do bíceps, a meio entre o ombro e o cotovelo, com o braço relaxado. Usa sempre o mesmo braço.", 0.32f, 0.10f),
    CINTURA("Cintura", "No ponto mais estreito do tronco, normalmente 2 a 3 cm acima do umbigo. Não encolhas a barriga.", 0.39f, 0.27f),
    ABDOMEN("Abdómen", "Na linha do umbigo, em pé e relaxado, no final de uma expiração normal.", 0.44f, 0.30f),
    ANCA("Anca", "No ponto mais largo dos glúteos, com os pés juntos.", 0.51f, 0.34f),
    COXA("Coxa", "No ponto mais largo da coxa, logo abaixo do glúteo. Usa sempre a mesma perna.", 0.60f, 0.15f),
    GEMEO("Gémeo", "No ponto mais largo da barriga da perna, em pé com o peso distribuído pelos dois pés.", 0.80f, 0.11f);

    companion object {
        fun of(name: String) = entries.firstOrNull { it.name == name }
    }
}
