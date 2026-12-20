package pt.weightwatcher.app.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.weightwatcher.app.AstraApp
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.MeasurementEntry
import pt.weightwatcher.app.data.MeasurementGuide
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.data.Repository
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.workout.PlanItem
import pt.weightwatcher.app.workout.ProgramDay
import pt.weightwatcher.app.suggestions.HealthySuggestions
import pt.weightwatcher.app.suggestions.SuggestionsResult
import java.io.File
import pt.weightwatcher.app.plan.WeekPlan
import pt.weightwatcher.app.plan.WeekStatus
import pt.weightwatcher.app.notify.ReminderSettings
import pt.weightwatcher.app.notify.Reminders
import pt.weightwatcher.app.update.Updater
import pt.weightwatcher.app.update.UpdateInfo
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val repo: Repository) : ViewModel() {
    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val settings: StateFlow<UserSettings> = repo.settings.state
    val weights: StateFlow<List<WeightEntry>> = repo.weights.observeAll().state(emptyList())
    val measurements: StateFlow<List<MeasurementEntry>> = repo.measurements.observeAll().state(emptyList())
    val guides: StateFlow<Map<String, MeasurementGuide>> =
        repo.measurements.observeGuides().map { l -> l.associateBy { it.type } }.state(emptyMap())
    val recentFoods: StateFlow<List<FoodEntry>> = repo.foods.observeRecentDistinct().state(emptyList())

    val today: StateFlow<List<FoodEntry>> = foodsForDay(LocalDate.now()).state(emptyList())

    fun foodsForDay(d: LocalDate): Flow<List<FoodEntry>> =
        repo.foods.observeRange(Dates.startOfDay(d), Dates.startOfDay(d.plusDays(1)))

    val suggestionDays = MutableStateFlow(14)
    val suggestions: StateFlow<SuggestionsResult?> = suggestionDays
        .flatMapLatest { days -> repo.foods.observeSince(Dates.startOfDay(LocalDate.now().minusDays(days.toLong() - 1))) }
        .combine(repo.settings.state) { foods, s -> HealthySuggestions.analyse(foods, s) }
        .state(null)

    val sessions: StateFlow<List<WorkoutSession>> = repo.workouts.observeSessions().state(emptyList())
    val workoutSets: StateFlow<List<WorkoutSet>> = repo.workouts.observeAllSets().state(emptyList())
    fun session(id: Long): Flow<WorkoutSession?> = repo.workouts.observeSession(id)

    fun startWorkout(programId: String?, day: ProgramDay?, onStarted: (Long) -> Unit) = viewModelScope.launch {
        val id = repo.workouts.insertSession(WorkoutSession(
            startedAt = System.currentTimeMillis(), programId = programId, dayName = day?.name,
            plan = day?.let { PlanItem.encode(it.items) },
        ))
        onStarted(id)
    }
    fun addExerciseToSession(id: Long, exercise: String) = viewModelScope.launch {
        val s = repo.workouts.session(id) ?: return@launch
        val plan = PlanItem.decode(s.plan)
        if (plan.none { it.exercise.equals(exercise, true) }) {
            repo.workouts.updateSession(s.copy(plan = PlanItem.encode(plan + PlanItem(exercise, 3, 8, 12))))
        }
    }
    fun addSet(sessionId: Long, exercise: String, weightKg: Double, reps: Int) = viewModelScope.launch {
        repo.workouts.insertSet(WorkoutSet(sessionId = sessionId, exercise = exercise, weightKg = weightKg, reps = reps, timestamp = System.currentTimeMillis()))
    }
    fun deleteSet(s: WorkoutSet) = viewModelScope.launch { repo.workouts.deleteSet(s) }
    fun finishWorkout(s: WorkoutSession) = viewModelScope.launch { repo.workouts.updateSession(s.copy(endedAt = System.currentTimeMillis())) }
    fun deleteSession(s: WorkoutSession) = viewModelScope.launch { repo.workouts.deleteSession(s) }

    fun addWeight(e: WeightEntry) = viewModelScope.launch { repo.weights.insert(e) }
    fun deleteWeight(e: WeightEntry) = viewModelScope.launch { repo.weights.delete(e) }
    fun addMeasurements(list: List<MeasurementEntry>) = viewModelScope.launch { repo.measurements.insertAll(list) }
    fun deleteMeasurement(e: MeasurementEntry) = viewModelScope.launch { repo.measurements.delete(e) }
    fun setGuidePhoto(t: MeasurementType, uri: Uri) = viewModelScope.launch { repo.setGuidePhoto(t, uri) }
    fun removeGuidePhoto(t: MeasurementType) = viewModelScope.launch { repo.removeGuidePhoto(t) }
    fun setGuideNotes(t: MeasurementType, notes: String) = viewModelScope.launch { repo.setGuideNotes(t, notes) }
    fun addFood(e: FoodEntry) = viewModelScope.launch { repo.foods.insert(e) }
    suspend fun food(id: Long): FoodEntry? = repo.foods.byId(id)
    fun deleteFood(e: FoodEntry) = viewModelScope.launch { repo.foods.delete(e) }
    fun saveSettings(s: UserSettings) = repo.settings.save(s)

    // --- Plano semanal ---
    /** Plano guardado, ou o sugerido a partir do programa e das metas enquanto não editas nenhum. */
    val plan: StateFlow<WeekPlan> = combine(repo.plan.plan, repo.settings.state, weights) { p, s, w ->
        p ?: WeekPlan.suggested(s, w.firstOrNull()?.weightKg)
    }.state(WeekPlan.suggested(repo.settings.state.value, null))
    val planCustomised: StateFlow<Boolean> = repo.plan.plan.map { it != null }.state(false)
    val cardioDone: StateFlow<Set<Long>> = repo.plan.cardioDone

    /** Semana a ver no ecrã Semana (segunda-feira). */
    val weekShown = MutableStateFlow(WeekPlan.weekStart())
    private val weekFoods = weekShown.flatMapLatest { st -> repo.foods.observeRange(Dates.startOfDay(st), Dates.startOfDay(st.plusDays(7))) }

    val week: StateFlow<WeekStatus?> = combine(
        combine(plan, weekShown, weekFoods) { p, st, f -> Triple(p, st, f) },
        weights, sessions, cardioDone,
    ) { (p, st, f), w, se, c -> WeekStatus.compute(p, st, LocalDate.now(), f, w, se, c) }.state(null)

    /** Semana atual (para o Início), independentemente da semana a ver no ecrã Semana. */
    private val thisWeekFoods = repo.foods.observeSince(Dates.startOfDay(WeekPlan.weekStart()))
    val thisWeek: StateFlow<WeekStatus?> = combine(
        combine(plan, thisWeekFoods) { p, f -> p to f }, weights, sessions, cardioDone,
    ) { (p, f), w, se, c -> WeekStatus.compute(p, WeekPlan.weekStart(), LocalDate.now(), f, w, se, c) }.state(null)

    fun savePlan(p: WeekPlan) = repo.plan.save(p)
    fun resetPlan() = repo.plan.reset()
    fun setCardio(d: LocalDate, done: Boolean) = repo.plan.setCardio(d, done)

    // --- Lembretes ---
    val reminders: StateFlow<ReminderSettings> = repo.reminders.state
    fun saveReminders(app: android.content.Context, s: ReminderSettings) {
        repo.reminders.save(s)
        Reminders.scheduleAll(app, s)
    }

    // --- Atualizações ---
    val update = MutableStateFlow<Updater.Check?>(null)
    val updateProgress = MutableStateFlow<Float?>(null)
    /** Verifica no arranque, no máximo uma vez a cada 12 horas. */
    fun autoCheckUpdate() {
        val s = repo.settings.state.value
        if (s.updateRepo.isBlank() || System.currentTimeMillis() - s.lastUpdateCheck < 12 * 3600_000L) return
        checkUpdate()
    }
    fun checkUpdate() = viewModelScope.launch {
        val s = repo.settings.state.value
        update.value = null
        val r = Updater.check(s.updateRepo)
        update.value = r
        if (r !is Updater.Check.Failed) repo.settings.save(repo.settings.state.value.copy(lastUpdateCheck = System.currentTimeMillis()))
    }
    fun installUpdate(ctx: android.content.Context, info: UpdateInfo) = viewModelScope.launch {
        if (!Updater.canInstall(ctx)) { Updater.openInstallPermission(ctx); return@launch }
        updateProgress.value = 0f
        try {
            val f = Updater.download(ctx, info) { updateProgress.value = it }
            Updater.install(ctx, f)
        } catch (e: java.io.IOException) {
            update.value = Updater.Check.Failed("Não consegui descarregar a versão ${info.version}.")
        } finally { updateProgress.value = null }
    }
    fun exportCsv(onDone: (File) -> Unit) = viewModelScope.launch { onDone(repo.exportCsv()) }

    companion object {
        val Factory = viewModelFactory {
            initializer { AppViewModel((this[APPLICATION_KEY] as AstraApp).repository) }
        }
    }
}
