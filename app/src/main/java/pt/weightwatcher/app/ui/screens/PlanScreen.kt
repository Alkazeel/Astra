package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Egg
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.plan.DayKind
import pt.weightwatcher.app.plan.DayPlan
import pt.weightwatcher.app.plan.DayStatus
import pt.weightwatcher.app.plan.Voice
import pt.weightwatcher.app.plan.WeekPlan
import pt.weightwatcher.app.plan.WeekStatus
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.AutoSizeText
import pt.weightwatcher.app.ui.components.BuddySays
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.Segmented
import pt.weightwatcher.app.ui.components.onAccent
import pt.weightwatcher.app.ui.components.sticker
import pt.weightwatcher.app.ui.goTab
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.AstraColors
import pt.weightwatcher.app.ui.theme.LocalDark
import pt.weightwatcher.app.ui.theme.OverlineStyle
import pt.weightwatcher.app.ui.theme.color
import pt.weightwatcher.app.ui.theme.container
import pt.weightwatcher.app.workout.Program
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import java.time.LocalDate

private val WEEKDAYS = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
private val WEEKDAYS_LONG = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")
private val MONTHS = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

fun weekRange(start: LocalDate): String {
    val end = start.plusDays(6)
    return if (start.month == end.month) "${start.dayOfMonth}–${end.dayOfMonth} ${MONTHS[end.monthValue - 1]}"
    else "${start.dayOfMonth} ${MONTHS[start.monthValue - 1]} – ${end.dayOfMonth} ${MONTHS[end.monthValue - 1]}"
}

/** Que treino do programa cai em cada dia de treino: os feitos pelo nome do treino, os seguintes pela rotação. */
fun programDays(week: WeekStatus, program: Program, sessions: List<WorkoutSession>): Map<LocalDate, String> {
    val out = mutableMapOf<LocalDate, String>()
    val done = sessions.filter { it.endedAt != null }.groupBy { pt.weightwatcher.app.data.Dates.toDate(it.startedAt) }
    week.days.forEach { d -> done[d.date]?.firstOrNull()?.dayName?.let { out[d.date] = it } }
    if (program.days.isEmpty()) return out
    var i = program.days.indexOfFirst { it.name == Progress.nextDay(program, sessions).name }.coerceAtLeast(0)
    week.days.filter { it.plan.kind == DayKind.TREINO && !it.workoutDone && (it.isToday || it.isFuture) }.forEach { d ->
        out[d.date] = program.days[i % program.days.size].name; i++
    }
    return out
}

fun kindIcon(k: DayKind): ImageVector = when (k) {
    DayKind.TREINO -> Icons.Default.FitnessCenter
    DayKind.CARDIO -> Icons.AutoMirrored.Filled.DirectionsWalk
    DayKind.DESCANSO -> Icons.Default.Bedtime
}

@Composable
fun kindColor(k: DayKind): Color = when (k) {
    DayKind.TREINO -> Area.TREINO.color()
    DayKind.CARDIO -> Area.MEDIDAS.color()
    DayKind.DESCANSO -> Area.PESO.color()
}

