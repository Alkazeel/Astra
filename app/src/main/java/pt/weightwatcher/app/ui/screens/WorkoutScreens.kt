package pt.weightwatcher.app.ui.screens

import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.data.clean
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.suggestions.normalized
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.AutoSizeText
import pt.weightwatcher.app.ui.components.Card
import pt.weightwatcher.app.ui.components.ChartPoint
import pt.weightwatcher.app.ui.components.ConfirmDelete
import pt.weightwatcher.app.ui.components.LineChart
import pt.weightwatcher.app.ui.components.StatRow
import pt.weightwatcher.app.ui.components.onAccent
import pt.weightwatcher.app.ui.rememberBack
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.LevelColors
import pt.weightwatcher.app.ui.theme.OverlineStyle
import pt.weightwatcher.app.ui.theme.color
import pt.weightwatcher.app.workout.Equipment
import pt.weightwatcher.app.workout.ExerciseLibrary
import pt.weightwatcher.app.workout.Level
import pt.weightwatcher.app.workout.PlanItem
import pt.weightwatcher.app.workout.Program
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import pt.weightwatcher.app.workout.e1rm
import pt.weightwatcher.app.workout.isTimed
import pt.weightwatcher.app.workout.kg
import pt.weightwatcher.app.workout.label
import pt.weightwatcher.app.workout.summary
import kotlin.math.roundToInt

/*
 * Regras visuais do Treino: um só botão cheio por ecrã, o resto são linhas de lista ou texto;
 * a cor coral marca a ação principal e o que está ativo, tudo o mais é neutro.
 */

fun exerciseRoute(name: String) = "workout/exercise/" + Uri.encode(name)

private fun minutes(s: WorkoutSession) = ((s.endedAt ?: System.currentTimeMillis()) - s.startedAt) / 60_000

private fun duration(min: Long) = if (min >= 60) "${min / 60} h ${min % 60} min" else "$min min"

private fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

private const val HISTORY_PREVIEW = 5

// ---------------------------------------------------------------- Peças comuns

/** Dentro do Treino, botões, ligações e campos usam o coral da área em vez da cor da paleta. */
@Composable
private fun TreinoTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = MaterialTheme.colorScheme.copy(primary = Area.TREINO.color(), onPrimary = onAccent()),
    content = content,
)

private val muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun Hairline() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun GroupTitle(text: String) = Text(
    text, Modifier.padding(start = 4.dp, top = 12.dp), style = MaterialTheme.typography.titleMedium,
)

/** Várias linhas num só cartão, separadas por traços finos. */
@Composable
private fun <T> RowGroup(rows: List<T>, row: @Composable (T) -> Unit) = Card(Modifier.fillMaxWidth()) {
    rows.forEachIndexed { i, r -> if (i > 0) Hairline(); row(r) }
}

/** Linha tocável: título, detalhe por baixo e, à direita, um valor discreto. */
@Composable
private fun LinkRow(title: String, detail: String? = null, value: String? = null, valueColor: Color = muted, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = muted)
        }
        if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = valueColor)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
    }
}

/** Exercício e objetivo, numa linha só. */
@Composable
private fun PlanLine(name: String, target: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(target, style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 1, softWrap = false)
    }
}

