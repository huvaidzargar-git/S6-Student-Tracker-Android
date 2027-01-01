package com.huvaid.s6tracker

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class Subject(
    val code: String,
    val name: String,
    val kind: String,
    val internalOnly: Boolean = false,
    val courseCode: String? = code,
    val archived: Boolean = false
)

data class AttendanceRecord(
    val id: Long,
    val subject: String,
    val date: String,
    val status: String,
    val note: String,
    val occurrenceKey: String? = null
)

data class SubjectMarks(val minor: Double?, val major: Double?)

data class TimetableEntry(
    val id: Long,
    val subject: String,
    val day: String,
    val start: String,
    val end: String,
    val note: String,
    val room: String = ""
)

data class Assessment(
    val id: Long,
    val subject: String,
    val type: String,
    val title: String,
    val obtained: Double,
    val maximum: Double,
    val date: String
)

data class TrackerData(
    val subjects: MutableList<Subject> = mutableListOf(),
    val attendance: MutableList<AttendanceRecord> = mutableListOf(),
    val marks: MutableMap<String, SubjectMarks> = mutableMapOf(),
    val timetable: MutableList<TimetableEntry> = mutableListOf(),
    val assessments: MutableList<Assessment> = mutableListOf()
)

object SemesterSubjects {
    val legacy = listOf(
        Subject("CSE60120", "Theory of Computation", "Theory"),
        Subject("CSE60220", "Artificial Intelligence", "Theory"),
        Subject("CSE60320", "Computer Networks", "Theory"),
        Subject("CSE60420", "Computer Graphics", "Theory"),
        Subject("PEC61220", "Software Testing", "Elective-I"),
        Subject("CSE60220L", "Artificial Intelligence Lab", "Lab"),
        Subject("CSE60320L", "Computer Networks Lab", "Lab"),
        Subject("CSE60420L", "Computer Graphics Lab", "Lab"),
        Subject("CSE60620", "Seminar", "Seminar", internalOnly = true)
    )
    val all: List<Subject> get() = legacy
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val statuses = listOf("Attended", "Leave", "Missed", "Bunked")
}

fun List<Subject>.activeSubjects(): List<Subject> = filterNot { it.archived }

fun normalizeSubjectName(name: String): String =
    name.lowercase().replace(Regex("[^a-z0-9]"), "")

fun upsertDynamicSubject(
    subjects: List<Subject>,
    name: String,
    courseCode: String?
): Pair<List<Subject>, String> {
    val cleanName = name.trim()
    val cleanCode = courseCode?.trim()?.takeIf { it.isNotEmpty() }
    val existing = subjects.firstOrNull { subject ->
        normalizeSubjectName(subject.name) == normalizeSubjectName(cleanName) ||
            (cleanCode != null &&
                (subject.courseCode.equals(cleanCode, ignoreCase = true) ||
                    subject.code.equals(cleanCode, ignoreCase = true)))
    }
    if (existing != null) {
        val updated = subjects.map {
            if (it.code == existing.code) it.copy(
                name = cleanName,
                courseCode = cleanCode ?: it.courseCode,
                archived = false
            ) else it
        }
        return updated to existing.code
    }

    val code = cleanCode
        ?.takeIf { candidate -> subjects.none { it.code.equals(candidate, ignoreCase = true) } }
        ?: "subject-${java.util.UUID.randomUUID()}"
    return subjects + Subject(code, cleanName, "Subject", courseCode = cleanCode) to code
}

class TrackerStore(context: Context) {
    private val preferences = context.getSharedPreferences("student-tracker", Context.MODE_PRIVATE)

    fun load(): TrackerData {
        val saved = preferences.getString(DATA_KEY, null)
            ?: return TrackerData(subjects = SemesterSubjects.legacy.toMutableList())
        return try {
            val json = JSONObject(saved)
            val data = decode(json, requireCoreFields = false)
            if (!json.has("subjects")) save(data)
            data
        } catch (error: JSONException) {
            throw IllegalStateException("Saved tracker data is damaged. Exported backups may still be restored.", error)
        }
    }

    fun save(data: TrackerData) {
        check(preferences.edit().putString(DATA_KEY, encode(data).toString()).commit()) {
            "Could not save tracker data on this device."
        }
    }

    fun export(data: TrackerData): String = encode(data).toString(2)

    @Throws(JSONException::class, IllegalArgumentException::class)
    fun import(json: String): TrackerData {
        val parsed = JSONObject(json)
        require(parsed.has("attendance") && parsed.has("marks")) {
            "This file is not a student tracker backup."
        }
        return decode(parsed, requireCoreFields = true)
    }

