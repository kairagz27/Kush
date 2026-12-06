package kz.kush

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutGoalFlowTest {
    @Test fun strengthGoalUsesLoggedWorkingSetsAtTheRequestedRepCount() {
        val goal = LiftGoal("bench", SetTarget(110.0, 5))
        val previous = Workout(1, 10, listOf(LiftSet("bench", 102.5, 5)))
        val last = Workout(2, 20, listOf(LiftSet("bench", 120.0, 4),
            LiftSet("bench", 125.0, 6, SetType.WARMUP), LiftSet("bench", 122.5, 8, SetType.DROP)))
        val progress = goal.progress(listOf(last, previous))
        assertEquals(LiftSet("bench", 120.0, 4), progress.last)
        assertEquals(previous.sets.single(), progress.bestAtTargetReps)
        assertFalse(progress.reached(goal))
        assertTrue(goal.progress(listOf(last, previous.copy(sets = listOf(LiftSet("bench", 110.0, 5))))).reached(goal))
        assertEquals(goal, readLiftGoal(serializeLiftGoal(goal)))
        assertNull(readLiftGoal("bench|nan|5"))
    }

    @Test fun aGoalPointsToItsOwnNextPlannedWorkout() {
        val monday = 4L
        val plan = WeeklyPlan(mapOf(
            PlanWeekday.MON to PlanRoutineRef.Preset(PresetTitleRef("full-body", "a")),
            PlanWeekday.WED to PlanRoutineRef.Preset(PresetTitleRef("upper-lower", "upper-a")),
        ))
        val mondayWorkout = assertNotNull(nextPlannedWorkout(monday, plan, TrainingPrograms(), emptyList(),
            Language.EN, emptySet()))
        assertEquals(monday, mondayWorkout.date)
        val withBench = assertNotNull(nextPlannedWorkout(monday, plan, TrainingPrograms(), emptyList(),
            Language.EN, emptySet(), exerciseId = "bench"))
        assertEquals(monday + 2, withBench.date)
        val followingBench = nextPlannedWorkout(monday, plan, TrainingPrograms(), emptyList(), Language.EN,
            setOf(withBench.occurrenceKey), exerciseId = "bench")
        assertEquals(monday + 9, followingBench?.date)
        assertNull(nextPlannedWorkout(monday, plan, TrainingPrograms(), emptyList(), Language.EN,
            emptySet(), exerciseId = "not-scheduled"))
    }

    @Test fun acceptedShazmTargetAndActualCanDifferAndSurviveRestartAndEdit() {
        val exercise = exercises.first { it.id == "bench" }
        val base = WorkoutDraft(exercises = listOf(DraftExercise(exercise, rows = listOf(
            DraftSet(1, "24", "10"), DraftSet(2, "24", "8"),
        ))))
        val applied = applyShazmChanges(base, listOf(ShazmChange(exercise, mapOf(
            1 to SetTarget(24.0, 11), 2 to SetTarget(24.0, 9),
        ))))
        val movement = applied.exercises.single()
        assertNull(movement.add(afterKey = 1).rows[1].shazmTarget)
        val edited = applied.update(movement.update(movement.rows.first().copy(reps = "10", checked = true)))
        var disk: String? = null
        var failWrite = false
        fun storage() = TrainingDataStorage({ disk }, { check(!failWrite); disk = it }, { TrainingData() })
        WorkoutLog(storage()).saveDraft(edited)
        val restarted = WorkoutLog(storage())
        assertEquals(edited, restarted.activeDraft)
        val workout = assertNotNull(restarted.finishDraft(1000))
        assertEquals(SetTarget(24.0, 11), workout.sets.single().shazmTarget)
        assertEquals(10, workout.sets.single().reps)
        assertEquals(1, workout.skippedShazmSets)
        assertNull(restarted.finishDraft(1001))
        failWrite = true
        assertFailsWith<IllegalStateException> { restarted.rateShazm(workout.id, ShazmEffort.RIGHT) }
        assertNull(restarted.history.single().shazmEffort)
        failWrite = false
        assertTrue(restarted.rateShazm(workout.id, ShazmEffort.RIGHT))
        val loaded = WorkoutLog(storage())
        val saved = loaded.history.single()
        assertEquals(ShazmEffort.RIGHT, saved.shazmEffort)
        assertEquals(workout.sets, saved.sets)
        assertNull(loaded.lastSets(exercise.id).single().shazmTarget)
        loaded.updateWorkout(saved.id, "Bench", 1000, listOf(saved.sets.single().copy(reps = 9)))
        val corrected = WorkoutLog(storage()).history.single()
        assertEquals(9, corrected.sets.single().reps)
        assertEquals(SetTarget(24.0, 11), corrected.sets.single().shazmTarget)
        assertEquals(ShazmEffort.RIGHT, corrected.shazmEffort)
    }

    @Test fun goalsAndShazmReviewsRoundTripAndOldBackupsStillOpen() {
        val goal = LiftGoal("bench", SetTarget(140.0, 1))
        var disk: String? = null
        fun storage() = TrainingDataStorage({ disk }, { disk = it }, { TrainingData() })
        val source = storage()
        source.saveLiftGoal(serializeLiftGoal(goal))
        val log = WorkoutLog(source)
        val saved = log.finish(listOf(LiftSet("bench", 105.0, 5, shazmTarget = SetTarget(105.0, 6))), 1200)
        assertTrue(log.rateShazm(saved.id, ShazmEffort.HARD))
        val encoded = makeTrainingBackup(1300, source.current)
        val backup = readTrainingBackup(encoded)
        val target = TrainingDataStorage({ null }, {}, { TrainingData() })
        target.restore(backup)
        assertTrue(backup.counts.hasLiftGoal)
        assertEquals(goal, readLiftGoal(target.current.liftGoal))
        assertEquals(log.history, WorkoutLog(target).history)

        val legacy = "KUSH-BACKUP|1|20|-1|-1|0|0|0|0\n"
        val oldBackup = readTrainingBackup(legacy)
        assertFalse(oldBackup.counts.hasLiftGoal)
        val old = TrainingDataStorage({ "KUSH-DATA1|-1|-1|0|0|0|0\n" }, {}, { error("Legacy store must be read") })
        assertEquals(TrainingData(), old.current)
    }
}