// ---------------------------------------------------------------- Início do treino

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(vm: AppViewModel, nav: NavHostController) = TreinoTheme {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val sets by vm.workoutSets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val program = Programs.byId(settings.activeProgramId)
    val next = Progress.nextDay(program, sessions)
    val active = sessions.firstOrNull { it.endedAt == null }
    val done = sessions.filter { it.endedAt != null }
    val recordIds = remember(sets) { Progress.recordIds(sets) }
    val bySession = remember(sets) { sets.groupBy { it.sessionId } }
    var allHistory by rememberSaveable { mutableStateOf(false) }
    val open: (Long) -> Unit = { nav.navigate("workout/session/$it") }

    Scaffold(topBar = { TopAppBar(title = { Text("Treino") }) }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (active != null) MainCard(
                    "A decorrer", active.dayName ?: "Treino livre",
                    "${duration(minutes(active))} · ${plural(bySession[active.id].orEmpty().size, "série", "séries")}",
                    "Continuar", { open(active.id) },
                ) else MainCard(
                    "Próximo treino", next.name, "${plural(next.items.size, "exercício", "exercícios")} · ~${program.minutes} min",
                    "Começar", { vm.startWorkout(program.id, next, open) },
                ) {
                    next.items.forEach {
                        val w = Progress.suggest(it.exercise, it, Progress.statsFor(it.exercise, sets).lastSets).weightKg?.takeIf { w -> w > 0 }
                        PlanLine(it.exercise, listOfNotNull(it.target, w?.kg()).joinToString(" · "))
                    }
                }
            }
            item {
                val week = done.filter { it.startedAt >= Progress.weekStart() }
                val weekSets = week.flatMap { bySession[it.id].orEmpty() }
                WeekLine(
                    week.size, program.daysPerWeek,
                    if (week.isEmpty()) null else listOf(
                        plural(weekSets.size, "série", "séries"),
                        "${(weekSets.sumOf { it.weightKg * it.reps } / 1000).fmt(1)} t",
                        "~${week.sumOf { Progress.kcal(minutes(it), weights.firstOrNull()?.weightKg) }} kcal",
                    ).joinToString(" · "),
                )
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    LinkRow("Programa", value = program.name) { nav.navigate("workout/programs") }
                    Hairline()
                    LinkRow("Recordes") { nav.navigate("workout/records") }
                    if (active == null) {
                        Hairline()
                        LinkRow("Treino livre") { vm.startWorkout(null, null, open) }
                    }
                }
            }
            if (done.isNotEmpty()) {
                item { GroupTitle("Histórico") }
                item {
                    RowGroup(if (allHistory) done else done.take(HISTORY_PREVIEW)) { s ->
                        val ss = bySession[s.id].orEmpty()
                        val prs = ss.count { it.id in recordIds }
                        LinkRow(
                            s.dayName ?: "Treino livre",
                            "${Dates.short(s.startedAt)} · ${duration(minutes(s))} · ${plural(ss.size, "série", "séries")}",
                            if (prs > 0) plural(prs, "recorde", "recordes") else null, Area.TREINO.color(),
                        ) { open(s.id) }
                    }
                }
                if (!allHistory && done.size > HISTORY_PREVIEW) item {
                    TextButton(onClick = { allHistory = true }) { Text("Ver todos (${done.size})") }
                }
            }
        }
    }
}

/** O cartão do topo: o que fazer agora e o único botão cheio do ecrã. */
@Composable
private fun MainCard(overline: String, title: String, detail: String, action: String, onAction: () -> Unit, content: (@Composable ColumnScope.() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(overline.uppercase(), style = OverlineStyle, color = Area.TREINO.color())
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = muted)
            }
            if (content != null) Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            Button(onClick = onAction, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) { Text(action) }
        }
    }
}

/** Resumo da semana sem cartão: um traço por treino previsto. */
@Composable
private fun WeekLine(count: Int, target: Int, detail: String?) {
    val c = Area.TREINO.color()
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Esta semana", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text("$count de ${plural(target, "treino", "treinos")}", style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(target) { i ->
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i < count) c else MaterialTheme.colorScheme.outlineVariant))
            }
        }
        if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

