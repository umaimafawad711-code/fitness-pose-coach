package com.umaimafawad711.fitnessposecoach.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachScriptTest {

    @Test
    fun everyExercise_hasBriefStartInstruction() {
        ExerciseType.entries.forEach {
            val line = CoachScript.line(it, CoachCue.START)
            assertNotNull("${it.name} has no START line", line)
            assertTrue("${it.name} START line is too long", line!!.length <= 50)
        }
    }

    @Test
    fun phaseCues_areSingleWords() {
        ExerciseType.entries.forEach { type ->
            listOf(CoachCue.GOING_DOWN, CoachCue.BOTTOM, CoachCue.GOING_UP).forEach { cue ->
                val line = CoachScript.line(type, cue)
                if (line != null) assertTrue("$type $cue: '$line'", !line.contains(" "))
            }
        }
    }

    @Test
    fun squatCues_areDownHoldUp() {
        assertEquals("Down", CoachScript.line(ExerciseType.SQUAT, CoachCue.GOING_DOWN))
        assertEquals("Hold", CoachScript.line(ExerciseType.SQUAT, CoachCue.BOTTOM))
        assertEquals("Up", CoachScript.line(ExerciseType.SQUAT, CoachCue.GOING_UP))
    }

    @Test
    fun rhythmicExercisesAndPlank_haveNoPhaseCues() {
        assertNull(CoachScript.line(ExerciseType.HIGH_KNEES, CoachCue.GOING_DOWN))
        assertNull(CoachScript.line(ExerciseType.JUMPING_JACK, CoachCue.BOTTOM))
        assertNull(CoachScript.line(ExerciseType.PLANK, CoachCue.GOING_UP))
    }

    @Test
    fun holdLine_onlyEveryTenSeconds() {
        assertNull(CoachScript.holdLine(0))
        assertNull(CoachScript.holdLine(7))
        assertEquals("10 seconds", CoachScript.holdLine(10))
    }

    @Test
    fun corrections_areShortPhrases() {
        assertEquals("Knees out", CoachScript.correction(Feedback(FormValidator.MSG_KNEES_OUT, Severity.WARNING)))
        assertEquals("Chest up", CoachScript.correction(Feedback(FormValidator.MSG_CHEST_UP, Severity.ERROR)))
        assertEquals("Something new", CoachScript.correction(Feedback("Something new", Severity.WARNING)))
    }
}