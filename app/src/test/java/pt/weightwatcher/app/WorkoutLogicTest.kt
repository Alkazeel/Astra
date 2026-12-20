package pt.weightwatcher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.weightwatcher.app.data.WorkoutSession
import pt.weightwatcher.app.data.WorkoutSet
import pt.weightwatcher.app.workout.ExerciseLibrary
import pt.weightwatcher.app.workout.PlanItem
import pt.weightwatcher.app.workout.Programs
import pt.weightwatcher.app.workout.Progress
import pt.weightwatcher.app.workout.e1rm

class WorkoutLogicTest {
    private fun set(session: Long, w: Double, r: Int, t: Long, ex: String = "Supino plano com barra") = WorkoutSet(0, session, ex, w, r, t)

    @Test fun allProgramExercisesAreInLibrary() {
        Programs.all.flatMap { it.days }.flatMap { it.items }.forEach { assertNotNull(it.exercise, ExerciseLibrary.find(it.exercise)) }
    }

    @Test fun planRoundTrip() {
        val items = Programs.all.first().days.first().items
        assertEquals(items, PlanItem.decode(PlanItem.encode(items)))
    }

    @Test fun recordIdsMatchesIsRecord() {
        val sets = listOf(
            WorkoutSet(1, 1, "Supino plano com barra", 60.0, 8, 1), WorkoutSet(2, 1, "Supino plano com barra", 60.0, 8, 2),
            WorkoutSet(3, 2, "supino plano com barra", 62.5, 6, 10), WorkoutSet(4, 2, "Supino plano com barra", 60.0, 10, 11),
            WorkoutSet(5, 2, "Flexões", 0.0, 12, 12), WorkoutSet(6, 3, "Flexões", 0.0, 15, 20), WorkoutSet(7, 3, "Flexões", 0.0, 10, 21),
        )
        assertEquals(sets.filter { Progress.isRecord(it, sets) }.map { it.id }.toSet(), Progress.recordIds(sets))
    }

    @Test fun movingAverageWindow() {
        val d = 86_400_000L
        val pts = listOf(pt.weightwatcher.app.ui.components.ChartPoint(0, 10.0), pt.weightwatcher.app.ui.components.ChartPoint(3 * d, 20.0),
            pt.weightwatcher.app.ui.components.ChartPoint(9 * d, 30.0))
        val avg = pt.weightwatcher.app.ui.components.movingAverage(pts).map { it.y }
        assertEquals(listOf(10.0, 15.0, 25.0), avg)
    }

    @Test fun epley() { assertEquals(100.0 * (1 + 10 / 30.0), e1rm(100.0, 10), 0.001) }

    @Test fun doubleProgression() {
        val plan = PlanItem("Supino plano com barra", 3, 6, 10)
        val hitTop = listOf(set(1, 60.0, 10, 1), set(1, 60.0, 10, 2), set(1, 60.0, 10, 3))
        assertEquals(62.5, Progress.suggest(plan.exercise, plan, hitTop).weightKg!!, 0.001)
        val mid = listOf(set(1, 60.0, 8, 1), set(1, 60.0, 7, 2), set(1, 60.0, 7, 3))
        assertEquals(60.0, Progress.suggest(plan.exercise, plan, mid).weightKg!!, 0.001)
        assertEquals(8, Progress.suggest(plan.exercise, plan, mid).reps)
    }

    @Test fun records() {
        val all = listOf(set(1, 60.0, 8, 1), set(2, 62.5, 6, 2), set(3, 60.0, 5, 3))
        val st = Progress.statsFor("supino plano com barra", all)
        assertEquals(62.5, st.heaviest!!.weightKg, 0.0)
        assertTrue(Progress.isRecord(all[1], all))
        assertFalse(Progress.isRecord(all[2], all))
        assertFalse(Progress.isRecord(all[0], all))
        assertEquals(listOf(all[2]), st.lastSets)
    }

    @Test fun nextDayRotates() {
        val p = Programs.byId("fullbody")
        assertEquals(p.days[0].name, Progress.nextDay(p, emptyList()).name)
        val s = listOf(WorkoutSession(1, 1, 2, "fullbody", p.days[0].name))
        assertEquals(p.days[1].name, Progress.nextDay(p, s).name)
        val s2 = s + WorkoutSession(2, 3, 4, "fullbody", p.days[1].name)
        assertEquals(p.days[0].name, Progress.nextDay(p, s2).name)
    }
}