// ---------------------------------------------------------------- Treino em curso / detalhe de sessão

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionScreen(vm: AppViewModel, nav: NavHostController, id: Long) = TreinoTheme {
    val session by remember(id) { vm.session(id) }.collectAsState(initial = null)
    session?.let { SessionContent(vm, nav, it) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionContent(vm: AppViewModel, nav: NavHostController, s: WorkoutSession) {
    val id = s.id
    val all by vm.workoutSets.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    val sets = remember(all, id) { all.filter { it.sessionId == id } }
    val plan = PlanItem.decode(s.plan)
    val exercises = (plan.map { it.exercise } + sets.map { it.exercise }).distinctBy { it.normalized() }
    val running = s.endedAt == null
    fun setsOf(ex: String) = sets.filter { Progress.same(it.exercise, ex) }.sortedBy { it.timestamp }
    fun planOf(ex: String) = plan.firstOrNull { Progress.same(it.exercise, ex) }
    var picking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var restUntil by rememberSaveable { mutableLongStateOf(0L) }
    // Só um exercício aberto de cada vez: o que a pessoa tocou ("" = fechou todos) ou, por omissão, o primeiro por acabar.
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val current = chosen ?: if (running) exercises.firstOrNull { setsOf(it).size < (planOf(it)?.sets ?: Int.MAX_VALUE) } else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(s.dayName ?: "Treino livre", maxLines = 1)
                        if (running) ElapsedText(s.startedAt, plan.sumOf { it.sets }.takeIf { it > 0 }?.let { "${sets.size}/$it séries" })
                        else Text("${Dates.day(s.startedAt)} · ${duration(minutes(s))}", style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                },
                navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
                actions = {
                    if (running) TextButton(onClick = {
                        if (sets.isEmpty()) vm.deleteSession(s) else vm.finishWorkout(s)
                        back()
                    }) { Text("Terminar") }
                    else IconButton(onClick = { deleting = true }) { Icon(Icons.Default.DeleteOutline, "Apagar treino", tint = muted) }
                },
            )
        },
        // sempre à vista, mesmo com a lista a meio
        bottomBar = { if (running && restUntil > 0) RestBar(restUntil) { restUntil = it } },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding(), bottom = if (restUntil > 0) pad.calculateBottomPadding() else 0.dp),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!running) item {
                Box(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                    StatRow(
                        "Séries" to "${sets.size}",
                        "Volume" to "${sets.sumOf { it.weightKg * it.reps }.fmt(0)} kg",
                        "kcal" to "~${Progress.kcal(minutes(s), weights.firstOrNull()?.weightKg)}",
                    )
                }
            }
            if (exercises.isEmpty()) item {
                Text("Adiciona o primeiro exercício para começar.", Modifier.padding(4.dp), color = muted)
            } else item {
                RowGroup(exercises) { ex ->
                    key(ex) {
                        val exSets = setsOf(ex)
                        val exPlan = planOf(ex)
                        val isOpen = current != null && Progress.same(ex, current)
                        ExerciseBlock(
                            exercise = ex, plan = exPlan, sets = exSets, all = all, sessionId = id, open = isOpen, running = running,
                            onToggle = { chosen = if (isOpen) "" else ex },
                            onAdd = { w, r ->
                                vm.addSet(id, ex, w, r)
                                // acabou as séries previstas: passa sozinho ao exercício seguinte
                                chosen = if (running && exSets.size + 1 == exPlan?.sets) null else ex
                                if (running) restUntil = System.currentTimeMillis() + settings.restSeconds * 1000L
                            },
                            onUpdate = { chosen = ex; vm.updateSet(it) },
                            onDelete = { chosen = ex; vm.deleteSet(it) },
                            onDetails = { nav.navigate(exerciseRoute(ex)) },
                        )
                    }
                }
            }
            item {
                TextButton(onClick = { picking = true }) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Text(" Adicionar exercício")
                }
            }
        }
    }
    if (picking) ExercisePicker(onDismiss = { picking = false }) { vm.addExerciseToSession(id, it); chosen = it; picking = false }
    if (deleting) ConfirmDelete("Treino de ${Dates.day(s.startedAt)} com ${plural(sets.size, "série", "séries")}", { vm.deleteSession(s); back() }, { deleting = false })
}

