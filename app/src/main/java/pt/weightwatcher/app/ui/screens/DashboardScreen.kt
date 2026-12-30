package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SystemUpdate
import pt.weightwatcher.app.ui.components.BuddySays
import pt.weightwatcher.app.ui.components.sticker
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import pt.weightwatcher.app.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.kg
import pt.weightwatcher.app.data.signedKg
import pt.weightwatcher.app.data.signed
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.ChartPoint
import pt.weightwatcher.app.ui.components.HeroCard
import pt.weightwatcher.app.ui.components.LineChart
import pt.weightwatcher.app.ui.components.ProgressRing
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.goTab
import pt.weightwatcher.app.ui.theme.AstraColors
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.color
import pt.weightwatcher.app.ui.theme.container
import pt.weightwatcher.app.ui.components.IconBubble
import androidx.compose.material.icons.automirrored.filled.ShowChart
import pt.weightwatcher.app.ui.theme.OverlineStyle
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardScreen(vm: AppViewModel, nav: NavHostController) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val measures by vm.measurements.collectAsStateWithLifecycle()
    val tips by vm.suggestions.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val week by vm.thisWeek.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val day by vm.day.collectAsStateWithLifecycle()
    val onHero = Color.White
    val todayStatus = week?.days?.firstOrNull { it.isToday }
    val program = Programs.byId(settings.activeProgramId)
    val programDay = week?.let { w -> programDays(w, program, sessions)[day] }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = ScreenPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Cabeçalho
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        pt.weightwatcher.app.plan.Voice.greeting() + " · " + Dates.dayName(day),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Astra", style = MaterialTheme.typography.headlineLarge)
                }
                FilledTonalIconButton(
                    onClick = { nav.navigate("settings") },
                    colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.sticker(CircleShape, MaterialTheme.colorScheme.surfaceContainer, shadow = 2.dp),
                ) { Icon(Icons.Default.Settings, "Definições") }
            }
        }

        // Nota do dia
        item {
            val line = pt.weightwatcher.app.plan.Voice.today(if (weights.isEmpty() && today.isEmpty()) null else todayStatus, week, programDay)
            BuddySays(line.text, line.mood)
        }

        // Versão nova disponível
        (update as? pt.weightwatcher.app.update.Updater.Check.Available)?.let { u ->
            item {
                Card(
                    Modifier.fillMaxWidth().clickable { nav.navigate("settings") },
                    colors = CardDefaults.cardColors(containerColor = Area.PLANO.color()),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SystemUpdate, null, tint = Color.White)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text("Versão ${u.info.version} disponível", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Toca para instalar. Os teus dados ficam.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
            }
        }

        // Destaque: peso atual e progresso para a meta
        item {
            val last = weights.firstOrNull()
            HeroCard {
                if (last == null) {
                    Text("COMEÇA AQUI", style = OverlineStyle, color = onHero.copy(alpha = 0.8f))
                    Text("Regista o teu primeiro peso", style = MaterialTheme.typography.headlineSmall, color = onHero)
                    Text("A partir daí acompanho a tua evolução, a meta e o IMC.", color = onHero.copy(alpha = 0.85f))
                } else {
                    val first = weights.last()
                    val monthAgo = weights.lastOrNull { it.timestamp >= Dates.startOfDay(day.minusDays(30)) }
                    val goal = settings.goalWeightKg
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("PESO ATUAL", style = OverlineStyle, color = onHero.copy(alpha = 0.8f))
                            Text("${last.weightKg.kg()} kg", style = MaterialTheme.typography.displaySmall, color = onHero)
                            val bits = listOfNotNull(
                                monthAgo?.takeIf { it != last }?.let { "${(last.weightKg - it.weightKg).signedKg()} kg em 30 dias" },
                                bmi(last.weightKg, settings.heightCm)?.let { "IMC ${it.fmt()}" },
                            )
                            if (bits.isNotEmpty()) Text(bits.joinToString(" · "), color = onHero.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                when {
                                    goal == null -> "Define a tua meta nas definições"
                                    last.weightKg > goal -> "Faltam ${(last.weightKg - goal).kg()} kg para os ${goal.kg()} kg"
                                    else -> "Meta de ${goal.kg()} kg atingida ✨"
                                },
                                color = onHero.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (goal != null && first.weightKg > goal) {
                            val p = ((first.weightKg - last.weightKg) / (first.weightKg - goal)).toFloat().coerceIn(0f, 1f)
                            ProgressRing(p, Modifier.size(84.dp), color = pt.weightwatcher.app.ui.theme.LocalPalette.current.pop, track = onHero.copy(alpha = 0.25f), stroke = 9.dp) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${(p * 100).toInt()}%", color = onHero, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text("da meta", color = onHero.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ações rápidas
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("Peso", Icons.Default.MonitorWeight, Area.PESO.color(), Modifier.weight(1f)) { nav.goTab("weight?add=true", restore = false) }
                QuickAction("Medidas", Icons.Default.Straighten, Area.MEDIDAS.color(), Modifier.weight(1f)) { nav.navigate("measures/add") }
                QuickAction("Refeição", Icons.Default.Restaurant, Area.COMIDA.color(), Modifier.weight(1f)) { nav.goTab("food?add=true", restore = false) }
                QuickAction("Treino", Icons.Default.FitnessCenter, Area.TREINO.color(), Modifier.weight(1f)) { nav.goTab("workout") }
            }
        }

        // Plano de hoje
        todayStatus?.let { d ->
            item {
                SectionCard(
                    "Hoje no plano", icon = kindIcon(d.plan.kind), accent = kindColor(d.plan.kind),
                    action = { TextButton(onClick = { nav.goTab("plan") }) { Text("Semana") } },
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TodayChip(
                            when (d.plan.kind) {
                                pt.weightwatcher.app.plan.DayKind.TREINO -> programDay ?: "Treino"
                                pt.weightwatcher.app.plan.DayKind.CARDIO -> "Cardio"
                                pt.weightwatcher.app.plan.DayKind.DESCANSO -> "Folga"
                            },
                            d.plan.kind.label, kindColor(d.plan.kind), d.moveOk && d.plan.kind != pt.weightwatcher.app.plan.DayKind.DESCANSO, Modifier.weight(1f),
                        )
                        TodayChip("${d.kcal}/${d.plan.kcal}", "kcal", if (d.kcalOver) MaterialTheme.colorScheme.error else Area.COMIDA.color(), d.kcalOk, Modifier.weight(1f))
                        TodayChip("${d.proteinG.fmt(0)}/${d.proteinTarget}", "g proteína", Area.PROTEINA.color(), d.proteinOk, Modifier.weight(1f))
                    }
                    week?.let { w ->
                        Text(
                            "Semana: ${w.workouts}/${w.plan.workoutsTarget} treinos · proteína ${w.proteinDays}/${w.plan.proteinDaysTarget} dias · ${w.weighIns}/${w.plan.weighInsTarget} pesagens",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Calorias
        item {
            val kcal = today.sumOf { it.calories }
            // o mesmo alvo do cartão "Hoje no plano": varia entre dias de treino e de folga
            val goal = todayStatus?.plan?.kcal ?: settings.dailyKcalGoal
            val over = kcal > goal
            SectionCard("Calorias de hoje", icon = Icons.Default.Restaurant, accent = Area.COMIDA.color(), action = { TextButton(onClick = { nav.goTab("food") }) { Text("Ver") } }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    ProgressRing(
                        kcal.toFloat() / goal, Modifier.size(104.dp),
                        color = if (over) MaterialTheme.colorScheme.error else Area.COMIDA.color(), stroke = 11.dp,
                        track = Area.COMIDA.color().copy(alpha = 0.15f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$kcal", style = MaterialTheme.typography.titleLarge)
                            Text("de $goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Macro(if (over) "Acima da meta" else "Restam", "${kotlin.math.abs(goal - kcal)} kcal", if (over) MaterialTheme.colorScheme.error else Area.COMIDA.color())
                        Macro("Proteína", "${today.sumOf { it.proteinG ?: 0.0 }.fmt(0)} g", Area.PROTEINA.color())
                        Macro("Refeições", "${today.size}", Area.SUGESTOES.color())
                    }
                }
            }
        }

        // Evolução do peso
        if (weights.size >= 2) item {
            SectionCard("Evolução · 90 dias", icon = Icons.AutoMirrored.Filled.ShowChart, accent = Area.PESO.color(), action = { TextButton(onClick = { nav.goTab("weight") }) { Text("Ver") } }) {
                LineChart(
                    weights.filter { it.timestamp >= Dates.startOfDay(day.minusDays(90)) }.map { ChartPoint(it.timestamp, it.weightKg) },
                    goal = settings.goalWeightKg, unit = " kg", height = 180.dp, color = Area.PESO.color(), label = "peso",
                )
            }
        }

        // Medidas e treino lado a lado
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val vol = volumeSeries(measures)
                val waist = latestByType(measures)[MeasurementType.CINTURA]
                Tile(
                    "Medidas", Icons.Default.Straighten, Area.MEDIDAS.color(), Modifier.weight(1f),
                    value = waist?.let { "${it.valueCm.fmt()} cm" } ?: vol.lastOrNull()?.let { "${it.y.fmt(0)} cm" } ?: "–",
                    caption = when {
                        waist != null -> "cintura" + if (vol.size > 1) " · vol. ${(vol.last().y - vol.first().y).signed()}" else ""
                        vol.isNotEmpty() -> "volume total"
                        else -> "ainda sem registos"
                    },
                ) { nav.goTab("weight?tab=1", restore = false) }
                val program = Programs.byId(settings.activeProgramId)
                val week = sessions.count { it.endedAt != null && it.startedAt >= Progress.weekStart() }
                Tile(
                    "Treino", Icons.Default.FitnessCenter, Area.TREINO.color(), Modifier.weight(1f),
                    value = "$week/${program.daysPerWeek}",
                    caption = if (sessions.any { it.endedAt == null }) "treino em curso" else "esta semana · ${Progress.nextDay(program, sessions).name}",
                ) { nav.goTab("workout") }
            }
        }

        // Sugestão
        tips?.foods?.firstOrNull()?.let { s ->
            item {
                val alt = s.rule.alternatives.first()
                Card(
                    Modifier.fillMaxWidth().clickable { nav.navigate("tips") },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Area.SUGESTOES.container()),
                ) {
                    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.Default.Lightbulb, null, tint = Area.SUGESTOES.color())
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Sugestão saudável", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("${s.rule.label}: ${s.timesEaten}× nos últimos dias (~${s.avgKcal} kcal).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("Experimenta: ${alt.name}" + if (alt.kcal > 0) " (~${alt.kcal} kcal)" else "", style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val fg = pt.weightwatcher.app.ui.components.onAccent()
    Card(
        modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = color),
        shadow = 3.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                Icon(icon, null, Modifier.size(30.dp), tint = fg)
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp).size(16.dp).clip(CircleShape).background(fg),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Add, null, Modifier.size(12.dp), tint = color) }
            }
            pt.weightwatcher.app.ui.components.AutoSizeText(label, style = MaterialTheme.typography.labelMedium, color = fg)
        }
    }
}

@Composable
private fun TodayChip(value: String, label: String, color: Color, ok: Boolean, modifier: Modifier) {
    Column(
        modifier.sticker(MaterialTheme.shapes.small, color.copy(alpha = if (pt.weightwatcher.app.ui.theme.LocalDark.current) 0.22f else 0.13f), shadow = 0.dp, border = color, borderWidth = 1.5.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            pt.weightwatcher.app.ui.components.AutoSizeText(value, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = color)
            if (ok) Icon(Icons.Default.Check, null, Modifier.size(16.dp), tint = Area.PROTEINA.color())
        }
        pt.weightwatcher.app.ui.components.AutoSizeText(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Macro(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Canvas(Modifier.size(8.dp)) { drawCircle(color) }
        Column(Modifier.padding(start = 10.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Tile(title: String, icon: ImageVector, color: Color, modifier: Modifier, value: String, caption: String, onClick: () -> Unit) {
    Card(
        modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(icon, color, size = 30.dp)
                Text("  $title", style = MaterialTheme.typography.labelLarge, color = color)
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}
