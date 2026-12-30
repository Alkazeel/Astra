package pt.weightwatcher.app.ui.screens

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import pt.weightwatcher.app.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.data.clean
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.ui.rememberBack
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.ChartPoint
import pt.weightwatcher.app.ui.components.ConfirmDelete
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.LineChart
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.StatRow
import pt.weightwatcher.app.workout.ExerciseLibrary
import pt.weightwatcher.app.workout.Level
import pt.weightwatcher.app.ui.components.ListHeader
import pt.weightwatcher.app.ui.components.Pill
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.LevelColors
import pt.weightwatcher.app.ui.theme.LocalDark
import pt.weightwatcher.app.ui.theme.color
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import pt.weightwatcher.app.workout.PlanItem
import pt.weightwatcher.app.workout.Program
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import pt.weightwatcher.app.workout.e1rm
import pt.weightwatcher.app.workout.kg
import pt.weightwatcher.app.suggestions.normalized
import pt.weightwatcher.app.workout.label

fun exerciseRoute(name: String) = "workout/exercise/" + Uri.encode(name)

private fun minutes(s: WorkoutSession) = ((s.endedAt ?: System.currentTimeMillis()) - s.startedAt) / 60_000

private fun duration(min: Long) = if (min >= 60) "${min / 60} h ${min % 60} min" else "$min min"