/** Tempo decorrido. Tem o seu próprio relógio, para o ecrã inteiro não ser redesenhado a cada segundo. */
@Composable
private fun ElapsedText(startedAt: Long, progress: String?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    Text(listOfNotNull("A decorrer", duration((now - startedAt) / 60_000), progress).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
}

/** Descanso entre séries: uma faixa fina no fundo do ecrã. */
@Composable
private fun RestBar(until: Long, onChange: (Long) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        now = System.currentTimeMillis()
        while (now < until) { delay(500); now = System.currentTimeMillis() }
        onChange(0L)
    }
    val left = ((until - now + 999) / 1000).coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Descanso", style = MaterialTheme.typography.bodyMedium, color = muted)
            Text("  ${left / 60}:${"%02d".format(left % 60)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onChange(until + 30_000) }) { Text("+30 s", color = muted) }
            TextButton(onClick = { onChange(0L) }) { Text("Saltar") }
        }
    }
}

/** Um exercício do treino: fechado é uma linha; aberto mostra as séries e o registo da próxima. */
@Composable
private fun ExerciseBlock(
    exercise: String,
    plan: PlanItem?,
    sets: List<WorkoutSet>,
    all: List<WorkoutSet>,
    sessionId: Long,
    open: Boolean,
    onToggle: () -> Unit,
    running: Boolean,
    onAdd: (Double, Int) -> Unit,
    onUpdate: (WorkoutSet) -> Unit,
    onDelete: (WorkoutSet) -> Unit,
    onDetails: () -> Unit,
) {
    val complete = plan != null && sets.size >= plan.sets
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(exercise, style = if (open) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall)
                val detail = if (!open && sets.isNotEmpty()) sets.summary() else plan?.let { goalText(it) }
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = muted)
            }
            if (complete) Icon(Icons.Default.Check, "Concluído", Modifier.size(20.dp), tint = Area.TREINO.color())
            else if (plan != null && running) Text("${sets.size}/${plan.sets}", style = MaterialTheme.typography.bodySmall, color = muted)
        }
        if (open) ExerciseLog(exercise, plan, sets, all, sessionId, running, onAdd, onUpdate, onDelete, onDetails)
    }
}

