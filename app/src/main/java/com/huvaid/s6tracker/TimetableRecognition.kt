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
    val sourceText: String
)

object TimetableOcrParser {
    private data class DayHeader(val day: String, val x: Int)
    private data class TimeMark(val minuteOfDay: Int, val y: Int)
    private data class SubjectMatch(val code: String, val exact: Boolean)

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

    fun parse(lines: List<OcrTextLine>): List<TimetableDraft> {
        val dayHeaders = lines.flatMap { line ->
            val matches = dayPattern.findAll(line.text).toList()
            matches.mapIndexedNotNull { index, match ->
                val day = dayFrom(match.value) ?: return@mapIndexedNotNull null
                val x = if (matches.size == 1) {
                    line.centerX
                } else {
                    line.left + (line.right - line.left) * (index * 2 + 1) / (matches.size * 2)
                }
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
            val subjectMatch = matchSubject(line.text)
            if (subjectMatch == null && (explicitDay == null || explicitTimes == null)) {
                return@mapNotNull null
            }

            val inferredDay = explicitDay ?: dayHeaders
                .filter { it.day in SemesterSubjects.days }
                .minByOrNull { kotlin.math.abs(it.x - line.centerX) }
                ?.day
            val earlierTime = timeMarks.lastOrNull { it.y <= line.centerY }
            val followingTime = timeMarks.firstOrNull { it.y > (earlierTime?.y ?: line.centerY) }
            val startMinutes = explicitTimes?.first ?: earlierTime?.minuteOfDay
            val endMinutes = explicitTimes?.second ?: followingTime?.minuteOfDay
                ?: startMinutes?.plus(60)
            val uncertain = buildSet {
                if (subjectMatch == null || !subjectMatch.exact) add("subject")
                if (inferredDay == null || explicitDay == null) add("day")
                if (startMinutes == null || explicitTimes == null) add("start")
                if (endMinutes == null || (explicitTimes == null && followingTime == null)) add("end")
            }

            TimetableDraft(
                subject = subjectMatch?.code ?: SemesterSubjects.all.first().code,
                day = inferredDay ?: SemesterSubjects.days.first(),
                start = startMinutes?.toClock() ?: "09:00",
                end = endMinutes?.toClock() ?: "10:00",
                uncertainFields = uncertain,
                sourceText = line.text.trim()
            )
        }.distinctBy { listOf(it.subject, it.day, it.start, it.end) }
    }

    private fun dayFrom(text: String): String? = dayPattern.find(text)?.value?.lowercase()?.let {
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

    private fun matchSubject(text: String): SubjectMatch? {
        val normalized = normalize(text)
        val exact = SemesterSubjects.all.sortedByDescending {
            maxOf(normalize(it.code).length, normalize(it.name).length)
        }.firstOrNull { subject ->
            normalized.contains(normalize(subject.code)) ||
                normalized.contains(normalize(subject.name))
        }?.code
        if (exact != null) return SubjectMatch(exact, exact = true)
        return SemesterSubjects.all.firstNotNullOfOrNull { subject ->
            val tokens = normalize(subject.name).split(' ').filter { it.length >= 4 }.toSet()
            val found = normalize(text).split(' ').toSet().intersect(tokens)
            SubjectMatch(subject.code, exact = false)
                .takeIf { tokens.isNotEmpty() && found.size.toDouble() / tokens.size >= 0.6 }
        }
    }

    private fun normalize(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim().replace(Regex("\\s+"), " ")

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
        val daysSinceMonday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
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
                val uniqueId = uniqueId(result.map { it.id }, entry.id)
                result += if (uniqueId == entry.id) entry else entry.copy(id = uniqueId)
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
        val normalizedStatus = status.lowercase()
        require(normalizedStatus in listOf("attended", "missed", "leave")) {
            "Scheduled class status must be attended, missed, or leave."
        }
        val key = occurrenceKey(entry, date)
        val matching = existing.filter { it.occurrenceKey == key }
        val id = matching.firstOrNull()?.id ?: uniqueId(existing.map { it.id }, System.currentTimeMillis())
        val updated = AttendanceRecord(
            id = id,
            subject = entry.subject,
            date = date,
            status = normalizedStatus,
            note = matching.firstOrNull()?.note.orEmpty(),
            occurrenceKey = key
        )
        return (existing.filterNot { it.occurrenceKey == key } + updated).toMutableList()
    }

    private fun entryKey(entry: TimetableEntry): String =
        listOf(entry.subject, entry.day.lowercase(), entry.start, entry.end)
            .joinToString("|") { it.trim().lowercase() }

    private fun calendarFor(value: String): Calendar {
        require(Regex("""\d{4}-\d{2}-\d{2}""").matches(value)) { "Date must use YYYY-MM-DD format." }
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = format.parse(value)
        require(parsed != null && format.format(parsed) == value) { "Date is not valid." }
        return Calendar.getInstance().apply { time = parsed }
    }

    private fun formatDate(calendar: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)

    private fun uniqueId(existing: List<Long>, preferred: Long): Long {
        var candidate = preferred.coerceAtLeast(1L)
        while (candidate in existing) candidate++
        return candidate
    }
}