    private fun encode(data: TrackerData): JSONObject = JSONObject().apply {
        put("version", 2)
        put("subjects", JSONArray().apply {
            data.subjects.forEach { subject ->
                put(JSONObject().apply {
                    put("id", subject.code)
                    put("name", subject.name)
                    put("kind", subject.kind)
                    put("internalOnly", subject.internalOnly)
                    subject.courseCode?.let { put("courseCode", it) }
                    put("archived", subject.archived)
                })
            }
        })
        put("attendance", JSONArray().apply {
            data.attendance.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subject", item.subject)
                    put("date", item.date)
                    put("status", item.status.lowercase())
                    put("note", item.note)
                    item.occurrenceKey?.let { put("occurrenceKey", it) }
                })
            }
        })
        put("marks", JSONObject().apply {
            data.marks.forEach { (code, marks) ->
                put(code, JSONObject().apply {
                    put("minor", marks.minor ?: JSONObject.NULL)
                    put("major", marks.major ?: JSONObject.NULL)
                })
            }
        })
        put("timetable", JSONArray().apply {
            data.timetable.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subject", item.subject)
                    put("day", item.day)
                    put("start", item.start)
                    put("end", item.end)
                    put("note", item.note)
                    put("room", item.room)
                })
            }
        })
        put("assessments", JSONArray().apply {
            data.assessments.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("subject", item.subject)
                    put("type", item.type)
                    put("title", item.title)
                    put("obtained", item.obtained)
                    put("maximum", item.maximum)
                    put("date", item.date)
                })
            }
        })
    }

    private fun decode(json: JSONObject, requireCoreFields: Boolean): TrackerData {
        if (requireCoreFields) {
            require(json.opt("attendance") is JSONArray && json.opt("marks") is JSONObject) {
                "The backup is missing attendance or marks data."
            }
        }
        val data = TrackerData()
        val subjectRows = json.optJSONArray("subjects")
        if (subjectRows == null) {
            data.subjects += SemesterSubjects.legacy
        } else {
            for (index in 0 until subjectRows.length()) {
                val row = subjectRows.getJSONObject(index)
                val id = row.optString("id", row.optString("code")).trim()
                val name = row.optString("name", id).trim()
                require(id.isNotEmpty() && name.isNotEmpty()) {
                    "The backup contains a subject without an ID or name."
                }
                data.subjects += Subject(
                    code = id,
                    name = name,
                    kind = row.optString("kind", "Subject"),
                    internalOnly = row.optBoolean("internalOnly", false),
                    courseCode = row.optString("courseCode").takeIf { it.isNotBlank() }
                        ?: row.optString("code").takeIf { it.isNotBlank() }
                        ?: id,
                    archived = row.optBoolean("archived", false)
                )
            }
        }
        val attendance = json.optJSONArray("attendance") ?: JSONArray()
        for (index in 0 until attendance.length()) {
            val row = attendance.getJSONObject(index)
            val status = row.optString("status").lowercase()
            require(status in SemesterSubjects.statuses.map { it.lowercase() }) {
                "The backup contains an unsupported attendance status."
            }
            val subject = row.optString("subject")
            require(subject.isNotBlank()) { "The backup contains an attendance record without a subject." }
            ensureHistoricalSubject(data.subjects, subject)
            data.attendance += AttendanceRecord(
                id = row.optLong("id", System.nanoTime() + index),
                subject = subject,
                date = row.optString("date"),
                status = status,
                note = row.optString("note"),
                occurrenceKey = row.optString("occurrenceKey").takeIf { it.isNotBlank() }
            )
        }

        val marks = json.optJSONObject("marks") ?: JSONObject()
        val markKeys = marks.keys()
        while (markKeys.hasNext()) {
            val code = markKeys.next()
            val row = marks.optJSONObject(code) ?: continue
            ensureHistoricalSubject(data.subjects, code)
            data.marks[code] = SubjectMarks(
                minor = readScore(row.opt("minor")),
                major = readScore(row.opt("major"))
            )
        }

        val timetable = json.optJSONArray("timetable") ?: JSONArray()
        for (index in 0 until timetable.length()) {
            val row = timetable.getJSONObject(index)
            val subject = row.optString("subject")
            val day = row.optString("day")
            require(subject.isNotBlank() && day in SemesterSubjects.days) {
                "The backup contains an invalid timetable entry."
            }
            ensureHistoricalSubject(data.subjects, subject)
            data.timetable += TimetableEntry(
                id = row.optLong("id", System.nanoTime() + index),
                subject = subject,
                day = day,
                start = row.optString("start", row.optString("time")),
                end = row.optString("end"),
                note = row.optString("note"),
                room = row.optString("room", row.optString("note", ""))
            )
        }

        val assessments = json.optJSONArray("assessments") ?: JSONArray()
        for (index in 0 until assessments.length()) {
            val row = assessments.getJSONObject(index)
            val subject = row.optString("subject")
            val maximum = row.optDouble("maximum", Double.NaN)
            val obtained = row.optDouble("obtained", Double.NaN)
            require(
                subject.isNotBlank() &&
                    maximum > 0 && obtained >= 0 && obtained <= maximum
            ) {
                "The backup contains an invalid assignment or practical score."
            }
            ensureHistoricalSubject(data.subjects, subject)
            data.assessments += Assessment(
                id = row.optLong("id", System.nanoTime() + index),
                subject = subject,
                type = row.optString("type", "assignment"),
                title = row.optString("title"),
                obtained = obtained,
                maximum = maximum,
                date = row.optString("date")
            )
        }
        return data
    }

    private fun ensureHistoricalSubject(subjects: MutableList<Subject>, id: String) {
        if (subjects.none { it.code == id }) {
            val legacy = SemesterSubjects.legacy.firstOrNull { it.code == id }
            subjects += legacy ?: Subject(
                code = id,
                name = id,
                kind = "Archived",
                courseCode = id,
                archived = true
            )
        }
    }

    private fun readScore(value: Any?): Double? {
        if (value == null || value == JSONObject.NULL || value.toString().isBlank()) return null
        val number = value.toString().toDoubleOrNull()
            ?: throw IllegalArgumentException("The backup contains a non-numeric mark.")
        require(number in 0.0..50.0) { "Marks in the backup must be between 0 and 50." }
        return number
    }

    companion object {
        private const val DATA_KEY = "tracker-data-v1"
    }
}
