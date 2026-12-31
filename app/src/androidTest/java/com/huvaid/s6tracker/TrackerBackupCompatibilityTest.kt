package com.huvaid.s6tracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrackerBackupCompatibilityTest {
    @Test
    fun importsAndReexportsV20BackupWithoutOccurrenceKeys() {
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
        val roundTripped = store.import(store.export(imported))

        assertNull(roundTripped.attendance.single().occurrenceKey)
        assertEquals("old record", roundTripped.attendance.single().note)
        assertEquals(24.0, roundTripped.marks["CSE60320"]?.minor ?: Double.NaN, 0.0)
        assertEquals("Room 1", roundTripped.timetable.single().note)
    }
}
