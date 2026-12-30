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

    /** Copia a fotografia escolhida para o armazenamento privado da app e associa-a ao tipo de medida. Devolve false se não a conseguiu ler. */
    suspend fun setGuidePhoto(type: MeasurementType, source: Uri) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "guides").apply { mkdirs() }
        val target = File(dir, "${type.name}_${System.currentTimeMillis()}.jpg")
        try {
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { input.copyTo(it) }
            } ?: return@withContext false
        } catch (e: Exception) { // ficheiro apagado, foto só na nuvem e sem rede, permissão retirada...
            target.delete()
            return@withContext false
        }
        val old = measurements.guide(type.name)
        old?.photoPath?.let { File(it).delete() }
        measurements.upsertGuide((old ?: MeasurementGuide(type.name)).copy(photoPath = target.absolutePath))
        File(context.cacheDir, "camera").listFiles()?.forEach { it.delete() }
        true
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
        // vírgula decimal e BOM: é o que o Excel em português precisa para ler os números e os acentos
        fun n(d: Double?) = d?.let { java.math.BigDecimal(it.toString()).stripTrailingZeros().toPlainString().replace('.', ',') } ?: ""
        fun q(s: String?) = "\"" + (s ?: "").replace("\"", "\"\"") + "\""
        f.bufferedWriter().use { w ->
            w.write("\uFEFFtipo;data;nome;valor;unidade;extra\n")
            weights.all().forEach {
                w.write("peso;${Dates.isoDateTime(it.timestamp)};${q(it.source)};${n(it.weightKg)};kg;${q("gordura=${n(it.bodyFatPct)} agua=${n(it.waterPct)} musculo=${n(it.musclePct)} visceral=${n(it.visceralFat)} ${it.note ?: ""}".trim())}\n")
            }
            measurements.all().forEach {
                w.write("medida;${Dates.isoDateTime(it.timestamp)};${q(MeasurementType.of(it.type)?.label ?: it.type)};${n(it.valueCm)};cm;\n")
            }
            val sessions = workouts.allSessions().associateBy { it.id }
            workouts.allSets().forEach {
                w.write("treino;${Dates.isoDateTime(it.timestamp)};${q(it.exercise)};${n(it.weightKg)};kg;${q("${it.reps} reps ${sessions[it.sessionId]?.dayName ?: ""}")}\n")
            }
            foods.all().forEach {
                w.write("alimento;${Dates.isoDateTime(it.timestamp)};${q(it.name)};${it.calories};kcal;${q("${Meal.of(it.meal).label} P=${n(it.proteinG)} HC=${n(it.carbsG)} G=${n(it.fatG)} ${it.quantity ?: ""}")}\n")
            }
        }
        f
    }
}