/** Tabela de séries: o que fizeste da última vez, o que fazes agora e o que falta, sempre nas mesmas colunas. */
@Composable
private fun ExerciseLog(
    exercise: String,
    plan: PlanItem?,
    sets: List<WorkoutSet>,
    all: List<WorkoutSet>,
    sessionId: Long,
    running: Boolean,
    onAdd: (Double, Int) -> Unit,
    onUpdate: (WorkoutSet) -> Unit,
    onDelete: (WorkoutSet) -> Unit,
    onDetails: () -> Unit,
) {
    val previous = Progress.statsFor(exercise, all.filter { it.timestamp < (sets.firstOrNull()?.timestamp ?: Long.MAX_VALUE) }, excludeSession = sessionId)
    val sug = Progress.suggest(exercise, plan, previous.lastSets)
    val lastLogged = sets.lastOrNull()
    val startWeight = (lastLogged?.weightKg ?: sug.weightKg)?.takeIf { it > 0 }?.clean(2) ?: ""
    var weight by remember(exercise, sets.size) { mutableStateOf(startWeight) }
    var reps by remember(exercise, sets.size) { mutableStateOf((lastLogged?.reps ?: sug.reps)?.toString() ?: "") }
    var editing by remember { mutableStateOf<Long?>(null) }
    var extra by remember(sets.size) { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<WorkoutSet?>(null) }
    val planned = if (running) plan?.sets ?: (sets.size + 1) else 0
    val rows = maxOf(planned, sets.size + if (extra) 1 else 0)
    val bodyweight = ExerciseLibrary.find(exercise)?.equipment == Equipment.CORPO

    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        if (running) Text(sug.text, Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodySmall, color = muted)
        if (rows > 0) SetRow(
            { HeaderCell("Nº") }, { HeaderCell("Anterior") }, { HeaderCell(if (bodyweight) "+ kg" else "kg") },
            { HeaderCell(if (isTimed(exercise)) "Seg." else "Reps") }, {}, minHeight = 24.dp,
        )
        repeat(rows) { i ->
            val set = sets.getOrNull(i)
            val before = previous.lastSets.getOrNull(i)
            val prev: @Composable () -> Unit = {
                AutoSizeText(
                    before?.let { if (it.weightKg > 0) "${it.weightKg.clean(2)} × ${it.reps}" else "${it.reps}" } ?: "–",
                    style = MaterialTheme.typography.bodyMedium, color = muted,
                )
            }
            when {
                set != null && set.id == editing -> key(set.id) {
                    var w by remember { mutableStateOf(set.weightKg.takeIf { it > 0 }?.clean(2) ?: "") }
                    var r by remember { mutableStateOf(set.reps.toString()) }
                    val n = r.toIntOrNull()?.takeIf { it in 1..999 }
                    SetRow(
                        { NumberCell(i + 1, true) }, prev,
                        { CompactField(w, { w = it }, "Peso") }, { CompactField(r, { r = it }, "Repetições", integer = true) },
                        { CheckButton("Guardar série", n != null) { onUpdate(set.copy(weightKg = w.toDecimal() ?: 0.0, reps = n!!)); editing = null } },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { toDelete = set }) { Text("Apagar série") }
                        TextButton(onClick = { editing = null }) { Text("Cancelar", color = muted) }
                    }
                }
                set != null -> SetRow(
                    { NumberCell(i + 1, true) }, prev,
                    { ValueCell(if (set.weightKg > 0) set.weightKg.clean(2) else "–") }, { ValueCell("${set.reps}") },
                    {
                        if (Progress.isRecord(set, all)) Icon(Icons.Default.EmojiEvents, "Recorde", Modifier.size(20.dp), tint = Area.TREINO.color())
                        else Icon(Icons.Default.Check, "Feita", Modifier.size(20.dp), tint = Area.TREINO.color())
                    },
                    Modifier.clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Corrigir série") { editing = set.id },
                )
                i == sets.size && editing == null -> SetRow(
                    { NumberCell(i + 1, true) }, prev,
                    { CompactField(weight, { weight = it }, "Peso") }, { CompactField(reps, { reps = it }, "Repetições", integer = true) },
                    {
                        val n = reps.toIntOrNull()?.takeIf { it in 1..999 }
                        CheckButton("Registar série", n != null) { onAdd(weight.toDecimal() ?: 0.0, n!!) }
                    },
                )
                else -> SetRow(
                    { NumberCell(i + 1, false) }, prev,
                    { ValueCell(weight.ifBlank { "–" }, false) }, { ValueCell(plan?.let { rangeText(it) } ?: "–", false) },
                    { Box(Modifier.size(18.dp).border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)) },
                )
            }
        }
        if (sets.isNotEmpty() && editing == null) Text(
            "Toca numa série feita para a corrigir.", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = muted,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            QuietLink("Técnica e evolução", onDetails)
            if (rows == sets.size) QuietLink("+ Série") { editing = null; extra = true }
        }
    }
    toDelete?.let { s -> ConfirmDelete("$exercise: ${s.label()}", { editing = null; onDelete(s) }, { toDelete = null }) }
}

private fun rangeText(p: PlanItem) = if (p.repsMin == p.repsMax) "${p.repsMin}" else "${p.repsMin}–${p.repsMax}"

/** "3 séries · 6–10 reps" */
private fun goalText(p: PlanItem) = "${plural(p.sets, "série", "séries")} · ${rangeText(p)} ${if (isTimed(p.exercise)) "s" else "reps"}"

