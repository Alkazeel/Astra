package pt.weightwatcher.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.Sources
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.signed
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.data.kg
import pt.weightwatcher.app.data.signedKg
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.ChartPoint
import pt.weightwatcher.app.ui.components.ConfirmDelete
import pt.weightwatcher.app.ui.components.DateButton
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.LineChart
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.StatRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import pt.weightwatcher.app.ui.components.DeltaPill
import pt.weightwatcher.app.ui.components.EntryRow
import pt.weightwatcher.app.ui.components.ListHeader
import pt.weightwatcher.app.ui.components.MonthGroup
import pt.weightwatcher.app.ui.components.Pill
import pt.weightwatcher.app.ui.components.Segmented
import pt.weightwatcher.app.ui.components.AutoSizeText
import pt.weightwatcher.app.ui.components.deltaColor
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.LocalDark
import pt.weightwatcher.app.ui.theme.OverlineStyle
import pt.weightwatcher.app.ui.theme.color
import java.time.LocalDate

private val ranges = listOf(30 to "1M", 90 to "3M", 180 to "6M", 365 to "1A", 0 to "Tudo")

/** Separador "Peso" da barra inferior: o peso e, como submenu, as medidas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyScreen(vm: AppViewModel, nav: NavHostController, startTab: Int, startAdding: Boolean) {
    var tab by rememberSaveable { mutableIntStateOf(startTab.coerceIn(0, 1)) }
    var adding by rememberSaveable { mutableStateOf(startAdding) }
    val pesoColor = Area.PESO.color()
    val medColor = Area.MEDIDAS.color()
    val accent = if (tab == 0) pesoColor else medColor

    Scaffold(
        topBar = {
            Column {
                TopAppBar(title = { Text("Peso") })
                PrimaryTabRow(
                    selectedTabIndex = tab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    indicator = {
                        TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(tab, matchContentSize = false), width = 64.dp, color = accent)
                    },
                ) {
                    Tab(tab == 0, { tab = 0 }, text = { Text("Peso", maxLines = 1) }, icon = { Icon(Icons.Default.MonitorWeight, null) },
                        selectedContentColor = pesoColor, unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    Tab(tab == 1, { tab = 1 }, text = { Text("Medidas", maxLines = 1) }, icon = { Icon(Icons.Default.Straighten, null) },
                        selectedContentColor = medColor, unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (tab == 0) adding = true else nav.navigate("measures/add") },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text(if (tab == 0) "Registar peso" else "Registar medidas") },
                containerColor = accent, contentColor = pt.weightwatcher.app.ui.components.onAccent(),
            )
        },
    ) { pad ->
        val m = Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())
        if (tab == 0) WeightContent(vm, m) else MeasurementsContent(vm, nav, m)
    }

    if (adding) AddWeightDialog(onDismiss = { adding = false }, onSave = { vm.addWeight(it); adding = false })
}

@Composable
private fun WeightContent(vm: AppViewModel, modifier: Modifier) {
    val weights by vm.weights.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var range by rememberSaveable { mutableIntStateOf(90) }
    var toDelete by remember { mutableStateOf<WeightEntry?>(null) }
    val color = Area.PESO.color()
    val fatColor = Area.COMIDA.color()

    LazyColumn(modifier, contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionCard("Evolução", icon = Icons.AutoMirrored.Filled.ShowChart, accent = color) {
                Segmented(ranges.map { it.second }, ranges.indexOfFirst { it.first == range }, color) { range = ranges[it].first }
                val from = if (range == 0) 0L else Dates.startOfDay(LocalDate.now().minusDays(range.toLong()))
                val shown = weights.filter { it.timestamp >= from }
                LineChart(shown.map { ChartPoint(it.timestamp, it.weightKg) }, goal = settings.goalWeightKg, unit = " kg", color = color, label = "peso")
                if (shown.size >= 2) {
                    val newest = shown.first(); val oldest = shown.last()
                    val days = ((newest.timestamp - oldest.timestamp) / 86_400_000.0).coerceAtLeast(1.0)
                    val change = newest.weightKg - oldest.weightKg
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Variação", "${change.signedKg()} kg", deltaColor(change), Modifier.weight(1f))
                        StatTile("Por semana", "${(change / days * 7).signed(2)} kg", deltaColor(change), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("Mínimo", "${shown.minOf { it.weightKg }.kg()} kg", color, Modifier.weight(1f))
                        StatTile("Média", "${(shown.sumOf { it.weightKg } / shown.size).kg()} kg", color, Modifier.weight(1f))
                        StatTile("Máximo", "${shown.maxOf { it.weightKg }.kg()} kg", color, Modifier.weight(1f))
                    }
                    val goal = settings.goalWeightKg
                    val rate = change / days * 7
                    if (goal != null && newest.weightKg > goal && rate < -0.05) {
                        val weeks = ((newest.weightKg - goal) / -rate).toLong()
                        Text("A este ritmo chegas aos ${goal.kg()} kg por volta de ${Dates.day(LocalDate.now().plusWeeks(weeks))}.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Toca ou arrasta no gráfico para ver o valor de cada dia.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val withFat = shown.filter { it.bodyFatPct != null }
                if (withFat.size >= 2) {
                    Text("Massa gorda (%)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    LineChart(withFat.map { ChartPoint(it.timestamp, it.bodyFatPct!!) }, height = 150.dp, unit = "%", color = fatColor, label = "gordura", trend = false)
                }
            }
        }
        item { ListHeader("Registos", weights.size, color) }
        if (weights.isEmpty()) item {
            Text("Ainda não registaste nenhum peso. Usa o botão em baixo.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
        }
        val byMonth = weights.withIndex().groupBy { Dates.month(it.value.timestamp) }
        byMonth.forEach { (month, list) ->
            item(key = "m_$month") {
                val monthChange = list.first().value.weightKg - list.last().value.weightKg
                MonthGroup(
                    month,
                    summary = if (list.size > 1) ({ Pill("${list.size} registos · ${monthChange.signedKg()} kg", deltaColor(monthChange)) }) else null,
                    rows = list.map { (i, e) ->
                        @Composable {
                            val prev = weights.getOrNull(i + 1)
                            EntryRow(
                                ms = e.timestamp, color = color,
                                value = "${e.weightKg.kg()} kg",
                                detail = Dates.time(e.timestamp) + (e.note?.let { " · $it" } ?: ""),
                                delta = if (prev != null) ({ DeltaPill(e.weightKg - prev.weightKg, "kg") }) else null,
                                chips = listOfNotNull(
                                    e.bodyFatPct?.let { "gordura ${it.fmtUpTo(2)}%" },
                                    e.musclePct?.let { "músculo ${it.fmtUpTo(2)}%" },
                                    e.waterPct?.let { "água ${it.fmtUpTo(2)}%" },
                                    e.visceralFat?.let { "visceral ${it.fmtUpTo(2, 0)}" },
                                ),
                                leading = if (e.source != Sources.MANUAL) ({ Icon(Icons.Default.Bluetooth, "Balança", Modifier.size(16.dp), tint = color) }) else null,
                                onDelete = { toDelete = e },
                            )
                        }
                    },
                )
            }
        }
    }
    toDelete?.let { e -> ConfirmDelete("${e.weightKg.kg()} kg em ${Dates.day(e.timestamp)}", { vm.deleteWeight(e) }, { toDelete = null }) }
}

/** Pequeno bloco de estatística com fundo colorido. */
@Composable
fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(MaterialTheme.shapes.small).background(color.copy(alpha = if (LocalDark.current) 0.18f else 0.09f)).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        AutoSizeText(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        AutoSizeText(label.uppercase(), style = OverlineStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddWeightDialog(onDismiss: () -> Unit, onSave: (WeightEntry) -> Unit) {
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var weight by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf("") }
    var water by rememberSaveable { mutableStateOf("") }
    var visceral by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var more by rememberSaveable { mutableStateOf(false) }
    val w = weight.toDecimal()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registar peso") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DateButton(date, { date = it })
                DecimalField(weight, { weight = it }, "Peso", Modifier.fillMaxWidth(), suffix = "kg")
                if (!more) TextButton(onClick = { more = true }) { Text("+ Composição corporal (opcional)") }
                else {
                    DecimalField(fat, { fat = it }, "Massa gorda", Modifier.fillMaxWidth(), suffix = "%")
                    DecimalField(muscle, { muscle = it }, "Massa muscular", Modifier.fillMaxWidth(), suffix = "%")
                    DecimalField(water, { water = it }, "Água", Modifier.fillMaxWidth(), suffix = "%")
                    DecimalField(visceral, { visceral = it }, "Gordura visceral", Modifier.fillMaxWidth())
                }
                OutlinedTextField(note, { note = it }, label = { Text("Nota (opcional)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = w != null && w in 20.0..400.0, onClick = {
                onSave(WeightEntry(
                    timestamp = if (date == LocalDate.now()) System.currentTimeMillis() else Dates.atNowTime(date),
                    weightKg = w!!,
                    bodyFatPct = fat.toDecimal(), musclePct = muscle.toDecimal(), waterPct = water.toDecimal(),
                    visceralFat = visceral.toDecimal(), note = note.ifBlank { null },
                ))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
