package pt.weightwatcher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.Meal
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.notify.ReminderConfig
import pt.weightwatcher.app.notify.ReminderLogic
import pt.weightwatcher.app.notify.ReminderType
import pt.weightwatcher.app.notify.Reminders
import pt.weightwatcher.app.plan.DayKind
import pt.weightwatcher.app.plan.WeekPlan
import pt.weightwatcher.app.plan.WeekStatus
import pt.weightwatcher.app.update.Updater
import pt.weightwatcher.app.workout.Programs
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class PlanTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private fun at(d: LocalDate, h: Int) = Dates.startOfDay(d) + h * 3600_000L

    @Test fun suggestedFollowsProgramAndKeepsAverage() {
        val s = UserSettings(dailyKcalGoal = 2000, activeProgramId = Programs.all.first { it.daysPerWeek == 3 }.id)
        val p = WeekPlan.suggested(s, 90.0)
        assertEquals(3, p.workoutsTarget)
        assertEquals(listOf(0, 2, 4), p.days.indices.filter { p.days[it].kind == DayKind.TREINO })
        // média da semana perto da meta diária (arredondamentos de 10 kcal)
        assertTrue(kotlin.math.abs(p.kcalBudget - 14000) <= 70)
        assertEquals(145, p.proteinG) // 1,6 g/kg de 90 kg, arredondado a 5
        assertEquals(3, p.weighInsTarget)
    }

    @Test fun encodeDecode() {
        val p = WeekPlan.suggested(UserSettings(proteinGoalG = 130), null).copy(weeklyLossKg = 0.75, cardioMinutes = 40)
        assertEquals(p, WeekPlan.decode(p.encode()))
        assertNull(WeekPlan.decode("lixo"))
    }

    @Test fun weekStatusCountsTargets() {
        val plan = WeekPlan.suggested(UserSettings(dailyKcalGoal = 2000, proteinGoalG = 100, activeProgramId = Programs.all.first { it.daysPerWeek == 3 }.id), null)
        val wed = monday.plusDays(2)
        val foods = listOf(
            FoodEntry(timestamp = at(monday, 13), meal = Meal.ALMOCO.name, name = "Frango", calories = 1900, proteinG = 110.0),
            FoodEntry(timestamp = at(monday.plusDays(1), 13), meal = Meal.ALMOCO.name, name = "Pizza", calories = 2600, proteinG = 60.0),
        )
        val weights = listOf(
            WeightEntry(timestamp = at(monday.minusDays(3), 8), weightKg = 90.0),
            WeightEntry(timestamp = at(monday, 8), weightKg = 89.6),
        )
        val sessions = listOf(WorkoutSession(id = 1, startedAt = at(monday, 18), endedAt = at(monday, 19), programId = null, dayName = "A", plan = null))
        val w = WeekStatus.compute(plan, monday, wed, foods, weights, sessions, setOf(monday.plusDays(1).toEpochDay()))
        val mon = w.days[0]
        assertTrue(mon.kcalOk && mon.proteinOk && mon.workoutDone && mon.weighed)
        assertEquals(1f, mon.score)
        assertTrue(w.days[1].kcalOver)
        assertEquals(1, w.workouts)
        assertEquals(1, w.proteinDays)
        assertEquals(2, w.logDays)
        assertEquals(-0.4, w.weightChangeKg!!, 0.001)
        assertTrue(w.days[2].isToday)
        assertTrue(w.days[3].isFuture)
        assertEquals(plan.days.take(3).sumOf { it.kcal }, w.kcalBudgetSoFar)
    }

    @Test fun reminderSkipsWhenAlreadyDone() {
        val plan = WeekPlan.suggested(UserSettings(dailyKcalGoal = 2000, activeProgramId = Programs.all.first { it.daysPerWeek == 3 }.id), null)
        val weights = listOf(WeightEntry(timestamp = at(monday, 8), weightKg = 80.0))
        fun ctx(meals: Set<Meal>, sessions: List<WorkoutSession>, foods: List<FoodEntry> = emptyList()) =
            ReminderLogic.Context(monday, plan, WeekStatus.compute(plan, monday, monday, foods, weights, sessions, emptySet()), meals, "Corpo inteiro A")
        // segunda: pesado, sem treino, sem jantar
        assertNull(ReminderLogic.decide(ReminderType.PESAGEM, ctx(emptySet(), emptyList())))
        val t = ReminderLogic.decide(ReminderType.TREINO, ctx(emptySet(), emptyList()))
        assertNotNull(t); assertTrue(t!!.text.contains("Corpo inteiro A"))
        val done = listOf(WorkoutSession(id = 1, startedAt = at(monday, 18), endedAt = at(monday, 19), programId = null, dayName = "A", plan = null))
        assertNull(ReminderLogic.decide(ReminderType.TREINO, ctx(emptySet(), done)))
        val lunch = listOf(FoodEntry(timestamp = at(monday, 13), meal = Meal.ALMOCO.name, name = "x", calories = 700))
        val j = ReminderLogic.decide(ReminderType.JANTAR, ctx(setOf(Meal.ALMOCO), emptyList(), lunch))!!
        assertTrue(j.text, j.text.contains("${plan.days[0].kcal - 700} kcal"))
        assertNull(ReminderLogic.decide(ReminderType.JANTAR, ctx(setOf(Meal.JANTAR), emptyList())))
    }

    @Test fun nextTrigger() {
        val now = LocalDateTime.of(2026, 12, 16, 10, 0) // quarta
        assertEquals(LocalDateTime.of(2026, 12, 16, 18, 0), Reminders.nextTrigger(ReminderType.TREINO, ReminderConfig(true, 18, 0), now))
        assertEquals(LocalDateTime.of(2026, 12, 17, 8, 0), Reminders.nextTrigger(ReminderType.PESAGEM, ReminderConfig(true, 8, 0), now))
        val r = Reminders.nextTrigger(ReminderType.RESUMO, ReminderConfig(true, 19, 0), now)
        assertEquals(DayOfWeek.SUNDAY, r.dayOfWeek); assertEquals(LocalDate.of(2026, 12, 20), r.toLocalDate())
    }

    @Test fun versionCompare() {
        assertTrue(Updater.isNewer("1.5.1", "1.5.0"))
        assertTrue(Updater.isNewer("v1.10", "1.9.9"))
        assertFalse(Updater.isNewer("1.5.0", "1.5.0"))
        assertFalse(Updater.isNewer("1.4.4", "1.5.0"))
    }
}
