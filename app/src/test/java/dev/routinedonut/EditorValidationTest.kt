package dev.routinedonut

import dev.routinedonut.presentation.editor.EditorField
import dev.routinedonut.presentation.editor.validateEditor
import org.junit.Assert.*
import org.junit.Test

class EditorValidationTest {
    @Test
    fun blankNameComesBeforeTimeAndRepeatErrors() {
        val errors = validateEditor("   ", null, null, true, emptySet())
        assertEquals(EditorField.Name, errors.first)
        assertTrue(errors.invalidStart && errors.invalidEnd && errors.missingDays)
        assertFalse(errors.equalTimes)
    }

    @Test
    fun correctedFieldsClearInOrder() {
        assertEquals(EditorField.Start, validateEditor("A", null, null, true, emptySet()).first)
        assertEquals(EditorField.End, validateEditor("A", 60, null, true, emptySet()).first)
        assertEquals(EditorField.Days, validateEditor("A", 60, 90, true, emptySet()).first)
        assertNull(validateEditor("A", 60, 90, true, setOf(1)).first)
    }

    @Test
    fun equalTimesTargetEndTime() {
        val errors = validateEditor("A", 0, 0, false, emptySet())
        assertTrue(errors.equalTimes)
        assertEquals(EditorField.End, errors.first)
    }

    @Test
    fun overnightPlanWithoutRepeatIsValid() {
        assertNull(validateEditor("A", 1380, 60, false, emptySet()).first)
    }
}
