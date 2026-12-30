package pt.weightwatcher.app

import android.net.Uri
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import pt.weightwatcher.app.data.Dates
import pt.weightwatcher.app.data.FoodEntry
import pt.weightwatcher.app.data.MeasurementType
import pt.weightwatcher.app.data.WeightEntry
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.data.clean
import pt.weightwatcher.app.data.toDecimal
import pt.weightwatcher.app.notify.Reminders
import pt.weightwatcher.app.plan.Voice
import pt.weightwatcher.app.plan.WeekPlan
import pt.weightwatcher.app.plan.WeekStatus
import pt.weightwatcher.app.data.UserSettings
import pt.weightwatcher.app.ui.AppViewModel
import pt.weightwatcher.app.workout.Progress
import pt.weightwatcher.app.workout.label
import java.time.LocalDate
import java.time.LocalDateTime

/** Erros encontrados na revisão da 1.5.2, para não voltarem. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class ReviewFixesTest {
    private val min = 60_000L

    @Test fun quarterKiloPlatesAreNotRounded() {
        assertEquals("21,25 kg × 8", WorkoutSet(sessionId = 1, exercise = "x", weightKg = 21.25, reps = 8, timestamp = 0).label())
        assertEquals(21.25, 21.25.clean(2).toDecimal()!!, 0.0)
        assertEquals("60 kg × 8", WorkoutSet(sessionId = 1, exercise = "x", weightKg = 60.0, reps = 8, timestamp = 0).label())
        assertEquals("12,5", 12.5.clean()); assertEquals("12", 12.0.clean())
    }

    @Test fun forgottenWorkoutEndsAfterLastSet() {
        assertEquals(45 * min, Progress.endTime(0, 40 * min, 45 * min))
        assertEquals(45 * min, Progress.endTime(0, 40 * min, 20 * 60 * min))
    }

    @Test fun setAddedToOldWorkoutKeepsItsDate() {
        val old = WorkoutSession(id = 1, startedAt = 0, endedAt = 60 * min)
        assertEquals(40 * min + 1000, Progress.setTime(old, 40 * min, 999 * min))
        assertEquals(999 * min, Progress.setTime(old.copy(endedAt = null), 40 * min, 999 * min))
    }

    @Test fun lateReminderIsKeptWhenAppOpens() {
        val eight = LocalDateTime.of(2026, 12, 16, 8, 0)
        val tomorrow = eight.plusDays(1)
        assertEquals(eight, Reminders.resumeTrigger(eight, tomorrow, eight.plusMinutes(5)))
        assertEquals(tomorrow, Reminders.resumeTrigger(eight, tomorrow, eight.plusHours(3)))
        assertEquals(tomorrow, Reminders.resumeTrigger(null, tomorrow, eight))
    }

    @Test fun pastWeekIsNotToldToKeepGoing() {
        val plan = WeekPlan.suggested(UserSettings(), null)
        val start = LocalDate.of(2026, 12, 7)
        val w = WeekStatus.compute(plan, start, start.plusDays(10), emptyList(), emptyList(), emptyList(), emptySet())
        assertEquals("Esta semana ficou abaixo do plano.", Voice.week(w).text)
    }

    @Test fun midWeekIsComparedWithDaysGone() {
        val plan = WeekPlan.suggested(UserSettings(), null)
        val mon = LocalDate.of(2026, 12, 7)
        fun food(d: LocalDate) = FoodEntry(timestamp = Dates.at(d, 13), meal = "ALMOCO", name = "x", calories = 1900, proteinG = 200.0)
        // segunda e terça cumpridas, hoje é quarta: vai a bom ritmo, mesmo com menos de metade dos alvos da semana
        val w = WeekStatus.compute(plan, mon, mon.plusDays(2), listOf(food(mon), food(mon.plusDays(1))),
            listOf(WeightEntry(timestamp = Dates.at(mon, 8), weightKg = 80.0)),
            listOf(WorkoutSession(id = 1, startedAt = Dates.at(mon, 18), endedAt = Dates.at(mon, 19))), emptySet())
        assertTrue(w.score < 0.5f)
        assertTrue(Voice.week(w).text.startsWith("Boa semana"))
        assertTrue(Voice.week(WeekStatus.compute(plan, mon, mon, emptyList(), emptyList(), emptyList(), emptySet())).text.startsWith("Semana nova"))
    }

    @Test fun dayChangeMovesTheShownWeek() {
        val vm = AppViewModel((RuntimeEnvironment.getApplication() as AstraApp).repository)
        val next = LocalDate.now().plusWeeks(1)
        vm.refreshDay(next)
        assertEquals(next, vm.day.value)
        assertEquals(WeekPlan.weekStart(next), vm.weekShown.value)
        // a ver outra semana: fica onde estava
        val other = WeekPlan.weekStart(next).minusWeeks(5)
        vm.weekShown.value = other
        vm.refreshDay(next.plusWeeks(1))
        assertEquals(other, vm.weekShown.value)
    }

    @Test fun csvOpensInPortugueseExcel() = runBlocking {
        val repo = (RuntimeEnvironment.getApplication() as AstraApp).repository
        repo.weights.insert(WeightEntry(timestamp = Dates.at(LocalDate.of(2026, 12, 1), 8), weightKg = 82.35))
        repo.foods.insert(FoodEntry(timestamp = Dates.at(LocalDate.of(2026, 12, 1), 13), meal = "ALMOCO", name = "Pão", calories = 135, proteinG = 4.5))
        val csv = repo.exportCsv().readText()
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv, csv.contains("2026-12-01 08:00;\"manual\";82,35;kg"))
        assertTrue(csv, csv.contains("P=4,5"))
    }

    @Test fun unreadablePhotoDoesNotCrash() = runBlocking {
        val repo = (RuntimeEnvironment.getApplication() as AstraApp).repository
        assertFalse(repo.setGuidePhoto(MeasurementType.CINTURA, Uri.parse("file:///nao/existe.jpg")))
    }
}
