package pt.weightwatcher.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class Repository(private val context: Context, val db: AppDatabase, val settings: SettingsStore) {
    val plan = pt.weightwatcher.app.plan.PlanStore(context)
    val reminders = pt.weightwatcher.app.notify.ReminderStore(context)
    val weights = db.weightDao()
    val measurements = db.measurementDao()
    val foods = db.foodDao()
    val workouts = db.workoutDao()

    /** Copia a fotografia escolhida para o armazenamento privado da app e associa-a ao tipo de medida. */
    suspend fun setGuidePhoto(type: MeasurementType, source: Uri) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "guides").apply { mkdirs() }
        val target = File(dir, "${type.name}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(source)?.use { input ->
            target.outputStream().use { input.copyTo(it) }
        } ?: return@withContext
        val old = measurements.guide(type.name)
        old?.photoPath?.let { File(it).delete() }
        measurements.upsertGuide((old ?: MeasurementGuide(type.name)).copy(photoPath = target.absolutePath))
    }

    suspend fun removeGuidePhoto(type: MeasurementType) = withContext(Dispatchers.IO) {
        val old = measurements.guide(type.name) ?: return@withContext
        old.photoPath?.let { File(it).delete() }
        measurements.upsertGuide(old.copy(photoPath = null))
    }

    suspend fun setGuideNotes(type: MeasurementType, notes: String) {
        val old = measurements.guide(type.name) ?: MeasurementGuide(type.name)
        measurements.upsertGuide(old.copy(notes = notes.ifBlank { null }))
    }

    /** Exporta todos os registos num CSV (cópia de segurança / Excel). */
    suspend fun exportCsv(): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "export").apply { mkdirs() }
        val f = File(dir, "astra_${java.time.LocalDate.now()}.csv")
        fun q(s: String?) = "\"" + (s ?: "").replace("\"", "\"\"") + "\""
        f.bufferedWriter().use { w ->
            w.write("tipo;data;nome;valor;unidade;extra\n")
            weights.all().forEach {
                w.write("peso;${Dates.isoDateTime(it.timestamp)};${q(it.source)};${it.weightKg};kg;${q("gordura=${it.bodyFatPct ?: ""} agua=${it.waterPct ?: ""} musculo=${it.musclePct ?: ""}")}\n")
            }
            measurements.all().forEach {
                w.write("medida;${Dates.isoDateTime(it.timestamp)};${q(MeasurementType.of(it.type)?.label ?: it.type)};${it.valueCm};cm;\n")
            }
            val sessions = workouts.allSessions().associateBy { it.id }
            workouts.allSets().forEach {
                w.write("treino;${Dates.isoDateTime(it.timestamp)};${q(it.exercise)};${it.weightKg};kg;${q("${it.reps} reps ${sessions[it.sessionId]?.dayName ?: ""}")}\n")
            }
            foods.all().forEach {
                w.write("alimento;${Dates.isoDateTime(it.timestamp)};${q(it.name)};${it.calories};kcal;${q("${Meal.of(it.meal).label} P=${it.proteinG ?: ""} HC=${it.carbsG ?: ""} G=${it.fatG ?: ""} ${it.quantity ?: ""}")}\n")
            }
        }
        f
    }
}
