package id.eelmoo.app.ui.schedule

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleValidationTest {
    @Test
    fun weekendIsNotASelectableScheduleDay() {
        assertFalse(validSchedule(6, 480, 600))
        assertFalse(validSchedule(7, 480, 600))
        assertTrue(validSchedule(5, 480, 600))
    }

    @Test
    fun touchingEndpointsConflictInclusively() {
        assertTrue(scheduleOverlaps(780, 900, 900, 1020))
        assertTrue(scheduleOverlaps(900, 1020, 780, 900))
        assertFalse(scheduleOverlaps(780, 899, 900, 1020))
    }
}
