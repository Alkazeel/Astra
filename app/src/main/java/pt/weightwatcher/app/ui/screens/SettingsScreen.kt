package pt.weightwatcher.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import pt.weightwatcher.app.ui.theme.Palettes
import pt.weightwatcher.app.ui.components.Segmented
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SystemUpdate
import pt.weightwatcher.app.ui.theme.color
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.weightwatcher.app.data.fmt
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.DecimalField
import pt.weightwatcher.app.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, nav: androidx.navigation.NavHostController, onBack: () -> Unit) {
    val context = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    var height by remember { mutableStateOf(s.heightCm?.fmtUpTo(1, 0) ?: "") }
    var goal by remember { mutableStateOf(s.goalWeightKg?.fmtUpTo(2) ?: "") }
    var kcal by remember { mutableStateOf(s.dailyKcalGoal.toString()) }
    var protein by remember { mutableStateOf(s.proteinGoalG?.toString() ?: "") }
    var rest by remember { mutableStateOf(s.restSeconds.toString()) }
    var saved by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Definições") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard("Aparência", icon = Icons.Default.Palette, accent = MaterialTheme.colorScheme.primary) {
                Text("Modo", style = MaterialTheme.typography.titleSmall)
                val modes = listOf("system" to "Automático", "light" to "Claro", "dark" to "Escuro")
                Segmented(modes.map { it.second }, modes.indexOfFirst { it.first == s.themeMode }.coerceAtLeast(0), MaterialTheme.colorScheme.primary) {
                    vm.saveSettings(s.copy(themeMode = modes[it].first))
                }
                Text("Automático segue o modo do telemóvel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Tema de cor", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Palettes.all.forEach { p ->
                        val sel = s.palette == p.id
                        Column(
                            Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable { vm.saveSettings(s.copy(palette = p.id)) }.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                Modifier.size(44.dp)
                                    .border(if (sel) 3.dp else 0.dp, if (sel) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                    .padding(if (sel) 5.dp else 0.dp)
                                    .clip(CircleShape).background(Brush.linearGradient(p.gradient)),
                                contentAlignment = Alignment.Center,
                            ) { if (sel) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                            pt.weightwatcher.app.ui.components.AutoSizeText(p.name, style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Text("As áreas mantêm sempre a sua cor: peso roxo, medidas turquesa, comida laranja e treino coral.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionCard("Lembretes", icon = Icons.Default.Notifications, accent = pt.weightwatcher.app.ui.theme.Area.SUGESTOES.color(),
                action = { androidx.compose.material3.TextButton(onClick = { nav.navigate("reminders") }) { Text("Abrir") } }) {
                val r by vm.reminders.collectAsStateWithLifecycle()
                Text(if (r.master) "Ligados: pesagem, refeições, treino e resumo da semana, conforme o teu plano." else "Desligados. Liga-os para receberes avisos de pesagem, refeições e treino.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            UpdatesCard(vm, s)
            SectionCard("Perfil e metas") {
                DecimalField(height, { height = it; saved = false }, "Altura", Modifier.fillMaxWidth(), suffix = "cm")
                DecimalField(goal, { goal = it; saved = false }, "Peso-meta", Modifier.fillMaxWidth(), suffix = "kg")
                DecimalField(kcal, { kcal = it; saved = false }, "Meta diária de calorias", Modifier.fillMaxWidth(), suffix = "kcal", integer = true)
                DecimalField(protein, { protein = it; saved = false }, "Meta diária de proteína (opcional)", Modifier.fillMaxWidth(), suffix = "g", integer = true)
                DecimalField(rest, { rest = it; saved = false }, "Descanso entre séries (treino)", Modifier.fillMaxWidth(), suffix = "s", integer = true)
                Text("Para perder cerca de 0,5 kg por semana, a meta de calorias costuma ser ~500 kcal abaixo do que gastas por dia.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val ownPlan by vm.planCustomised.collectAsStateWithLifecycle()
                if (ownPlan) Text("Tens um plano semanal teu: as calorias e a proteína de cada dia mudam-se no separador Semana, no lápis.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = {
                    val h = height.toDecimal()?.let { if (it < 3) it * 100 else it } // aceita 1,78 m
                    val n = s.copy(
                        heightCm = if (height.isBlank()) null else h?.takeIf { it in 100.0..250.0 } ?: s.heightCm,
                        goalWeightKg = if (goal.isBlank()) null else goal.toDecimal()?.takeIf { it in 20.0..400.0 } ?: s.goalWeightKg,
                        dailyKcalGoal = kcal.toIntOrNull()?.takeIf { it in 800..6000 } ?: s.dailyKcalGoal,
                        proteinGoalG = protein.toIntOrNull()?.takeIf { it > 0 },
                        restSeconds = rest.toIntOrNull()?.takeIf { it in 10..600 } ?: s.restSeconds,
                    )
                    vm.saveSettings(n)
                    // mostra o que ficou mesmo guardado: valores impossíveis voltam ao anterior
                    height = n.heightCm?.fmtUpTo(1, 0) ?: ""; goal = n.goalWeightKg?.fmtUpTo(2) ?: ""
                    kcal = n.dailyKcalGoal.toString(); protein = n.proteinGoalG?.toString() ?: ""; rest = n.restSeconds.toString()
                    saved = true
                }) { Text(if (saved) "Guardado ✓" else "Guardar") }
            }
            SectionCard("Cópia de segurança") {
                Text("Os dados ficam só neste telemóvel. Exporta um CSV (abre no Excel) e guarda-o no Drive, email, etc.",
                    style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    vm.exportCsv { f ->
                        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, "Exportar dados"))
                    }
                }) { Icon(Icons.Default.FileDownload, null); Text(" Exportar CSV") }
            }
            SectionCard("Balança Bluetooth") {
                Icon(Icons.Default.Bluetooth, null, tint = MaterialTheme.colorScheme.primary)
                Text("Em breve: ligação direta à balança. Os registos já estão preparados para receber peso, gordura, água, músculo e osso automaticamente.",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun UpdatesCard(vm: AppViewModel, s: pt.weightwatcher.app.data.UserSettings) {
    val ctx = LocalContext.current
    val check by vm.update.collectAsStateWithLifecycle()
    val progress by vm.updateProgress.collectAsStateWithLifecycle()
    var repo by remember { mutableStateOf(s.updateRepo) }
    SectionCard("Atualizações", icon = Icons.Default.SystemUpdate, accent = pt.weightwatcher.app.ui.theme.Area.PLANO.color()) {
        Text("Versão instalada: ${pt.weightwatcher.app.update.Updater.currentVersion}", style = MaterialTheme.typography.titleSmall)
        Text("A Astra procura versões novas no GitHub e instala por cima (os dados ficam). O Android pede sempre para confirmares.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.OutlinedTextField(repo, { repo = it.trim() }, label = { Text("Repositório (utilizador/nome)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        when (val c = check) {
            is pt.weightwatcher.app.update.Updater.Check.Available -> {
                Text("Há uma versão nova: ${c.info.version}", style = MaterialTheme.typography.titleSmall, color = pt.weightwatcher.app.ui.theme.Area.PROTEINA.color())
                if (c.info.notes.isNotBlank()) Text(c.info.notes.take(600), style = MaterialTheme.typography.bodySmall)
                val p = progress
                if (p != null) androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                else Button(onClick = { vm.installUpdate(ctx, c.info) }) { Text("Descarregar e instalar") }
            }
            pt.weightwatcher.app.update.Updater.Check.UpToDate -> Text("Estás na versão mais recente ✓", style = MaterialTheme.typography.bodyMedium)
            pt.weightwatcher.app.update.Updater.Check.NotConfigured -> Text("Escreve o repositório para ativar.", style = MaterialTheme.typography.bodyMedium)
            is pt.weightwatcher.app.update.Updater.Check.Failed -> Text(c.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            null -> {}
        }
        OutlinedButton(onClick = {
            if (repo != s.updateRepo) vm.saveSettings(s.copy(updateRepo = repo))
            vm.checkUpdate()
        }) { Text("Procurar atualizações") }
    }
}
