package pt.weightwatcher.app.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pt.weightwatcher.app.AstraApp
import pt.weightwatcher.app.MainActivity
import pt.weightwatcher.app.R
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.Meal
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.plan.DayKind
import pt.weightwatcher.app.plan.WeekPlan
import pt.weightwatcher.app.plan.WeekStatus
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Tipos de lembrete. [route] é o ecrã que abre ao tocar na notificação. */
enum class ReminderType(val id: Int, val label: String, val description: String, val hour: Int, val minute: Int, val route: String) {
    PESAGEM(1, "Pesagem", "Nos dias de pesagem do plano, se ainda não te pesaste.", 8, 0, "weight?add=true"),
    ALMOCO(2, "Registar o almoço", "Se ainda não há nada no almoço de hoje.", 14, 30, "food?add=true"),
    JANTAR(3, "Registar o jantar", "Com as calorias que faltam para o alvo do dia.", 21, 30, "food?add=true"),
    TREINO(4, "Treino do dia", "Nos dias de treino ou cardio do plano, se ainda não treinaste.", 18, 0, "workout"),
    RESUMO(5, "Resumo da semana", "Ao domingo: como correram os alvos da semana.", 19, 0, "plan"),
}

data class ReminderConfig(val enabled: Boolean, val hour: Int, val minute: Int) {
    val time: LocalTime get() = LocalTime.of(hour, minute)
}

data class ReminderSettings(val master: Boolean, val items: Map<ReminderType, ReminderConfig>) {
    fun active(t: ReminderType) = master && items[t]?.enabled == true
}

class ReminderStore(context: Context) {
    private val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<ReminderSettings> = _state

    private fun read() = ReminderSettings(
        master = prefs.getBoolean("master", false),
        items = ReminderType.entries.associateWith { t ->
            ReminderConfig(
                prefs.getBoolean("${t.name}.on", t != ReminderType.ALMOCO),
                prefs.getInt("${t.name}.h", t.hour),
                prefs.getInt("${t.name}.m", t.minute),
            )
        },
    )

    fun save(s: ReminderSettings) {
        val e = prefs.edit().putBoolean("master", s.master)
        s.items.forEach { (t, c) -> e.putBoolean("${t.name}.on", c.enabled).putInt("${t.name}.h", c.hour).putInt("${t.name}.m", c.minute) }
        e.apply()
        _state.value = s
    }
}

/** Decide se um lembrete deve sair e com que texto (lógica pura, testável). */
object ReminderLogic {
    data class Message(val title: String, val text: String)

    data class Context(
        val today: LocalDate,
        val plan: WeekPlan,
        val week: WeekStatus,
        val mealsToday: Set<Meal>,
        val programDayName: String?,
    )

    fun decide(type: ReminderType, c: Context): Message? {
        val day = c.week.days.first { it.date == c.today }
        val seed = c.today.toEpochDay().toInt()
        fun pick(vararg s: String) = s[((seed % s.size) + s.size) % s.size]
        return when (type) {
            ReminderType.PESAGEM -> if (!day.plan.weighIn || day.weighed) null else Message(
                "Hora da balança",
                pick("Dia de pesagem: de manhã, em jejum.", "Regista o peso de hoje para manter a média da semana certa."),
            )
            ReminderType.ALMOCO -> if (Meal.ALMOCO in c.mealsToday) null else Message(
                "O que foi o almoço?",
                pick("Regista agora, enquanto te lembras das quantidades.", "Ainda não há nada no almoço de hoje."),
            )
            ReminderType.JANTAR -> if (Meal.JANTAR in c.mealsToday) null else {
                val left = day.plan.kcal - day.kcal
                Message(
                    "Falta registar o jantar",
                    if (day.meals == 0) "Hoje ainda não há registos. Mesmo um valor aproximado ajuda."
                    else if (left > 0) "Tens ~$left kcal para o jantar dentro do alvo de hoje."
                    else "Hoje já passaste o alvo em ${-left} kcal. Regista na mesma: amanhã equilibra-se.",
                )
            }
            ReminderType.TREINO -> when {
                day.plan.kind == DayKind.TREINO && !day.workoutDone -> Message(
                    "Hoje é dia de treino",
                    (c.programDayName?.let { "Toca $it. " } ?: "") + pick("Ainda vais a tempo.", "Está no plano de hoje."),
                )
                day.plan.kind == DayKind.CARDIO && !day.moveOk -> Message(
                    "Cardio leve hoje",
                    "${c.plan.cardioMinutes} minutos a caminhar, bicicleta ou natação. Depois marca no plano.",
                )
                else -> null
            }
            ReminderType.RESUMO -> {
                val w = c.week
                val bits = listOfNotNull(
                    "${w.workouts}/${w.plan.workoutsTarget} treinos",
                    "proteína ${w.proteinDays}/${w.plan.proteinDaysTarget} dias",
                    w.weightChangeKg?.let { (if (it > 0) "+" else "") + it.fmtUpTo(2) + " kg" },
                )
                Message(
                    if (w.score >= 0.7f) "Boa semana" else "Resumo da semana",
                    bits.joinToString(" · ") + ". Vê o plano da próxima semana.",
                )
            }
        }
    }
}

