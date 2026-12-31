package com.huvaid.s6tracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableRecognitionTest {
    @Test
    fun parsesInlineClassWithExplicitDayAndTime() {
        val result = TimetableOcrParser.parse(
            listOf(OcrTextLine("Monday 09:00-10:00 Computer Networks", 0, 0, 500, 40))
        )

        assertEquals(1, result.size)
        assertEquals("CSE60320", result.single().subject)
        assertEquals("Monday", result.single().day)
        assertEquals("09:00", result.single().start)
        assertEquals("10:00", result.single().end)
        assertTrue(result.single().uncertainFields.isEmpty())
    }

    @Test
    fun parsesAmPmAndSelectsTheMoreSpecificLabSubject() {
        val result = TimetableOcrParser.parse(
            listOf(OcrTextLine("Mon 9:00 AM - 10:30 AM Computer Networks Lab", 0, 0, 500, 40))
        )

        assertEquals(1, result.size)
        assertEquals("CSE60320L", result.single().subject)
        assertEquals("Monday", result.single().day)
        assertEquals("09:00", result.single().start)
        assertEquals("10:30", result.single().end)
        assertTrue(result.single().uncertainFields.isEmpty())
    }

    @Test
    fun assignsGridCellsToNearestDayAndTimeRow() {
        val result = TimetableOcrParser.parse(
            listOf(
                OcrTextLine("Monday", 50, 0, 150, 30),
                OcrTextLine("Tuesday", 250, 0, 350, 30),
                OcrTextLine("09:00", 0, 90, 50, 120),
                OcrTextLine("Computer Networks", 60, 110, 150, 140),
                OcrTextLine("Artificial Intelligence", 260, 110, 360, 140),
                OcrTextLine("10:00", 0, 190, 50, 220)
            )
        )

        assertEquals(
            setOf("CSE60320" to "Monday", "CSE60220" to "Tuesday"),
            result.map { it.subject to it.day }.toSet()
        )
        assertTrue(result.all { it.start == "09:00" && it.end == "10:00" })
    }

    @Test
    fun marksGuessedFieldsForConfirmation() {
        val result = TimetableOcrParser.parse(
            listOf(OcrTextLine("Seminar", 0, 0, 120, 30))
        )

        assertEquals(1, result.size)
        assertTrue(result.single().uncertainFields.containsAll(setOf("day", "start", "end")))
    }

    @Test
    fun mergeKeepsExistingEntriesAndSkipsImportedDuplicates() {
        val saved = timetableEntry(id = 1)
        val result = TimetableOperations.merge(
            listOf(saved),
            listOf(saved.copy(id = 2), timetableEntry(id = 3, day = "Tuesday"))
        )

        assertEquals(listOf(saved, timetableEntry(id = 3, day = "Tuesday")), result)
    }

    @Test
    fun occurrenceAttendanceCanBeCorrectedWithoutAddingDuplicates() {
        val entry = timetableEntry(id = 12)
        val first = TimetableOperations.recordOccurrence(emptyList(), entry, "2026-01-05", "attended")
        val corrected = TimetableOperations.recordOccurrence(first, entry, "2026-01-05", "leave")

        assertEquals(1, corrected.size)
        assertEquals("leave", corrected.single().status)
        assertEquals(first.single().id, corrected.single().id)
        assertEquals("12:2026-01-05", corrected.single().occurrenceKey)
    }

    @Test
    fun occurrenceUpdatesPreserveUnrelatedLegacyAttendance() {
        val oldRecord = AttendanceRecord(4, "CSE60120", "2025-12-01", "attended", "legacy")
        val result = TimetableOperations.recordOccurrence(
            listOf(oldRecord),
            timetableEntry(id = 12),
            "2026-01-05",
            "missed"
        )

        assertEquals(oldRecord, result.first())
        assertNull(result.first().occurrenceKey)
    }

    @Test
    fun generatesSixOccurrenceDatesForTheSelectedWeek() {
        val dates = TimetableOperations.datesForWeek("2026-01-05")

        assertEquals(
            listOf(
                "2026-01-05", "2026-01-06", "2026-01-07",
                "2026-01-08", "2026-01-09", "2026-01-10"
            ),
            dates.values.toList()
        )
        assertEquals("2026-01-05", TimetableOperations.mondayOfWeek("2026-01-11"))
        assertEquals("2026-01-12", TimetableOperations.shiftDate("2026-01-05", 7))
    }

    private fun timetableEntry(
        id: Long,
        day: String = "Monday"
    ) = TimetableEntry(id, "CSE60320", day, "09:00", "10:00", "")
}
