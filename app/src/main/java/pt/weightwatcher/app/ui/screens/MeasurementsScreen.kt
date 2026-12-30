package pt.weightwatcher.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import pt.weightwatcher.app.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.MeasurementEntry
import pt.weightwatcher.app.data.MeasurementGuide
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.signed
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.BodyFigure
import pt.weightwatcher.app.ui.components.ChartPoint
import pt.weightwatcher.app.ui.components.ConfirmDelete
import pt.weightwatcher.app.ui.components.DateButton
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.LineChart
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.StatRow
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import pt.weightwatcher.app.ui.components.DeltaPill
import pt.weightwatcher.app.ui.components.EntryRow
import pt.weightwatcher.app.ui.components.ListHeader
import pt.weightwatcher.app.ui.components.MonthGroup
import pt.weightwatcher.app.ui.components.deltaColor
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.color
import java.io.File
import java.time.LocalDate

/** Miniatura: a fotografia de referência do utilizador ou, se não houver, a silhueta. */
@Composable
fun GuideThumb(type: MeasurementType, guide: MeasurementGuide?, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val path = guide?.photoPath
        if (path != null && File(path).exists()) {
            AsyncImage(model = File(path), contentDescription = type.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            BodyFigure(type, Modifier.fillMaxSize().padding(4.dp))
        }
    }
}

