package com.huvaid.s6tracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrackerBackupCompatibilityTest {
    @Test
    fun importsV20BackupAndMigratesNineLegacySubjects() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = TrackerStore(context)
        val legacyBackup = """
            {
              "version": 1,
              "attendance": [
                {"id": 41, "subject": "CSE60320", "date": "2025-12-01", "status": "attended", "note": "old record"}
              ],
              "marks": {"CSE60320": {"minor": 24, "major": 42}},
              "timetable": [
                {"id": 51, "subject": "CSE60320", "day": "Monday", "start": "09:00", "end": "10:00", "note": "Room 1"}
              ],
              "assessments": []
            }
        """.trimIndent()

        val imported = store.import(legacyBackup)

        assertEquals(9, imported.subjects.size)
        assertEquals("old record", imported.attendance.single().note)
        assertEquals(24.0, imported.marks["CSE60320"]?.minor ?: Double.NaN, 0.0)
        assertEquals("Room 1", imported.timetable.single().note)
    }

    @Test
    fun roundTripDynamicSubjectsAndArchivedHistory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = TrackerStore(context)
        val original = TrackerData(
            subjects = mutableListOf(
                Subject("CS101", "Computer Science", "Theory"),
                Subject("OLD101", "Old subject", "Theory", archived = true)
            ),
            attendance = mutableListOf(
                AttendanceRecord(1, "OLD101", "2027-01-01", "attended", "history", "1:2027-01-01")
            ),
            marks = mutableMapOf("OLD101" to SubjectMarks(20.0, 30.0))
        )

        val restored = store.import(store.export(original))

        assertTrue(restored.subjects.any { it.code == "CS101" })
        assertTrue(restored.subjects.any { it.code == "OLD101" && it.archived })
        assertFalse(restored.attendance.single().occurrenceKey.isNullOrBlank())
        assertEquals(30.0, restored.marks["OLD101"]?.major ?: Double.NaN, 0.0)
    }
}