@Composable
fun PlanScreen(vm: AppViewModel, nav: NavHostController) {
    val week by vm.week.collectAsStateWithLifecycle()
    val shown by vm.weekShown.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val customised by vm.planCustomised.collectAsStateWithLifecycle()
    val today by vm.day.collectAsStateWithLifecycle()
    var selected by rememberSaveable(shown, today) { mutableStateOf(if (shown == WeekPlan.weekStart(today)) today.dayOfWeek.value - 1 else 0) }
    val w = week ?: return
    val program = Programs.byId(settings.activeProgramId)
    val names = remember(w, sessions, program) { programDays(w, program, sessions) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("A tua semana", style = MaterialTheme.typography.headlineLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { vm.weekShown.value = shown.minusWeeks(1) }, Modifier.size(32.dp)) { Icon(Icons.Default.ChevronLeft, "Semana anterior") }
                        AutoSizeText(weekRange(shown) + if (shown == WeekPlan.weekStart(today)) " · esta semana" else "",
                            Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { vm.weekShown.value = shown.plusWeeks(1) }, Modifier.size(32.dp)) { Icon(Icons.Default.ChevronRight, "Semana seguinte") }
                    }
                }
                val btn = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                FilledTonalIconButton(onClick = { nav.navigate("reminders") }, colors = btn, modifier = Modifier.sticker(CircleShape, MaterialTheme.colorScheme.surfaceContainer, shadow = 2.dp)) {
                    Icon(Icons.Default.Notifications, "Lembretes")
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(onClick = { nav.navigate("plan/edit") }, colors = btn, modifier = Modifier.sticker(CircleShape, MaterialTheme.colorScheme.surfaceContainer, shadow = 2.dp)) {
                    Icon(Icons.Default.Edit, "Editar plano")
                }
            }
        }
        item {
            val line = Voice.week(w)
            BuddySays(line.text, line.mood, title = "${(w.score * 100).toInt()}% dos alvos da semana")
        }
        item { DayStrip(w, selected) { selected = it } }
        item {
            DayCard(w.days[selected], w.plan, names[w.days[selected].date], onCardio = { vm.setCardio(w.days[selected].date, it) },
                onWeigh = { nav.goTab("weight?add=true", restore = false) }, onFood = { nav.goTab("food?add=true", restore = false) },
                onTrain = { nav.goTab("workout") })
        }
        item { WeekTargets(w) }
        if (!customised) item {
            Text(
                "Este plano foi sugerido a partir do programa ${program.name} (${program.daysPerWeek} treinos) e da tua meta de ${settings.dailyKcalGoal} kcal. Toca no lápis para o ajustar.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun DayStrip(w: WeekStatus, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        w.days.forEachIndexed { i, d ->
            val kc = kindColor(d.plan.kind)
            val sel = i == selected
            val bg = if (sel) kc else if (d.isToday) kc.copy(alpha = if (LocalDark.current) 0.3f else 0.18f) else MaterialTheme.colorScheme.surfaceContainer
            val fg = if (sel) onAccent() else MaterialTheme.colorScheme.onSurface
            Column(
                Modifier.weight(1f).sticker(RoundedCornerShape(14.dp), bg, shadow = if (sel) 3.dp else 2.dp).clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                AutoSizeText(WEEKDAYS[i], style = MaterialTheme.typography.labelSmall, color = fg)
                Text("${d.date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = fg)
                Icon(kindIcon(d.plan.kind), null, Modifier.size(16.dp), tint = if (sel) fg else kc)
                // uma bolinha por alvo: cheia = cumprido
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    d.targets.forEach { ok ->
                        Box(Modifier.size(5.dp).clip(CircleShape).background(
                            when {
                                ok -> if (sel) fg else Area.PROTEINA.color()
                                else -> (if (sel) fg else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.3f)
                            }
                        ))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(d: DayStatus, plan: WeekPlan, programDay: String?, onCardio: (Boolean) -> Unit, onWeigh: () -> Unit, onFood: () -> Unit, onTrain: () -> Unit) {
    val i = d.date.dayOfWeek.value - 1
    val title = when {
        d.isToday -> "Hoje, ${WEEKDAYS_LONG[i]}"
        else -> WEEKDAYS_LONG[i].replaceFirstChar { it.uppercase() } + ", ${d.date.dayOfMonth} ${MONTHS[d.date.monthValue - 1]}"
    }
    SectionCard(title, icon = kindIcon(d.plan.kind), accent = kindColor(d.plan.kind)) {
        // movimento
        when (d.plan.kind) {
            DayKind.TREINO -> TargetRow(
                Icons.Default.FitnessCenter, Area.TREINO.color(), "Treino" + (programDay?.let { ": $it" } ?: ""),
                if (d.workoutDone) "Feito" else if (d.isFuture) "Planeado" else "Por fazer", d.workoutDone,
                action = if (d.isToday && !d.workoutDone) ({ TextButton(onClick = onTrain) { Text("Começar") } }) else null,
            )
            DayKind.CARDIO -> TargetRow(
                Icons.AutoMirrored.Filled.DirectionsWalk, Area.MEDIDAS.color(), "Cardio leve · ${plan.cardioMinutes} min",
                "Caminhada, bicicleta, natação...", d.moveOk,
                action = if (!d.isFuture) ({ TextButton(onClick = { onCardio(!d.cardioDone) }) { Text(if (d.cardioDone) "Desmarcar" else "Feito") } }) else null,
            )
            DayKind.DESCANSO -> TargetRow(Icons.Default.Bedtime, Area.PESO.color(), "Descanso", "Recuperar também faz parte.", null)
        }
        // calorias
        val kcalColor = if (d.kcalOver) MaterialTheme.colorScheme.error else Area.COMIDA.color()
        TargetBar(
            Icons.Default.Restaurant, kcalColor, "Calorias", "${d.kcal} / ${d.plan.kcal} kcal",
            if (d.plan.kcal > 0) d.kcal.toFloat() / d.plan.kcal else 0f, d.kcalOk,
            hint = when {
                !d.logged && d.isFuture -> "Alvo do dia"
                !d.logged -> "Sem registos"
                d.kcalOver -> "${d.kcal - d.plan.kcal} kcal acima"
                else -> "Faltam ${d.plan.kcal - d.kcal} kcal"
            },
        )
        TargetBar(
            Icons.Default.Egg, Area.PROTEINA.color(), "Proteína", "${d.proteinG.fmt(0)} / ${d.proteinTarget} g",
            if (d.proteinTarget > 0) (d.proteinG / d.proteinTarget).toFloat() else 0f, d.proteinOk,
        )
        if (d.plan.weighIn) TargetRow(
            Icons.Default.MonitorWeight, Area.PESO.color(), "Pesagem", if (d.weighed) "Registada" else "De manhã, em jejum", d.weighed,
            action = if (d.isToday && !d.weighed) ({ TextButton(onClick = onWeigh) { Text("Pesar") } }) else null,
        )
        if (d.isToday) Button(
            onClick = onFood, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Area.COMIDA.color(), contentColor = onAccent()),
        ) { Icon(Icons.Default.Restaurant, null, Modifier.size(18.dp)); Text("  Registar refeição") }
    }
}

@Composable
private fun CheckMark(ok: Boolean?, color: Color) {
    val c = if (ok == true) Area.PROTEINA.color() else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    Box(
        Modifier.size(24.dp).sticker(CircleShape, if (ok == true) c else Color.Transparent, shadow = 0.dp, border = if (ok == true) c else MaterialTheme.colorScheme.outline, borderWidth = 2.dp),
        contentAlignment = Alignment.Center,
    ) { if (ok == true) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = Color.White) }
}

@Composable
private fun TargetRow(icon: ImageVector, color: Color, title: String, subtitle: String, ok: Boolean?, action: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).sticker(RoundedCornerShape(10.dp), color, shadow = 2.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = onAccent())
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null) action() else if (ok != null) CheckMark(ok, color)
    }
}