/** Conteúdo do submenu "Medidas" (dentro do separador Peso). */
@Composable
fun MeasurementsContent(vm: AppViewModel, nav: NavHostController, modifier: Modifier) {
    val entries by vm.measurements.collectAsStateWithLifecycle()
    val guides by vm.guides.collectAsStateWithLifecycle()
    val byType = entries.groupBy { it.type }
    val color = Area.MEDIDAS.color()

    LazyColumn(modifier, contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionCard("Volume total", icon = Icons.Default.Straighten, accent = color) {
                Text("Soma de todas as medidas: resume numa linha se o corpo está a diminuir.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val vol = volumeSeries(entries)
                LineChart(vol, unit = " cm", height = 190.dp, color = color, label = "volume")
                if (vol.size >= 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val d = vol.last().y - vol.first().y
                    StatTile("Atual", "${vol.last().y.fmt(0)} cm", color, Modifier.weight(1f))
                    StatTile("Início", "${vol.first().y.fmt(0)} cm", color, Modifier.weight(1f))
                    StatTile("Variação", "${d.signed()} cm", deltaColor(d), Modifier.weight(1f))
                }
            }
        }
        item { ListHeader("As tuas medidas", MeasurementType.entries.size, color) }
        item {
            Text("Toca numa medida para ver o histórico e pôr uma fotografia de referência.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        }
        item {
            Card(
                Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                MeasurementType.entries.forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 88.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    val list = byType[t.name].orEmpty().sortedByDescending { it.timestamp }
                    val last = list.firstOrNull()
                    val first = list.lastOrNull()
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.navigate("measures/${t.name}") }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        GuideThumb(t, guides[t.name], Modifier.size(62.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(t.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (last == null) "Sem registos" else "${list.size} registo${if (list.size > 1) "s" else ""} · ${Dates.day(last.timestamp)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(last?.let { "${it.valueCm.fmt()} cm" } ?: "–", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, color = if (last != null) color else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (last != null && first != null && first != last) DeltaPill(last.valueCm - first.valueCm, "cm")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMeasurementsScreen(vm: AppViewModel, onDone: () -> Unit) {
    val entries by vm.measurements.collectAsStateWithLifecycle()
    val guides by vm.guides.collectAsStateWithLifecycle()
    val latest = latestByType(entries)
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    // rememberSaveable: as medidas já escritas não se perdem ao rodar o ecrã
    val values = rememberSaveable(saver = androidx.compose.runtime.saveable.listSaver(
        save = { m -> m.map { (t, v) -> "${t.name}=$v" } },
        restore = { l -> mutableStateMapOf<MeasurementType, String>().apply { l.forEach { e -> MeasurementType.of(e.substringBefore('='))?.let { put(it, e.substringAfter('=')) } } } },
    )) { mutableStateMapOf<MeasurementType, String>() }
    var saved by remember { mutableStateOf(false) }
    val parsed = values.mapNotNull { (t, v) -> v.toDecimal()?.takeIf { it in 5.0..300.0 }?.let { t to it } }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Registar medidas") },
            navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
            actions = {
                TextButton(enabled = parsed.isNotEmpty() && !saved, onClick = {
                    saved = true
                    val ts = if (date == LocalDate.now()) System.currentTimeMillis() else Dates.atNowTime(date)
                    vm.addMeasurements(parsed.map { (t, v) -> MeasurementEntry(timestamp = ts, type = t.name, valueCm = v) })
                    onDone()
                }) { Text("Guardar") }
            },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                DateButton(date, { date = it })
                Text("Preenche só as medidas que tirares hoje. Mede sempre à mesma hora, de preferência de manhã em jejum.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
            items(MeasurementType.entries) { t ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GuideThumb(t, guides[t.name], Modifier.size(width = 72.dp, height = 96.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(t.label, style = MaterialTheme.typography.titleMedium)
                            Text(guides[t.name]?.notes ?: t.howTo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DecimalField(
                                values[t] ?: "", { values[t] = it }, "cm", Modifier.fillMaxWidth(),
                                suffix = "cm", placeholder = latest[t]?.let { "último ${it.valueCm.fmt()}" },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementDetailScreen(vm: AppViewModel, type: MeasurementType, onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by vm.measurements.collectAsStateWithLifecycle()
    val guides by vm.guides.collectAsStateWithLifecycle()
    val guide = guides[type.name]
    val list = entries.filter { it.type == type.name }.sortedByDescending { it.timestamp }
    val color = Area.MEDIDAS.color()
    var toDelete by remember { mutableStateOf<MeasurementEntry?>(null) }
    var adding by remember { mutableStateOf(false) }
    var notes by remember(guide?.notes) { mutableStateOf(guide?.notes ?: "") }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val photoFailed = { android.widget.Toast.makeText(context, "Não consegui abrir essa fotografia.", android.widget.Toast.LENGTH_LONG).show() }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.setGuidePhoto(type, it, photoFailed) }
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { vm.setGuidePhoto(type, it, photoFailed) }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(type.label) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()),
            contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SectionCard("Onde medir", icon = Icons.Default.Straighten, accent = color) {
                    GuideThumb(type, guide, Modifier.fillMaxWidth().height(300.dp))
                    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val f = File(dir, "guide_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
                            cameraUri = uri
                            takePhoto.launch(uri)
                        }, colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) { Icon(Icons.Default.PhotoCamera, null); Text(" Câmara", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = {
                            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, colors = ButtonDefaults.outlinedButtonColors(contentColor = color)) { Icon(Icons.Default.PhotoLibrary, null); Text(" Galeria", maxLines = 1, softWrap = false) }
                        if (guide?.photoPath != null) IconButton(onClick = { vm.removeGuidePhoto(type) }) { Icon(Icons.Default.DeleteOutline, "Remover foto") }
                    }
                    Text(type.howTo, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        notes, { notes = it }, label = { Text("As minhas notas (ex.: 3 dedos acima do umbigo)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (notes != (guide?.notes ?: "")) TextButton(onClick = { vm.setGuideNotes(type, notes) }) { Text("Guardar notas") }
                }
            }
            item {
                SectionCard("Evolução", icon = Icons.AutoMirrored.Filled.ShowChart, accent = color) {
                    LineChart(list.map { ChartPoint(it.timestamp, it.valueCm) }, unit = " cm", color = color, label = type.label.lowercase())
                    if (list.size >= 2) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val d = list.first().valueCm - list.last().valueCm
                        StatTile("Atual", "${list.first().valueCm.fmt()} cm", color, Modifier.weight(1f))
                        StatTile("Mínimo", "${list.minOf { it.valueCm }.fmt()} cm", color, Modifier.weight(1f))
                        StatTile("Variação", "${d.signed()} cm", deltaColor(d), Modifier.weight(1f))
                    }
                    Button(onClick = { adding = true }, colors = ButtonDefaults.buttonColors(containerColor = color)) {
                        Icon(Icons.Default.Add, null); Text(" Adicionar valor")
                    }
                }
            }
            item { ListHeader("Registos", list.size, color) }
            list.withIndex().groupBy { Dates.month(it.value.timestamp) }.forEach { (month, group) ->
                item(key = "m_$month") {
                    MonthGroup(month, rows = group.map { (i, e) ->
                        @Composable {
                            val prev = list.getOrNull(i + 1)
                            EntryRow(
                                ms = e.timestamp, color = color, value = "${e.valueCm.fmt()} cm", detail = Dates.time(e.timestamp),
                                delta = if (prev != null) ({ DeltaPill(e.valueCm - prev.valueCm, "cm") }) else null,
                                onDelete = { toDelete = e },
                            )
                        }
                    })
                }
            }
        }
    }

    if (adding) {
        var date by remember { mutableStateOf(LocalDate.now()) }
        var v by remember { mutableStateOf("") }
        val value = v.toDecimal()
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(type.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateButton(date, { date = it })
                    DecimalField(v, { v = it }, "Medida", Modifier.fillMaxWidth(), suffix = "cm")
                }
            },
            confirmButton = {
                TextButton(enabled = value != null && value in 5.0..300.0, onClick = {
                    val ts = if (date == LocalDate.now()) System.currentTimeMillis() else Dates.atNowTime(date)
                    vm.addMeasurements(listOf(MeasurementEntry(timestamp = ts, type = type.name, valueCm = value!!)))
                    adding = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancelar") } },
        )
    }
    toDelete?.let { e -> ConfirmDelete("${type.label}: ${e.valueCm.fmt()} cm em ${Dates.day(e.timestamp)}", { vm.deleteMeasurement(e) }, { toDelete = null }) }
}
