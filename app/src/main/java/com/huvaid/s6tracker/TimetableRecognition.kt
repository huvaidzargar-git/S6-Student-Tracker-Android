package com.huvaid.s6tracker

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class OcrTextLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

data class TimetableDraft(
    val subject: String,
    val day: String,
    val start: String,
    val end: String,
    val uncertainFields: Set<String>,
    val sourceText: String,
    val subjectCode: String? = null,
    val room: String = ""
)

object TimetableOcrParser {
    private data class DayHeader(val day: String, val x: Int)
    private data class TimeMark(val minuteOfDay: Int, val y: Int)

    private val dayPattern = Regex(
        """\b(monday|mon|tuesday|tue|tues|wednesday|wed|thursday|thu|thur|thurs|friday|fri|saturday|sat)\b""",
        RegexOption.IGNORE_CASE
    )
    private val timePattern = Regex(
        """\b(\d{1,2})[:.](\d{2})\s*(am|pm)?\b""",
        RegexOption.IGNORE_CASE
    )
    private val rangePattern = Regex(
        """(\d{1,2}[:.]\d{2}\s*(?:am|pm)?)\s*(?:-|–|to)\s*(\d{1,2}[:.]\d{2}\s*(?:am|pm)?)""",
        RegexOption.IGNORE_CASE
    )
    private val courseCodePattern =
        Regex("""\b[A-Z]{2,}\s*-?\s*\d{2,}[A-Z0-9]*\b""", RegexOption.IGNORE_CASE)
    private val roomPattern =
        Regex("""\b(?:room|rm)\s*[:#.-]?\s*([A-Z0-9-]+)\b""", RegexOption.IGNORE_CASE)

    fun parse(lines: List<OcrTextLine>): List<TimetableDraft> {
        val dayHeaders = lines.flatMap { line ->
            dayPattern.findAll(line.text).mapIndexedNotNull { index, match ->
                val day = dayFrom(match.value) ?: return@mapIndexedNotNull null
                val x = if (dayPattern.findAll(line.text).count() == 1) line.centerX else
                    line.left + (line.right - line.left) * (index * 2 + 1) /
                        (dayPattern.findAll(line.text).count() * 2)
                DayHeader(day, x)
            }
        }

        val timeMarks = lines.flatMap { line ->
            timePattern.findAll(line.text).mapNotNull { match ->
                parseTime(match.value)?.let { TimeMark(it, line.centerY) }
            }
        }.distinctBy { it.minuteOfDay to it.y }.sortedBy { it.y }

        return lines.mapNotNull { line ->
            val explicitDay = dayFrom(line.text)
            val range = rangePattern.find(line.text)
            val explicitTimes = range?.let {
                parseTime(it.groupValues[1]) to parseTime(it.groupValues[2])
            }?.takeIf { it.first != null && it.second != null }
            val subject = extractSubject(line.text) ?: return@mapNotNull null
            val inferredDay = explicitDay ?: dayHeaders
                .minByOrNull { kotlin.math.abs(it.x - line.centerX) }
                ?.day
            val earlierTime = timeMarks.lastOrNull { it.y <= line.centerY }
            val followingTime = timeMarks.firstOrNull { it.y > (earlierTime?.y ?: line.centerY) }
            val start = explicitTimes?.first ?: earlierTime?.minuteOfDay
            val end = explicitTimes?.second ?: followingTime?.minuteOfDay

            val uncertain = buildSet {
                if (subject.name.length < 3) add("subject")
                if (inferredDay == null) add("day")
                if (start == null) add("start")
                if (end == null) add("end")
            }

            TimetableDraft(
                subject = subject.name,
                day = inferredDay.orEmpty(),
                start = start?.toClock().orEmpty(),
                end = end?.toClock().orEmpty(),
                uncertainFields = uncertain,
                sourceText = line.text.trim(),
                subjectCode = subject.code,
                room = subject.room
            )
        }.distinctBy {
            listOf(normalizeSubjectName(it.subject), it.subjectCode.orEmpty().lowercase(), it.day, it.start, it.end)
        }
    }

    private data class SubjectText(val name: String, val code: String?, val room: String)

