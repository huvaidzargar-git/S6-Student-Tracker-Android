package com.huvaid.s6tracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicSubjectTest {
    @Test
    fun upsertMatchesDuplicateSubjectNames() {
        val existing = listOf(Subject("CS101", "Computer Science", "Theory"))
        val (subjects, code) = upsertDynamicSubject(existing, "  computer science  ", "CS101")

        assertEquals(1, subjects.size)
        assertEquals("CS101", code)
        assertEquals("computer science", subjects.single().name.lowercase())
    }

    @Test
    fun archiveKeepsSubjectIdentityAvailableForHistory() {
        val subject = Subject("CS101", "Computer Science", "Theory", archived = true)
        assertTrue(subject.archived)
        assertEquals("CS101", subject.code)
    }

    @Test
    fun parserSupportsAmPmAndExtractsSubjectCodeAndRoom() {
        val drafts = TimetableOcrParser.parse(
            listOf(
                OcrTextLine(
                    "Monday 09:30 AM - 10:45 AM CS101 Computer Science Room A-12",
                    0, 0, 500, 40
                )
            )
        )

        assertEquals(1, drafts.size)
        val draft = drafts.single()
        assertEquals("Monday", draft.day)
        assertEquals("09:30", draft.start)
        assertEquals("10:45", draft.end)
        assertEquals("CS101", draft.subjectCode)
        assertEquals("A-12", draft.room)
        assertTrue(draft.uncertainFields.isEmpty())
    }

    @Test
    fun parserMarksMissingGridFieldsForConfirmation() {
        val drafts = TimetableOcrParser.parse(
            listOf(OcrTextLine("Data Structures", 0, 0, 200, 30))
        )

        assertEquals(1, drafts.size)
        assertTrue(drafts.single().uncertainFields.contains("day"))
        assertTrue(drafts.single().uncertainFields.contains("start"))
        assertTrue(drafts.single().uncertainFields.contains("end"))
    }

    @Test
    fun occurrenceAttendanceCanBeCorrectedOnce() {
        val entry = TimetableEntry(12, "CS101", "Monday", "09:00", "10:00", "")
        val first = TimetableOperations.recordOccurrence(emptyList(), entry, "2027-01-04", "attended")
        val corrected = TimetableOperations.recordOccurrence(first, entry, "2027-01-04", "bunked")

        assertEquals(1, corrected.size)
        assertEquals("bunked", corrected.single().status)
        assertFalse(corrected.single().occurrenceKey.isNullOrBlank())
    }

    @Test
    fun mergeDoesNotReplaceExistingEntries() {
        val existing = TimetableEntry(1, "CS101", "Monday", "09:00", "10:00", "")
        val merged = TimetableOperations.merge(
            listOf(existing),
            listOf(existing.copy(id = 2), TimetableEntry(3, "CS102", "Tuesday", "10:00", "11:00", ""))
        )

        assertEquals(2, merged.size)
        assertTrue(merged.contains(existing))
    }
}