/** As cinco colunas da tabela, com larguras iguais em todas as linhas. */
@Composable
private fun SetRow(
    number: @Composable () -> Unit, previous: @Composable () -> Unit, weight: @Composable () -> Unit, reps: @Composable () -> Unit,
    action: @Composable () -> Unit, modifier: Modifier = Modifier, minHeight: Dp = 48.dp,
) {
    Row(modifier.fillMaxWidth().heightIn(min = minHeight), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(24.dp)) { number() }
        Box(Modifier.weight(1.1f)) { previous() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { weight() }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { reps() }
        Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) { action() }
    }
}

@Composable
private fun HeaderCell(text: String) = AutoSizeText(text, style = MaterialTheme.typography.labelSmall, color = muted)

@Composable
private fun NumberCell(n: Int, strong: Boolean) =
    Text("$n", style = MaterialTheme.typography.titleSmall, color = if (strong) MaterialTheme.colorScheme.onSurface else muted)

@Composable
private fun ValueCell(text: String, done: Boolean = true) = AutoSizeText(
    text, style = if (done) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
    color = if (done) MaterialTheme.colorScheme.onSurface else muted,
)

@Composable
private fun CheckButton(description: String, enabled: Boolean, onClick: () -> Unit) = FilledIconButton(
    onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp), shape = MaterialTheme.shapes.medium,
) { Icon(Icons.Default.Check, description, Modifier.size(20.dp)) }

@Composable
private fun QuietLink(text: String, onClick: () -> Unit) = Text(
    text, style = MaterialTheme.typography.labelMedium, color = muted,
    modifier = Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 14.dp),
)