/** Barra de progresso grossa com contorno (estilo autocolante). */
@Composable
fun ChunkyBar(progress: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(14.dp).sticker(RoundedCornerShape(50), color.copy(alpha = if (LocalDark.current) 0.2f else 0.14f), shadow = 0.dp, borderWidth = 1.5.dp)) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(14.dp).clip(RoundedCornerShape(50)).background(color))
    }
}

@Composable
private fun TargetBar(icon: ImageVector, color: Color, title: String, value: String, progress: Float, ok: Boolean, hint: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).sticker(RoundedCornerShape(10.dp), color, shadow = 2.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = onAccent())
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ChunkyBar(progress, color)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        CheckMark(ok, color)
    }
}

@Composable
private fun WeekTargets(w: WeekStatus) {
    val p = w.plan
    SectionCard("Alvos da semana", icon = Icons.Default.EmojiEvents, accent = Area.SUGESTOES.color()) {
        WeekRow("Treinos", "${w.workouts}/${p.workoutsTarget}", ratio(w.workouts, p.workoutsTarget), Area.TREINO.color())
        if (p.cardioTarget > 0) WeekRow("Cardio leve", "${w.cardio}/${p.cardioTarget}", ratio(w.cardio, p.cardioTarget), Area.MEDIDAS.color())
        WeekRow(
            "Calorias até hoje", "${w.kcalEaten} / ${w.kcalBudgetSoFar}",
            if (w.kcalBudgetSoFar > 0) w.kcalEaten.toFloat() / w.kcalBudgetSoFar else 0f,
            if (w.kcalEaten > w.kcalBudgetSoFar * 1.03) MaterialTheme.colorScheme.error else Area.COMIDA.color(),
            sub = "Orçamento da semana: ${p.kcalBudget} kcal · ${w.kcalDaysOk} dias dentro do alvo",
        )
        WeekRow("Dias com proteína", "${w.proteinDays}/${p.proteinDaysTarget}", ratio(w.proteinDays, p.proteinDaysTarget), Area.PROTEINA.color(),
            sub = "${p.proteinG} g por dia")
        WeekRow("Pesagens", "${w.weighIns}/${p.weighInsTarget}", ratio(w.weighIns, p.weighInsTarget), Area.PESO.color())
        WeekRow("Dias com registo de comida", "${w.logDays}/${p.logDaysTarget}", ratio(w.logDays, p.logDaysTarget), Area.SUGESTOES.color())
        val ch = w.weightChangeKg
        WeekRow(
            "Peso", if (ch == null) "–" else (if (ch > 0) "+" else "") + ch.fmtUpTo(2) + " kg",
            if (ch == null || p.weeklyLossKg <= 0) 0f else (-ch / p.weeklyLossKg).toFloat(), Area.PESO.color(),
            sub = "Alvo: −${p.weeklyLossKg.fmtUpTo(2)} kg por semana" + if (ch == null) " (precisa de uma pesagem antes e outra durante a semana)" else "",
        )
    }
}