// ---------------------------------------------------------------- Início do treino

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutScreen(vm: AppViewModel, nav: NavHostController) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val sets by vm.workoutSets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val program = Programs.byId(settings.activeProgramId)
    val next = Progress.nextDay(program, sessions)
    val active = sessions.firstOrNull { it.endedAt == null }
    val recordIds = remember(sets) { Progress.recordIds(sets) }
    val open: (Long) -> Unit = { nav.navigate("workout/session/$it") }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Treino") },
            actions = { IconButton(onClick = { nav.navigate("workout/records") }) { Icon(Icons.Default.EmojiEvents, "Recordes") } },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (active != null) item {
                pt.weightwatcher.app.ui.components.HeroCard(Modifier.clickable { open(active.id) }, brush = TreinoGradient) {
                    Text("TREINO EM CURSO", style = pt.weightwatcher.app.ui.theme.OverlineStyle, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
                    Text(active.dayName ?: "Treino livre", style = MaterialTheme.typography.headlineSmall, color = androidx.compose.ui.graphics.Color.White)
                    Text("${duration(minutes(active))} · ${sets.count { it.sessionId == active.id }} séries", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f))
                    Button(onClick = { open(active.id) }, colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.ui.graphics.Color.White, contentColor = Color(0xFFB8233F))) { Text("Continuar") }
                }
            } else item {
                SectionCard("Próximo treino recomendado", icon = Icons.Default.FitnessCenter, accent = Area.TREINO.color()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LevelPill(program.level)
                        Text("${program.name} · ${next.name}", style = MaterialTheme.typography.titleSmall, color = Area.TREINO.color())
                    }
                    next.items.forEach { it ->
                        val last = Progress.statsFor(it.exercise, sets).lastSets
                        val sug = Progress.suggest(it.exercise, it, last)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(it.exercise, Modifier.weight(1f).padding(end = 10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(it.target, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                                sug.weightKg?.takeIf { w -> w > 0 }?.let { w ->
                                    Text(w.kg(), style = MaterialTheme.typography.labelMedium, color = Area.TREINO.color(), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.startWorkout(program.id, next, open) }, colors = ButtonDefaults.buttonColors(containerColor = Area.TREINO.color())) {
                            Icon(Icons.Default.PlayArrow, null); Text(" Começar")
                        }
                        OutlinedButton(onClick = { vm.startWorkout(null, null, open) }) { Text("Treino livre", maxLines = 1, softWrap = false) }
                    }
                    TextButton(onClick = { nav.navigate("workout/programs") }) { Text("Mudar programa") }
                }
            }
            item { ListHeader("Programas por nível", Programs.all.size, Area.TREINO.color()) }
            item {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Level.entries.forEach { l ->
                        LevelCard(l, Modifier.weight(1f).fillMaxHeight(), current = program.level == l) { nav.navigate("workout/programs?level=${l.name}") }
                    }
                }
            }
            item {
                val weekSessions = sessions.filter { it.startedAt >= Progress.weekStart() && it.endedAt != null }
                val weekSets = sets.filter { s -> weekSessions.any { it.id == s.sessionId } }
                SectionCard("Esta semana", icon = Icons.Default.CalendarMonth, accent = Area.TREINO.color()) {
                    StatRow(
                        "Treinos" to "${weekSessions.size}/${program.daysPerWeek}",
                        "Séries" to "${weekSets.size}",
                        "Volume" to "${(weekSets.sumOf { it.weightKg * it.reps } / 1000).fmt(1)} t",
                        "kcal" to "~${weekSessions.sumOf { Progress.kcal(minutes(it), weights.firstOrNull()?.weightKg) }}",
                    )
                    LinearProgressIndicator(progress = { (weekSessions.size.toFloat() / program.daysPerWeek).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(),
                        color = Area.TREINO.color(), trackColor = Area.TREINO.color().copy(alpha = 0.15f))
                }
            }
            val done = sessions.filter { it.endedAt != null }
            val bySession = sets.groupBy { it.sessionId }
            if (done.isNotEmpty()) item { ListHeader("Histórico", done.size, Area.TREINO.color()) }
            items(done, key = { it.id }) { s ->
                val ss = bySession[s.id].orEmpty()
                val prs = ss.count { it.id in recordIds }
                val c = Area.TREINO.color()
                Card(
                    Modifier.fillMaxWidth().clickable { open(s.id) }, shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        pt.weightwatcher.app.ui.components.DateBadge(s.startedAt, c)
                        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(s.dayName ?: "Treino livre", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${duration(minutes(s))} · ${ss.map { it.exercise }.distinct().size} exercícios · ${ss.size} séries",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Pill("${ss.sumOf { it.weightKg * it.reps }.fmt(0)} kg", c)
                                if (prs > 0) Pill("🏆 $prs recorde${if (prs > 1) "s" else ""}", Area.SUGESTOES.color())
                            }
                        }
                    }
                }
            }
            item {
                Text("Para perder peso: treino de força 3×/semana para manter o músculo, 8 000–10 000 passos por dia e o défice calórico na alimentação.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------- Treino em curso / detalhe de sessão

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionScreen(vm: AppViewModel, nav: NavHostController, id: Long) {
    val session by remember(id) { vm.session(id) }.collectAsState(initial = null)
    val all by vm.workoutSets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    val s = session ?: return
    val sets = remember(all, id) { all.filter { it.sessionId == id } }
    val plan = PlanItem.decode(s.plan)
    val exercises = (plan.map { it.exercise } + sets.map { it.exercise }).distinctBy { it.normalized() }
    val running = s.endedAt == null
    var picking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var restUntil by rememberSaveable { mutableLongStateOf(0L) }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Column {
                    Text(s.dayName ?: "Treino livre", maxLines = 1)
                    if (running) ElapsedText(s.startedAt)
                    else Text("${Dates.day(s.startedAt)} · ${duration(minutes(s))}", style = MaterialTheme.typography.bodySmall)
                }
            },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            actions = {
                if (running) TextButton(onClick = {
                    if (sets.isEmpty()) vm.deleteSession(s) else vm.finishWorkout(s)
                    back()
                }) { Text("Terminar") }
                else IconButton(onClick = { deleting = true }) { Icon(Icons.Default.DeleteOutline, "Apagar treino") }
            },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (running && restUntil > 0) item { RestCard(restUntil) { restUntil = it } }
            if (!running) item {
                StatRow(
                    "Séries" to "${sets.size}",
                    "Volume" to "${sets.sumOf { it.weightKg * it.reps }.fmt(0)} kg",
                    "kcal" to "~${Progress.kcal(minutes(s), weights.firstOrNull()?.weightKg)}",
                )
            }
            if (exercises.isEmpty()) item {
                Text("Adiciona o primeiro exercício para começar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(exercises, key = { it }) { ex ->
                ExerciseCard(
                    vm = vm, sessionId = id, exercise = ex, plan = plan.firstOrNull { Progress.same(it.exercise, ex) },
                    sessionSets = sets.filter { Progress.same(it.exercise, ex) }.sortedBy { it.timestamp },
                    all = all, editable = true,
                    onLogged = { if (running) restUntil = System.currentTimeMillis() + settings.restSeconds * 1000L },
                    onOpen = { nav.navigate(exerciseRoute(ex)) },
                )
            }
            item {
                FilledTonalButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text(" Adicionar exercício") }
            }
        }
    }
    if (picking) ExercisePicker(onDismiss = { picking = false }) { vm.addExerciseToSession(id, it); picking = false }
    if (deleting) ConfirmDelete("Treino de ${Dates.day(s.startedAt)} com ${sets.size} séries", { vm.deleteSession(s); back() }, { deleting = false })
}