/** Campo numérico baixo e sem moldura; a unidade está no cabeçalho da coluna. */
@Composable
private fun CompactField(value: String, onValueChange: (String) -> Unit, name: String, integer: Boolean = false) {
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    // ao tocar, fica tudo selecionado: escrever substitui o valor sugerido em vez de o juntar
    LaunchedEffect(focused) { if (focused) field = field.copy(selection = TextRange(0, field.text.length)) }
    BasicTextField(
        value = field,
        onValueChange = { v -> if (v.text.all { it.isDigit() || (!integer && (it == ',' || it == '.')) }) { field = v; onValueChange(v.text) } },
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = name },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal),
        decorationBox = { inner ->
            Box(
                Modifier.heightIn(min = 40.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) Text("–", style = MaterialTheme.typography.titleMedium, color = muted)
                inner()
            }
        },
    )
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
fun RecordsScreen(vm: AppViewModel, nav: NavHostController) = TreinoTheme {
    val back = rememberBack(nav)
    val sets by vm.workoutSets.collectAsStateWithLifecycle()
    val names = sets.groupBy { it.exercise.normalized() }.values.map { it.last().exercise }
    val stats = names.map { Progress.statsFor(it, sets) }.sortedByDescending { it.lastDate }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Recordes pessoais") },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()), contentPadding = ScreenPadding) {
            item {
                if (stats.isEmpty()) Text("Ainda sem treinos registados.", Modifier.padding(4.dp), color = muted)
                else RowGroup(stats) { st ->
                    LinkRow(
                        st.exercise, st.bestE1rm?.let { "1RM est. ${it.e1rm().clean()} kg" },
                        (st.heaviest ?: st.mostReps)?.label(), MaterialTheme.colorScheme.onSurface,
                    ) { nav.navigate(exerciseRoute(st.exercise)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(vm: AppViewModel, nav: NavHostController, exercise: String) = TreinoTheme {
    val all by vm.workoutSets.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    val sets = all.filter { Progress.same(it.exercise, exercise) }
    val st = Progress.statsFor(exercise, all)
    val bySession = sets.groupBy { it.sessionId }.toList().sortedByDescending { (_, l) -> l.first().timestamp }
    val info = ExerciseLibrary.find(exercise)

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Column {
                    Text(exercise, maxLines = 1)
                    info?.let { Text("${it.muscle} · ${it.equipment.label}", style = MaterialTheme.typography.bodySmall, color = muted) }
                }
            },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            info?.let { item { Text(it.tip, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium, color = muted) } }
            if (sets.isEmpty()) item {
                Text("Ainda sem séries registadas.", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium)
            } else {
                item {
                    Box(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                        StatRow(
                            "Peso máximo" to (st.heaviest?.label() ?: "–"),
                            "1RM estimado" to (st.bestE1rm?.e1rm()?.let { "${it.clean()} kg" } ?: "–"),
                            "Máx. reps" to (st.mostReps?.reps?.toString() ?: "–"),
                        )
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (st.heaviest != null) "Evolução do 1RM estimado" else "Evolução das repetições", style = MaterialTheme.typography.titleSmall)
                            LineChart(bySession.map { (_, l) ->
                                ChartPoint(l.first().timestamp, if (st.heaviest != null) l.maxOf { it.e1rm() } else l.maxOf { it.reps }.toDouble())
                            }, unit = if (st.heaviest != null) " kg" else "")
                        }
                    }
                }
                item { GroupTitle("Histórico") }
                item {
                    RowGroup(bySession) { (sid, l) ->
                        LinkRow(
                            Dates.day(l.first().timestamp) + (sessions.firstOrNull { it.id == sid }?.dayName?.let { " · $it" } ?: ""),
                            l.sortedBy { it.timestamp }.summary(),
                        ) { nav.navigate("workout/session/$sid") }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Programas

private fun levelColor(l: Level) = when (l) {
    Level.INICIANTE -> LevelColors.beginner
    Level.INTERMEDIO -> LevelColors.intermediate
    Level.AVANCADO -> LevelColors.advanced
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramsScreen(vm: AppViewModel, nav: NavHostController) = TreinoTheme {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val back = rememberBack(nav)
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Programas") },
            navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } })
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(Level.entries, key = { it.name }) { l ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.padding(start = 4.dp, top = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(levelColor(l)))
                            Text(l.label, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(l.blurb, style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                    RowGroup(Programs.byLevel(l)) { p ->
                        ProgramRow(
                            p, active = p.id == Programs.byId(settings.activeProgramId).id, open = expanded == p.id,
                            onToggle = { expanded = if (expanded == p.id) null else p.id },
                        ) { vm.saveSettings(settings.copy(activeProgramId = p.id)); nav.popBackStack("workout", inclusive = false) }
                    }
                }
            }
            item {
                Text("Para perder peso: treino de força 3×/semana para manter o músculo, 8 000–10 000 passos por dia e o défice calórico na alimentação.",
                    Modifier.padding(4.dp), style = MaterialTheme.typography.bodySmall, color = muted)
            }
        }
    }
}

@Composable
private fun ProgramRow(p: Program, active: Boolean, open: Boolean, onToggle: () -> Unit, onSelect: () -> Unit) {
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleSmall)
                Text("${p.daysPerWeek}×/semana · ~${p.minutes} min", style = MaterialTheme.typography.bodySmall, color = muted)
            }
            if (active) Text("Ativo", style = MaterialTheme.typography.labelMedium, color = Area.TREINO.color())
        }
        if (open) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(p.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                listOf(p.goal, p.equipment, p.schedule).filter { it.isNotBlank() }.joinToString("\n"),
                style = MaterialTheme.typography.bodySmall, color = muted,
            )
            p.days.forEach { d ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(d.name, style = MaterialTheme.typography.titleSmall)
                    d.items.forEach { PlanLine(it.exercise, it.target) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Séries por semana", style = MaterialTheme.typography.titleSmall)
                Text(p.weeklyVolume.filterValues { it > 0 }.entries.joinToString(" · ") { "${it.key.label} ${it.value.roundToInt()}" },
                    style = MaterialTheme.typography.bodySmall, color = muted)
            }
            Text(p.progression, style = MaterialTheme.typography.bodySmall, color = muted)
            if (!active) Button(onClick = onSelect, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) { Text("Usar este programa") }
        }
    }
}