object Reminders {
    const val CHANNEL = "lembretes"
    const val EXTRA_TYPE = "reminder"
    const val EXTRA_ROUTE = "route"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Pesagem, refeições, treino e resumo da semana"
            })
        }
    }

    /** Autorização dada e notificações não bloqueadas nas definições do Android. */
    fun enabled(ctx: Context) = canPost(ctx) && NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Próxima hora a que o lembrete deve tocar (o resumo só ao domingo). */
    fun nextTrigger(type: ReminderType, cfg: ReminderConfig, now: LocalDateTime): LocalDateTime {
        var t = now.toLocalDate().atTime(cfg.time)
        if (!t.isAfter(now)) t = t.plusDays(1)
        if (type == ReminderType.RESUMO) while (t.dayOfWeek != DayOfWeek.SUNDAY) t = t.plusDays(1)
        return t
    }

    /**
     * Hora a marcar quando a app arranca. O Android pode entregar o alarme uns minutos depois da hora; se a app
     * for aberta nesse intervalo, o lembrete em atraso ([planned]) mantém-se em vez de saltar para o dia seguinte.
     */
    fun resumeTrigger(planned: LocalDateTime?, next: LocalDateTime, now: LocalDateTime): LocalDateTime =
        if (planned != null && !planned.isAfter(now) && planned.isAfter(now.minusHours(1))) planned else next

    private fun pending(ctx: Context, type: ReminderType): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, type.id,
            Intent(ctx, ReminderReceiver::class.java).setAction("pt.weightwatcher.app.REMINDER").putExtra(EXTRA_TYPE, type.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Volta a marcar (ou cancela) todos os lembretes conforme as definições. */
    fun scheduleAll(ctx: Context, s: ReminderSettings, keepLate: Boolean = false) = ReminderType.entries.forEach { schedule(ctx, it, s, keepLate) }

    fun schedule(ctx: Context, type: ReminderType, s: ReminderSettings, keepLate: Boolean = false) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(ctx, type)
        am.cancel(pi)
        val prefs = ctx.getSharedPreferences("reminders", Context.MODE_PRIVATE)
        val key = "${type.name}.next"
        if (!s.active(type)) { prefs.edit().remove(key).apply(); return }
        val now = LocalDateTime.now()
        val next = nextTrigger(type, s.items.getValue(type), now)
        val planned = if (keepLate) prefs.getString(key, null)?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() } else null
        val at = resumeTrigger(planned, next, now)
        prefs.edit().putString(key, at.toString()).apply()
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // inexato (pode atrasar uns minutos), mas não precisa de permissão de alarmes exatos
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    fun post(ctx: Context, type: ReminderType, m: ReminderLogic.Message) {
        ensureChannel(ctx)
        if (!canPost(ctx)) return
        val open = PendingIntent.getActivity(
            ctx, 100 + type.id,
            Intent(ctx, MainActivity::class.java).putExtra(EXTRA_ROUTE, type.route).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_astra)
            .setColor(0xFF2F5BFF.toInt())
            .setContentTitle(m.title)
            .setContentText(m.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(m.text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(type.id, n) } catch (_: SecurityException) { }
    }

    /** Junta os dados de hoje e decide a mensagem. */
    suspend fun build(app: AstraApp, type: ReminderType, today: LocalDate = LocalDate.now()): ReminderLogic.Message? {
        val repo = app.repository
        val settings = repo.settings.state.value
        val weights = repo.weights.all()
        val plan = repo.plan.plan.value ?: WeekPlan.suggested(settings, weights.firstOrNull()?.weightKg)
        val start = WeekPlan.weekStart(today)
        val foods = repo.foods.range(Dates.startOfDay(start), Dates.startOfDay(start.plusDays(7)))
        val sessions = repo.workouts.allSessions()
        val week = WeekStatus.compute(plan, start, today, foods, weights, sessions, repo.plan.cardioDone.value)
        val mealsToday = foods.filter { Dates.toDate(it.timestamp) == today }.map { Meal.of(it.meal) }.toSet()
        val program = Programs.byId(settings.activeProgramId)
        return ReminderLogic.decide(type, ReminderLogic.Context(today, plan, week, mealsToday, Progress.nextDay(program, sessions).name))
    }
}

/** Recebe o alarme, decide se vale a pena notificar e marca o próximo. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AstraApp
        val type = intent.getStringExtra(Reminders.EXTRA_TYPE)?.let { n -> ReminderType.entries.firstOrNull { it.name == n } } ?: return
        val done = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                Reminders.build(app, type)?.let { Reminders.post(context, type, it) }
            } finally {
                Reminders.schedule(context, type, app.repository.reminders.state.value)
                done.finish()
            }
        }
    }
}

/** Depois de reiniciar o telemóvel, atualizar a app ou mudar a hora/fuso, os alarmes têm de ser marcados de novo. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as AstraApp
        val clockChanged = intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED
        Reminders.scheduleAll(context, app.repository.reminders.state.value, keepLate = !clockChanged)
    }
}