/** Tempo decorrido. Tem o seu próprio relógio, para o ecrã inteiro não ser redesenhado a cada segundo. */
@Composable
private fun ElapsedText(startedAt: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    Text("A decorrer · ${duration((now - startedAt) / 60_000)}", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun RestCard(until: Long, onChange: (Long) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        now = System.currentTimeMillis()
        while (now < until) { delay(500); now = System.currentTimeMillis() }
        onChange(0L)
    }
    val left = ((until - now + 999) / 1000).coerceAtLeast(0)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Timer, null)
            Text("  Descanso ${left / 60}:${"%02d".format(left % 60)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onChange(until + 30_000) }) { Text("+30 s") }
            TextButton(onClick = { onChange(0L) }) { Text("Saltar") }
        }
    }
}

@Composable
private fun ExerciseCard(
    vm: AppViewModel,
    sessionId: Long,
    exercise: String,
    plan: PlanItem?,
    sessionSets: List<WorkoutSet>,
    all: List<WorkoutSet>,
    editable: Boolean,
    onLogged: () -> Unit,
    onOpen: () -> Unit,
) {
    val info = ExerciseLibrary.find(exercise)
    val previous = Progress.statsFor(exercise, all.filter { it.timestamp < (sessionSets.firstOrNull()?.timestamp ?: Long.MAX_VALUE) }, excludeSession = sessionId)
    val sug = Progress.suggest(exercise, plan, previous.lastSets)
    val lastLogged = sessionSets.lastOrNull()
    var weight by remember(exercise, sessionSets.size) {
        mutableStateOf((lastLogged?.weightKg ?: sug.weightKg)?.takeIf { it > 0 }?.clean(2) ?: "")
    }
    var reps by remember(exercise, sessionSets.size) { mutableStateOf((lastLogged?.reps ?: sug.reps)?.toString() ?: "") }
    var toDelete by remember { mutableStateOf<WorkoutSet?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onOpen)) {
                Icon(Icons.Default.FitnessCenter, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(exercise, style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(info?.muscle, plan?.let { "objetivo ${it.target}" }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (sessionSets.size >= (plan?.sets ?: Int.MAX_VALUE)) Icon(Icons.Default.Check, "Concluído", tint = MaterialTheme.colorScheme.primary)
            }
            if (previous.lastSets.isNotEmpty()) Text(
                "Última vez (${Dates.short(previous.lastDate!!)}): " + previous.lastSets.joinToString(", ") { it.label() },
                style = MaterialTheme.typography.bodySmall,
            )
            previous.bestE1rm?.let { Text("Recorde: ${it.label()} · 1RM est. ${it.e1rm().clean()} kg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text("💡 ${sug.text}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            sessionSets.forEachIndexed { i, set ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", Modifier.width(24.dp), fontWeight = FontWeight.Bold)
                    Text(set.label(), Modifier.weight(1f))
                    if (Progress.isRecord(set, all)) Text("🏆 Recorde", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium)
                    if (editable) IconButton(onClick = { toDelete = set }) { Icon(Icons.Default.DeleteOutline, "Apagar série") }
                }
            }
            if (editable) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecimalField(weight, { weight = it }, "Peso", Modifier.weight(1f), suffix = "kg")
                    DecimalField(reps, { reps = it }, if (exercise.contains("segundos")) "Seg." else "Reps", Modifier.weight(0.8f), integer = true)
                    val r = reps.toIntOrNull()
                    Button(
                        enabled = r != null && r in 1..999,
                        onClick = { vm.addSet(sessionId, exercise, weight.toDecimal() ?: 0.0, r!!); onLogged() },
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) { Icon(Icons.Default.Check, "Registar série") }
                }
            }
        }
    }
    toDelete?.let { s -> ConfirmDelete("$exercise: ${s.label()}", { vm.deleteSet(s) }, { toDelete = null }) }
}