private fun ratio(a: Int, b: Int) = if (b <= 0) 1f else a.toFloat() / b

@Composable
private fun WeekRow(title: String, value: String, progress: Float, color: Color, sub: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            if (progress >= 1f) Icon(Icons.Default.Check, null, Modifier.padding(start = 4.dp).size(18.dp), tint = Area.PROTEINA.color())
        }
        ChunkyBar(progress, color)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ------------------------------------------------------------------ editar

private fun <T : Any> stateListSaver() = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<T>, T>(
    save = { it.toList() }, restore = { l -> mutableStateListOf<T>().apply { addAll(l) } },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditScreen(vm: AppViewModel, onBack: () -> Unit) {
    val plan by vm.plan.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    // rememberSaveable: o que já mudaste não se perde ao rodar o ecrã
    val kinds = rememberSaveable(plan, saver = stateListSaver()) { mutableStateListOf(*plan.days.map { it.kind }.toTypedArray()) }
    val kcal = rememberSaveable(plan, saver = stateListSaver()) { mutableStateListOf(*plan.days.map { it.kcal.toString() }.toTypedArray()) }
    val weigh = rememberSaveable(plan, saver = stateListSaver()) { mutableStateListOf(*plan.days.map { it.weighIn }.toTypedArray()) }
    var protein by rememberSaveable(plan) { mutableStateOf(plan.proteinG.toString()) }
    var proteinDays by rememberSaveable(plan) { mutableStateOf(plan.proteinDaysTarget.toString()) }
    var loss by rememberSaveable(plan) { mutableStateOf(plan.weeklyLossKg.fmtUpTo(2)) }
    var cardio by rememberSaveable(plan) { mutableStateOf(plan.cardioMinutes.toString()) }
    var logDays by rememberSaveable(plan) { mutableStateOf(plan.logDaysTarget.toString()) }

    fun build() = WeekPlan(
        days = (0..6).map { DayPlan(kinds[it], kcal[it].toIntOrNull()?.coerceIn(800, 6000) ?: plan.days[it].kcal, weigh[it]) },
        proteinG = protein.toIntOrNull()?.coerceIn(20, 400) ?: plan.proteinG,
        proteinDaysTarget = proteinDays.toIntOrNull()?.coerceIn(0, 7) ?: plan.proteinDaysTarget,
        weeklyLossKg = loss.toDecimal()?.coerceIn(0.0, 2.0) ?: plan.weeklyLossKg,
        cardioMinutes = cardio.toIntOrNull()?.coerceIn(5, 240) ?: plan.cardioMinutes,
        logDaysTarget = logDays.toIntOrNull()?.coerceIn(0, 7) ?: plan.logDaysTarget,
    )

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Editar plano") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val budget = (0..6).sumOf { kcal[it].toIntOrNull() ?: 0 }
            BuddySays(
                "${kinds.count { it == DayKind.TREINO }} treinos, ${kinds.count { it == DayKind.CARDIO }} de cardio. " +
                    "Orçamento: $budget kcal por semana (média ${budget / 7} por dia).",
                pt.weightwatcher.app.ui.components.Mood.HAPPY, title = "Resumo do plano",
            )
            SectionCard("Dias", icon = Icons.Default.EditNote, accent = Area.PLANO.color()) {
                (0..6).forEach { i ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(WEEKDAYS_LONG[i].replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            val on = weigh[i]
                            Text(
                                if (on) "⚖ Pesagem" else "Sem pesagem",
                                Modifier.clip(RoundedCornerShape(50)).clickable { weigh[i] = !on }
                                    .sticker(RoundedCornerShape(50), if (on) Area.PESO.color() else Color.Transparent, shadow = 0.dp,
                                        border = if (on) Area.PESO.color() else MaterialTheme.colorScheme.outline, borderWidth = 1.5.dp)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (on) onAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Segmented(DayKind.entries.map { it.short }, kinds[i].ordinal, kindColor(kinds[i]), Modifier.weight(1.4f)) { kinds[i] = DayKind.entries[it] }
                            DecimalField(kcal[i], { kcal[i] = it }, "kcal", Modifier.weight(1f), integer = true)
                        }
                    }
                }
                OutlinedButton(onClick = {
                    val s = WeekPlan.suggested(settings, weights.firstOrNull()?.weightKg)
                    s.days.forEachIndexed { i, d -> kinds[i] = d.kind; kcal[i] = d.kcal.toString(); weigh[i] = d.weighIn }
                }) { Text("Sugerir a partir do programa") }
            }
            SectionCard("Alvos", icon = Icons.Default.EmojiEvents, accent = Area.SUGESTOES.color()) {
                DecimalField(protein, { protein = it }, "Proteína por dia", Modifier.fillMaxWidth(), suffix = "g", integer = true)
                DecimalField(proteinDays, { proteinDays = it }, "Dias com a proteína cumprida (por semana)", Modifier.fillMaxWidth(), suffix = "dias", integer = true)
                DecimalField(logDays, { logDays = it }, "Dias com a comida registada (por semana)", Modifier.fillMaxWidth(), suffix = "dias", integer = true)
                DecimalField(cardio, { cardio = it }, "Duração do cardio leve", Modifier.fillMaxWidth(), suffix = "min", integer = true)
                DecimalField(loss, { loss = it }, "Perda de peso por semana", Modifier.fillMaxWidth(), suffix = "kg")
                Text("Um ritmo seguro costuma ser 0,5 a 1% do peso por semana.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { vm.savePlan(build()); onBack() }, Modifier.fillMaxWidth()) { Text("Guardar plano") }
            TextButton(onClick = { vm.resetPlan(); onBack() }, Modifier.align(Alignment.CenterHorizontally)) { Text("Voltar ao plano automático") }
        }
    }
}
