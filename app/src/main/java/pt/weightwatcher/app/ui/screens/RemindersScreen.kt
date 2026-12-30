package pt.weightwatcher.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import pt.weightwatcher.app.AstraApp
import pt.weightwatcher.app.notify.ReminderType
import pt.weightwatcher.app.notify.Reminders
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.ui.components.BuddySays
import pt.weightwatcher.app.ui.components.Mood
import pt.weightwatcher.app.ui.components.SectionCard
import pt.weightwatcher.app.ui.components.onAccent
import pt.weightwatcher.app.ui.components.sticker
import pt.weightwatcher.app.ui.theme.Area
import pt.weightwatcher.app.ui.theme.color

private fun ReminderType.icon(): ImageVector = when (this) {
    ReminderType.PESAGEM -> Icons.Default.MonitorWeight
    ReminderType.ALMOCO -> Icons.Default.Restaurant
    ReminderType.JANTAR -> Icons.Default.DinnerDining
    ReminderType.TREINO -> Icons.Default.FitnessCenter
    ReminderType.RESUMO -> Icons.Default.EmojiEvents
}

@Composable
private fun ReminderType.tint(): Color = when (this) {
    ReminderType.PESAGEM -> Area.PESO.color()
    ReminderType.ALMOCO, ReminderType.JANTAR -> Area.COMIDA.color()
    ReminderType.TREINO -> Area.TREINO.color()
    ReminderType.RESUMO -> Area.SUGESTOES.color()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val s by vm.reminders.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ReminderType?>(null) }
    var denied by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // volta a verificar ao regressar das definições do Android
    var allowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(s.master) { allowed = Reminders.enabled(ctx); if (allowed) denied = false; onPauseOrDispose { } }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok
        if (ok) vm.saveReminders(ctx, s.copy(master = true))
    }
    fun setMaster(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33 && !Reminders.canPost(ctx)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else vm.saveReminders(ctx, s.copy(master = on))
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Lembretes") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BuddySays(
                if (s.master) "Só recebes avisos quando fazem falta: se já te pesaste, registaste ou treinaste, o lembrete não aparece."
                else "Lembretes de pesagem, refeições, treino e resumo da semana, ligados ao teu plano.",
                Mood.HAPPY, title = "Lembretes",
            )
            SectionCard(null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notificações", style = MaterialTheme.typography.titleMedium)
                        Text(if (s.master) "Ligadas" else "Desligadas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = s.master, onCheckedChange = { setMaster(it) })
                }
                if (denied || (s.master && !allowed)) {
                    Text("O Android está a bloquear as notificações da Astra, por isso os lembretes não aparecem.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = {
                        ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }) { Text("Abrir definições do Android") }
                }
            }
            SectionCard("Quando") {
                ReminderType.entries.forEach { t ->
                    val c = s.items.getValue(t)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).sticker(RoundedCornerShape(10.dp), t.tint(), shadow = 2.dp), contentAlignment = Alignment.Center) {
                            Icon(t.icon(), null, Modifier.size(20.dp), tint = onAccent())
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(t.label, style = MaterialTheme.typography.titleSmall)
                            Text(t.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { editing = t }, enabled = s.master) {
                            Text((if (t == ReminderType.RESUMO) "Dom " else "") + "%02d:%02d".format(c.hour, c.minute))
                        }
                        Switch(checked = c.enabled, enabled = s.master, onCheckedChange = { on ->
                            vm.saveReminders(ctx, s.copy(items = s.items + (t to c.copy(enabled = on))))
                        })
                    }
                }
            }
            OutlinedButton(onClick = {
                scope.launch {
                    val app = ctx.applicationContext as AstraApp
                    val m = Reminders.build(app, ReminderType.JANTAR) ?: pt.weightwatcher.app.notify.ReminderLogic.Message("Astra", "É assim que os lembretes aparecem.")
                    Reminders.post(ctx, ReminderType.JANTAR, m)
                }
            }, enabled = s.master, modifier = Modifier.fillMaxWidth()) { Text("Enviar um lembrete de teste") }
            Text("Os lembretes podem chegar uns minutos depois da hora marcada: o Android junta-os para poupar bateria.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    editing?.let { t ->
        val c = s.items.getValue(t)
        val state = rememberTimePickerState(c.hour, c.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(t.label) },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveReminders(ctx, s.copy(items = s.items + (t to c.copy(hour = state.hour, minute = state.minute))))
                    editing = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar") } },
        )
    }
}