@Composable
private fun ExercisePicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar exercício") },
        text = {
            Column {
                OutlinedTextField(q, { q = it }, label = { Text("Procurar ou escrever um novo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    val found = ExerciseLibrary.search(q)
                    if (q.isNotBlank() && found.none { Progress.same(it.name, q) }) item {
                        ListItem(headlineContent = { Text("Criar \"${q.trim()}\"") }, leadingContent = { Icon(Icons.Default.Add, null) },
                            modifier = Modifier.clickable { onPick(q.trim()) })
                    }
                    items(found) { e ->
                        ListItem(headlineContent = { Text(e.name) }, supportingContent = { Text("${e.muscle} · ${e.equipment.label}") },
                            modifier = Modifier.clickable { onPick(e.name) })
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Recordes e exercício

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(vm: AppViewModel, nav: NavHostController) {
    val back = rememberBack(nav)
    val sets by vm.workoutSets.collectAsStateWithLifecycle()
    val names = sets.groupBy { it.exercise.normalized() }.values.map { it.last().exercise }
    val stats = names.map { Progress.statsFor(it, sets) }.sortedByDescending { it.lastDate }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Recordes pessoais") },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentPadding = ScreenPadding) {
            if (stats.isEmpty()) item { Text("Ainda sem treinos registados.", Modifier.padding(16.dp)) }
            items(stats, key = { it.exercise }) { st ->
                ListItem(
                    headlineContent = { Text(st.exercise) },
                    supportingContent = {
                        Text(listOfNotNull(
                            st.heaviest?.let { "Máx. ${it.label()}" },
                            st.bestE1rm?.let { "1RM est. ${it.e1rm().clean()} kg" },
                            if (st.heaviest == null) st.mostReps?.let { "Máx. ${it.reps} reps" } else null,
                            st.lastSets.lastOrNull()?.let { "último ${it.label()}" },
                        ).joinToString(" · "))
                    },
                    leadingContent = { Icon(Icons.Default.EmojiEvents, null, tint = MaterialTheme.colorScheme.tertiary) },
                    modifier = Modifier.clickable { nav.navigate(exerciseRoute(st.exercise)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(vm: AppViewModel, nav: NavHostController, exercise: String) {
    val all by vm.workoutSets.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    val sets = all.filter { Progress.same(it.exercise, exercise) }
    val st = Progress.statsFor(exercise, all)
    val bySession = sets.groupBy { it.sessionId }.toList().sortedByDescending { (_, l) -> l.first().timestamp }
    val info = ExerciseLibrary.find(exercise)

    Scaffold(topBar = {
        TopAppBar(title = { Text(exercise, maxLines = 1) },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } })
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            info?.let { item { SectionCard("Técnica") { Text("${it.muscle} · ${it.equipment.label}", color = MaterialTheme.colorScheme.onSurfaceVariant); Text(it.tip) } } }
            item {
                SectionCard("Recordes") {
                    StatRow(
                        "Peso máximo" to (st.heaviest?.label() ?: "–"),
                        "1RM estimado" to (st.bestE1rm?.e1rm()?.let { "${it.clean()} kg" } ?: "–"),
                        "Máx. reps" to (st.mostReps?.reps?.toString() ?: "–"),
                    )
                    Text("Melhor volume num treino: ${st.bestSessionVolume.fmt(0)} kg · ${st.sessions} treinos", style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                SectionCard(if (st.heaviest != null) "Evolução do 1RM estimado" else "Evolução das repetições") {
                    LineChart(bySession.map { (_, l) ->
                        ChartPoint(l.first().timestamp, if (st.heaviest != null) l.maxOf { it.e1rm() } else l.maxOf { it.reps }.toDouble())
                    }, unit = if (st.heaviest != null) " kg" else "")
                }
            }
            items(bySession, key = { it.first }) { (sid, l) ->
                val s = sessions.firstOrNull { it.id == sid }
                ListItem(
                    headlineContent = { Text(Dates.day(l.first().timestamp) + (s?.dayName?.let { " · $it" } ?: "")) },
                    supportingContent = { Text(l.sortedBy { it.timestamp }.joinToString(", ") { it.label() }) },
                    modifier = Modifier.clickable { nav.navigate("workout/session/$sid") },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Programas

val TreinoGradient: Brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF0405E))

fun levelColor(l: Level) = when (l) {
    Level.INICIANTE -> LevelColors.beginner
    Level.INTERMEDIO -> LevelColors.intermediate
    Level.AVANCADO -> LevelColors.advanced
}

@Composable
fun LevelPill(l: Level) = Pill(l.label, levelColor(l), strong = true)

@Composable
private fun LevelBars(l: Level, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        (0..2).forEach { i ->
            Box(Modifier.width(6.dp).height((8 + i * 5).dp).clip(RoundedCornerShape(2.dp))
                .background(if (i <= l.ordinal) color else color.copy(alpha = 0.2f)))
        }
    }
}

@Composable
private fun LevelCard(l: Level, modifier: Modifier, current: Boolean, onClick: () -> Unit) {
    val c = levelColor(l)
    Card(
        modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = c.copy(alpha = if (LocalDark.current) 0.2f else 0.1f)),
        border = if (current) BorderStroke(2.dp, c) else null,
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LevelBars(l, c)
            pt.weightwatcher.app.ui.components.AutoSizeText(l.label, style = MaterialTheme.typography.titleSmall, color = c, fontWeight = FontWeight.Bold)
            val n = Programs.byLevel(l).size
            pt.weightwatcher.app.ui.components.AutoSizeText("$n programa${if (n > 1) "s" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgramsScreen(vm: AppViewModel, nav: NavHostController, startLevel: String? = null) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    var level by rememberSaveable { mutableStateOf(startLevel) }
    val shown = Programs.all.filter { level == null || it.level.name == level }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Programas de treino") },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } })
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = level == null, onClick = { level = null }, label = { Text("Todos") })
                    Level.entries.forEach { l ->
                        val c = levelColor(l)
                        FilterChip(
                            selected = level == l.name, onClick = { level = l.name },
                            label = { Text(l.label) },
                            leadingIcon = { LevelBars(l, c) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = c.copy(alpha = 0.18f), selectedLabelColor = c),
                        )
                    }
                }
            }
            level?.let { id -> Level.entries.firstOrNull { it.name == id } }?.let { l ->
                item {
                    Text(l.blurb, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            items(shown, key = { it.id }) { p -> ProgramCard(p, selected = p.id == settings.activeProgramId) {
                vm.saveSettings(settings.copy(activeProgramId = p.id)); nav.popBackStack("workout", inclusive = false)
            } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramCard(p: Program, selected: Boolean, onSelect: () -> Unit) {
    val c = levelColor(p.level)
    var expanded by rememberSaveable(p.id) { mutableStateOf(selected) }
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = if (selected) BorderStroke(2.dp, c) else null,
    ) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(c))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LevelPill(p.level)
                if (selected) Pill("✓ Ativo", Area.PROTEINA.color())
            }
            Text(p.name, style = MaterialTheme.typography.titleLarge)
            Text(p.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoChip(Icons.Default.CalendarMonth, "${p.daysPerWeek}×/semana", c)
                InfoChip(Icons.Default.Timer, "~${p.minutes} min", c)
                InfoChip(Icons.Default.FitnessCenter, "${p.exerciseCount} exercícios", c)
                InfoChip(Icons.Default.Flag, p.goal, c)
            }
            DetailLine("Material", p.equipment)
            if (p.schedule.isNotBlank()) DetailLine("Dias sugeridos", p.schedule)
            DetailLine("Séries por semana", "~${p.weeklySets}")
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                p.days.forEach { d ->
                    Text(d.name, fontWeight = FontWeight.Bold, color = c, modifier = Modifier.padding(top = 4.dp))
                    d.items.forEach { it ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(it.exercise, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(it.target, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Como progredir", style = MaterialTheme.typography.titleSmall)
                Text(p.progression, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Esconder treinos" else "Ver treinos (${p.days.size})") }
                Spacer(Modifier.weight(1f))
                if (!selected) Button(onClick = onSelect, colors = ButtonDefaults.buttonColors(containerColor = c)) { Text("Usar este") }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = if (LocalDark.current) 0.2f else 0.1f)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(14.dp), tint = color)
        Text(" $text", style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