    private fun extractSubject(text: String): SubjectText? {
        val code = courseCodePattern.find(text)?.value
            ?.replace(Regex("\\s+"), "")?.uppercase()
        val room = roomPattern.find(text)?.groupValues?.get(1).orEmpty()
        val name = text
            .replace(dayPattern, " ")
            .replace(rangePattern, " ")
            .replace(timePattern, " ")
            .replace(roomPattern, " ")
            .replace(courseCodePattern, " ")
            .replace(Regex("""[|,;:_]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', '–', '.', ':')
        if (name.isBlank()) return null
        return SubjectText(name, code, room)
    }

    private fun dayFrom(text: String): String? =
        dayPattern.find(text)?.value?.lowercase()?.let {
            when (it) {
                "monday", "mon" -> "Monday"
                "tuesday", "tue", "tues" -> "Tuesday"
                "wednesday", "wed" -> "Wednesday"
                "thursday", "thu", "thur", "thurs" -> "Thursday"
                "friday", "fri" -> "Friday"
                "saturday", "sat" -> "Saturday"
                else -> null
            }
        }

    private fun parseTime(value: String): Int? {
        val match = timePattern.find(value) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val meridiem = match.groupValues[3].lowercase()
        if (minute !in 0..59) return null
        if (meridiem.isNotEmpty()) {
            if (hour !in 1..12) return null
            if (hour == 12) hour = 0
            if (meridiem == "pm") hour += 12
        } else if (hour !in 0..23) {
            return null
        }
        return hour * 60 + minute
    }

    private fun Int.toClock(): String = "%02d:%02d".format(this / 60, this % 60)
}

object TimetableOperations {
    fun mondayOfWeek(date: String): String {
        val calendar = calendarFor(date)
        val offset = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_MONTH, -offset)
        return formatDate(calendar)
    }

    fun datesForWeek(monday: String): Map<String, String> {
        val calendar = calendarFor(monday)
        return SemesterSubjects.days.associateWith { day ->
            formatDate(calendar).also { calendar.add(Calendar.DAY_OF_MONTH, 1) }
        }
    }

    fun shiftDate(date: String, days: Int): String {
        val calendar = calendarFor(date)
        calendar.add(Calendar.DAY_OF_MONTH, days)
        return formatDate(calendar)
    }

    fun merge(existing: List<TimetableEntry>, imported: List<TimetableEntry>): MutableList<TimetableEntry> {
        val result = existing.toMutableList()
        val known = existing.mapTo(mutableSetOf(), ::entryKey)
        imported.forEach { entry ->
            if (known.add(entryKey(entry))) {
                var id = entry.id
                while (result.any { it.id == id }) id++
                result += entry.copy(id = id)
            }
        }
        return result
    }

    fun occurrenceKey(entry: TimetableEntry, date: String): String = "${entry.id}:$date"

    fun recordOccurrence(
        existing: List<AttendanceRecord>,
        entry: TimetableEntry,
        date: String,
        status: String
    ): MutableList<AttendanceRecord> {
        val normalized = status.lowercase()
        require(normalized in listOf("attended", "leave", "missed", "bunked"))
        val key = occurrenceKey(entry, date)
        val matching = existing.firstOrNull { it.occurrenceKey == key }
        var id = matching?.id ?: System.currentTimeMillis()
        while (existing.any { it.id == id && it.occurrenceKey != key }) id++
        val updated = AttendanceRecord(
            id = id,
            subject = entry.subject,
            date = date,
            status = normalized,
            note = matching?.note.orEmpty(),
            occurrenceKey = key
        )
        return (existing.filterNot { it.occurrenceKey == key } + updated).toMutableList()
    }

    private fun entryKey(entry: TimetableEntry): String =
        listOf(entry.subject, entry.day.lowercase(), entry.start, entry.end)
            .joinToString("|") { it.trim().lowercase() }

    private fun calendarFor(value: String): Calendar {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = format.parse(value)
            ?: throw IllegalArgumentException("Date must use YYYY-MM-DD.")
        require(format.format(parsed) == value)
        return Calendar.getInstance().apply { time = parsed }
    }

    private fun formatDate(calendar: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
}
