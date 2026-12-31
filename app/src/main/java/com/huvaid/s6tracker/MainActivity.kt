package com.huvaid.s6tracker

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import android.widget.HorizontalScrollView
import java.io.IOException
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var store: TrackerStore
    private lateinit var data: TrackerData
    private lateinit var pageBody: LinearLayout
    private var currentPage = "Overview"

    private val pageNames = listOf(
        "Overview", "Attendance", "Marks", "Subjects",
        "Timetable", "Reports", "Assignments", "Backup"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 24, 39)
        window.navigationBarColor = Color.rgb(16, 24, 39)
        store = TrackerStore(this)
        data = store.load()
        render()
    }

    private fun render() {
        val page = column().apply {
            setBackgroundColor(Color.rgb(11, 18, 32))
            setPadding(dp(18), dp(16), dp(18), dp(20))
        }
        page.addView(label("Semester 6", 13, MUTED))
        page.addView(label("Student Tracker", 27, WHITE, bold = true))
        page.addView(label("Your semester, in control.", 14, MUTED).apply {
            setPadding(0, dp(3), 0, dp(12))
        })

        val navScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = matchWrap()
        }
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        pageNames.forEach { name ->
            val button = Button(this).apply {
                text = name
                isAllCaps = false
                textSize = 13f
                setTextColor(if (currentPage == name) WHITE else MUTED)
                background = rounded(if (currentPage == name) ACCENT else PANEL, 18)
                setPadding(dp(12), 0, dp(12), 0)
                setOnClickListener {
                    currentPage = name
                    render()
                }

            }
            nav.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)
            ).apply { marginEnd = dp(7) })
        }
        navScroll.addView(nav)
        page.addView(navScroll)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply { topMargin = dp(14) }
        }
        pageBody = column()
        scroll.addView(pageBody)
        page.addView(scroll)
        setContentView(page)

        when (currentPage) {
            "Overview" -> showOverview()
            "Attendance" -> showAttendance()
            "Marks" -> showMarks()
            "Subjects" -> showSubjects()
            "Timetable" -> showTimetable()
            "Reports" -> showReports()
            "Assignments" -> showAssessments()
            "Backup" -> showBackup()
        }
    }

    private fun showOverview() {
        val total = data.attendance.size
        val present = data.attendance.count { it.status == "attended" }
        val percentage = percent(present, total)
        card {
            addView(label("Overall attendance", 14, MUTED))
            addView(label("$percentage%", 34, WHITE, bold = true))
            addView(progressLine(percentage))
            addView(label("$present attended · ${total - present} absences · $total classes", 13, MUTED))
        }
        pageBody.addView(row {
            addView(statCard("Bunked", data.attendance.count { it.status == "bunked" }.toString()), weighted())
            addView(statCard(
                "Marks entered",
                "${SemesterSubjects.all.count { data.marks[it.code]?.let { m -> m.minor != null || m.major != null } == true }}/${SemesterSubjects.all.size}"
            ), weighted().apply { marginStart = dp(10) })
        })
        card("Quick class entry") {
            addView(label("Record today's class in a tap.", 14, MUTED))
            addView(button("Add class", primary = true) { showAttendanceDialog() })
        }
        card("Subject attendance") {
            SemesterSubjects.all.forEach { subject ->
                val summary = summary(subject.code)
                subjectSummary(this, subject.name, "${summary.first}/${summary.second} attended", percent(summary.first, summary.second))
            }
        }
    }

    private fun showAttendance() {
        card("Attendance") {
            addView(label("Record attended, leave, missed or bunked classes. Leave and missed classes count as absences.", 14, MUTED))
            addView(button("Add attendance record", primary = true) { showAttendanceDialog() })
        }
        card("By subject") {
            SemesterSubjects.all.forEach { subject ->
                val rows = data.attendance.filter { it.subject == subject.code }
                val attended = rows.count { it.status == "attended" }
                subjectSummary(this, subject.name, "$attended/${rows.size} attended · ${rows.count { it.status == "bunked" }} bunked", percent(attended, rows.size))
            }
        }
        card("Class history") {
            val records = data.attendance.sortedWith(compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.id })
            if (records.isEmpty()) {
                addView(label("No classes recorded yet.", 14, MUTED))
            } else records.forEach { item ->
                val subjectName = subject(item.subject).name
                addView(row {
                    val details = column()
                    details.addView(label("$subjectName · ${item.date}", 14, WHITE, bold = true))
                    details.addView(label("${item.status.replaceFirstChar { it.uppercase() }}${if (item.note.isBlank()) "" else " · ${item.note}"}", 13, MUTED))
                    addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(button("Delete", primary = false) {
                        confirm("Delete this class record?") {
                            data.attendance.removeAll { it.id == item.id }
                            persist()
                        }
                    })
                })
                divider()
            }
        }
    }

    private fun showMarks() {
        card("Minor / internal marks") {
            addView(label("Enter marks out of 50. Non-seminar subjects also have major / external marks out of 50.", 14, MUTED))
            val inputs = mutableListOf<Triple<Subject, EditText, EditText?>>()
            SemesterSubjects.all.forEach { subject ->
                val saved = data.marks[subject.code]
                addView(label("${subject.name} · ${subject.code}", 14, WHITE, bold = true))
                val scoreRow = row()
                val minorInput = editField("Minor / 50", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply {
                    setText(saved?.minor?.displayScore().orEmpty())
                }
                scoreRow.addView(minorInput, weighted())
                val majorInput = if (subject.internalOnly) null else editField(
                    "Major / 50", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                ).apply { setText(saved?.major?.displayScore().orEmpty()) }
                if (majorInput != null) {
                    scoreRow.addView(majorInput, weighted().apply { marginStart = dp(8) })
                } else {
                    scoreRow.addView(label("Seminar has no major mark", 12, MUTED), weighted().apply {
                        marginStart = dp(8)
                        gravity = Gravity.CENTER_VERTICAL
                    })
                }
                addView(scoreRow)
                val total = (saved?.minor ?: 0.0) + (saved?.major ?: 0.0)
                addView(label(
                    if (saved == null || (saved.minor == null && saved.major == null)) "Total: —" else "Saved total: ${total.displayScore()}/${if (subject.internalOnly) 50 else 100}",
                    12, MUTED
                ))
                addView(space(8))
                inputs += Triple(subject, minorInput, majorInput)
            }
            addView(button("Save marks", primary = true) {
                val next = mutableMapOf<String, SubjectMarks>()
                for ((subject, minorInput, majorInput) in inputs) {
                    val minorResult = scoreFrom(minorInput, "Minor mark for ${subject.name}")
                    if (!minorResult.valid) return@button
                    val majorResult = majorInput?.let { scoreFrom(it, "Major mark for ${subject.name}") }
                    if (majorResult?.valid == false) return@button
                    val minor = minorResult.value
                    val major = majorResult?.value
                    if (minor != null || major != null) next[subject.code] = SubjectMarks(minor, major)
                }
                data.marks.clear()
                data.marks.putAll(next)
                persist("Marks saved on this device.")
            })
        }
        card("Marks prediction") {
            addView(label("Enter expected major marks to estimate a final score. This is only a planning estimate.", 14, MUTED))
            val estimates = mutableListOf<Pair<Subject, EditText>>()
            SemesterSubjects.all.filterNot { it.internalOnly }.forEach { subject ->
                val saved = data.marks[subject.code]
                addView(label(subject.name, 14, WHITE))
                val expected = editField("Expected major / 50", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
                expected.setText(saved?.major?.displayScore().orEmpty())
                addView(expected)
                estimates += subject to expected
            }
            val result = label("Enter expected marks and calculate.", 14, MUTED)
            addView(button("Calculate estimates") {
                val lines = estimates.map { (subject, input) ->
                    val score = scoreFrom(input, "Expected mark for ${subject.name}")
                    if (!score.valid) return@button
                    val minor = data.marks[subject.code]?.minor
                    val total = (minor ?: 0.0) + (score.value ?: 0.0)
                    "${subject.name}: ${if (minor == null) "minor not entered" else "${total.displayScore()}/100"}"
                }
                result.text = lines.joinToString("\n")
            })
            addView(result)
        }
    }

    private fun showSubjects() {
        card("Semester subjects") {
            addView(label("The semester's supplied subject list.", 14, MUTED))
            SemesterSubjects.all.forEach { subject ->
                val summary = summary(subject.code)
                val marks = data.marks[subject.code]
                addView(space(8))
                addView(label(subject.name, 17, WHITE, bold = true))
                addView(label("${subject.code} · ${subject.kind}", 13, MUTED))
                addView(label(
                    "Attendance: ${summary.first}/${summary.second} · ${percent(summary.first, summary.second)}%",
                    13, MUTED
                ))
                val markSummary = if (subject.internalOnly) {
                    "${marks?.minor?.displayScore() ?: "—"} / 50 internal"
                } else {
                    "${marks?.minor?.displayScore() ?: "—"} / 50 internal · ${marks?.major?.displayScore() ?: "—"} / 50 external"
                }
                addView(label(
                    "Marks: $markSummary",
                    13, MUTED
                ))
                divider()
            }
        }
    }

    private fun showTimetable() {
        card("Weekly timetable") {
            addView(label("Monday–Saturday", 14, MUTED))
            addView(button("Add timetable class", primary = true) { showTimetableDialog() })
            SemesterSubjects.days.forEach { day ->
                addView(space(8))
                addView(label(day, 16, WHITE, bold = true))
                val classes = data.timetable.filter { it.day == day }.sortedBy { it.start }
                if (classes.isEmpty()) addView(label("No classes added.", 13, MUTED))
                classes.forEach { item ->
                    addView(row {
                        val detail = column()
                        detail.addView(label("${item.start}–${item.end} · ${subject(item.subject).name}", 14, WHITE))
                        if (item.note.isNotBlank()) detail.addView(label(item.note, 12, MUTED))
                        addView(detail, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        addView(button("Delete") {
                            data.timetable.removeAll { it.id == item.id }
                            persist()
                        })
                    })
                }
                divider()
            }
        }
    }

    private fun showReports() {
        card("Attendance safety and safe bunks") {
            addView(label("Set the attendance target and the number of upcoming classes to plan for.", 14, MUTED))
            val subjectPicker = spinner(SemesterSubjects.all.map { it.name })
            addView(label("Subject", 13, MUTED))
            addView(subjectPicker)
            val target = editField("Target attendance (%)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply {
                setText("75")
            }
            val future = editField("Upcoming classes to plan", InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
            addView(target)
            addView(future)
            val result = label("Record some classes to calculate a plan.", 14, MUTED)
            addView(button("Calculate safe bunks", primary = true) {
                val goal = target.text.toString().toDoubleOrNull()
                val futureCount = future.text.toString().toIntOrNull()
                if (goal == null || goal !in 1.0..100.0 || futureCount == null || futureCount < 0) {
                    toast("Enter a target from 1 to 100 and a non-negative number of classes.")
                    return@button
                }
                val selected = SemesterSubjects.all[subjectPicker.selectedItemPosition]
                result.text = safeBunkMessage(selected.code, goal, futureCount)
            })
            addView(result)
        }
        card("Monthly attendance report") {
            val month = editField("Month (YYYY-MM)", InputType.TYPE_CLASS_TEXT).apply {
                setText(today().take(7))
            }
            addView(month)
            val report = column()
            addView(button("Show monthly report", primary = true) {
                val value = month.text.toString().trim()
                if (!Regex("""\d{4}-\d{2}""").matches(value)) {
                    toast("Enter a month as YYYY-MM.")
                    return@button
                }
                renderMonthly(report, value)
            })
            addView(report)
            renderMonthly(report, today().take(7))
        }
    }

    private fun showAssessments() {
        card("Assignments and practicals") {
            addView(label("Record coursework scores separately from the semester minor and major marks.", 14, MUTED))
            addView(button("Add assignment or practical", primary = true) { showAssessmentDialog() })
        }
        card("Saved assessments") {
            val assessments = data.assessments.sortedByDescending { it.date }
            if (assessments.isEmpty()) addView(label("No assignments or practicals recorded yet.", 14, MUTED))
            assessments.forEach { item ->
                addView(row {
                    val details = column()
                    details.addView(label(item.title, 15, WHITE, bold = true))
                    details.addView(label(
                        "${item.type.replaceFirstChar { it.uppercase() }} · ${subject(item.subject).name} · ${item.date}",
                        12, MUTED
                    ))
                    addView(details, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(label("${item.obtained.displayScore()}/${item.maximum.displayScore()}", 14, WHITE))
                    addView(button("×") {
                        confirm("Delete ${item.title}?") {
                            data.assessments.removeAll { it.id == item.id }
                            persist()
                        }
                    })
                })
                divider()
            }
        }
    }

    private fun showBackup() {
        card("Back up your data") {
            addView(label("Export attendance, marks, timetable and assessments to a JSON file. Keep a copy somewhere safe.", 14, MUTED))
            addView(button("Export backup", primary = true) {
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, "s6-student-tracker-backup.json")
                }
                startActivityForResult(intent, REQUEST_EXPORT)
            })
        }
        card("Restore a backup") {
            addView(label("Importing a backup replaces the data currently stored on this device.", 14, MUTED))
            addView(button("Choose backup file") {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                }
                startActivityForResult(intent, REQUEST_IMPORT)
            })
        }
        card("Reset tracker") {
            addView(label("Permanently erase all local student tracker data.", 14, MUTED))
            addView(button("Erase all data") {
                confirm("Erase all attendance, marks, timetable and assessment data? This cannot be undone.") {
                    data = TrackerData()
                    persist("All tracker data erased.")
                }
            })
        }
    }

    private fun showAttendanceDialog() {
        val form = formColumn()
        form.addView(label("Subject", 13, MUTED))
        val subjectPicker = spinner(SemesterSubjects.all.map { it.name })
        form.addView(subjectPicker)
        form.addView(label("Status", 13, MUTED))
        val statusPicker = spinner(SemesterSubjects.statuses)
        form.addView(statusPicker)
        form.addView(label("Date", 13, MUTED))
        val date = editField("Choose date", InputType.TYPE_CLASS_TEXT).apply {
            setText(today())
            isFocusable = false
            setOnClickListener { chooseDate(this) }
        }
        form.addView(date)
        val note = editField("Optional note", InputType.TYPE_CLASS_TEXT)
        form.addView(note)
        AlertDialog.Builder(this)
            .setTitle("Add attendance")
            .setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val dateValue = date.text.toString().trim()
                        if (!isDate(dateValue)) {
                            toast("Choose a valid date.")
                            return@setOnClickListener
                        }
                        data.attendance += AttendanceRecord(
                            id = System.currentTimeMillis(),
                            subject = SemesterSubjects.all[subjectPicker.selectedItemPosition].code,
                            date = dateValue,
                            status = SemesterSubjects.statuses[statusPicker.selectedItemPosition].lowercase(),
                            note = note.text.toString().trim()
                        )
                        persist()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }

    private fun showTimetableDialog() {
        val form = formColumn()
        val subjectPicker = spinner(SemesterSubjects.all.map { it.name })
        val dayPicker = spinner(SemesterSubjects.days)
        form.addView(label("Subject", 13, MUTED))
        form.addView(subjectPicker)
        form.addView(label("Day", 13, MUTED))
        form.addView(dayPicker)
        val start = editField("Start time (HH:MM)", InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME)
        val end = editField("End time (HH:MM)", InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME)
        val note = editField("Room or faculty (optional)", InputType.TYPE_CLASS_TEXT)
        form.addView(start)
        form.addView(end)
        form.addView(note)
        AlertDialog.Builder(this)
            .setTitle("Add timetable class")
            .setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val first = start.text.toString().trim()
                        val last = end.text.toString().trim()
                        if (!isTime(first) || !isTime(last) || last <= first) {
                            toast("Enter valid times; the end time must be after the start.")
                            return@setOnClickListener
                        }
                        data.timetable += TimetableEntry(
                            System.currentTimeMillis(),
                            SemesterSubjects.all[subjectPicker.selectedItemPosition].code,
                            SemesterSubjects.days[dayPicker.selectedItemPosition],
                            first,
                            last,
                            note.text.toString().trim()
                        )
                        persist()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }

    private fun showAssessmentDialog() {
        val form = formColumn()
        val subjectPicker = spinner(SemesterSubjects.all.map { it.name })
        val typePicker = spinner(listOf("Assignment", "Practical"))
        form.addView(label("Subject", 13, MUTED))
        form.addView(subjectPicker)
        form.addView(label("Type", 13, MUTED))
        form.addView(typePicker)
        val title = editField("Assignment or practical name", InputType.TYPE_CLASS_TEXT)
        val obtained = editField("Marks obtained", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val maximum = editField("Maximum marks", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("10") }
        val date = editField("Choose date", InputType.TYPE_CLASS_TEXT).apply {
            setText(today())
            isFocusable = false
            setOnClickListener { chooseDate(this) }
        }
        form.addView(title)
        form.addView(obtained)
        form.addView(maximum)
        form.addView(date)
        AlertDialog.Builder(this)
            .setTitle("Add assessment")
            .setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val earned = obtained.text.toString().toDoubleOrNull()
                        val possible = maximum.text.toString().toDoubleOrNull()
                        val dateValue = date.text.toString().trim()
                        if (title.text.isNullOrBlank() || earned == null || possible == null ||
                            possible <= 0 || earned < 0 || earned > possible || !isDate(dateValue)
                        ) {
                            toast("Enter a title, valid marks and date. Obtained marks cannot exceed maximum marks.")
                            return@setOnClickListener
                        }
                        data.assessments += Assessment(
                            System.currentTimeMillis(),
                            SemesterSubjects.all[subjectPicker.selectedItemPosition].code,
                            typePicker.selectedItem.toString().lowercase(),
                            title.text.toString().trim(),
                            earned,
                            possible,
                            dateValue
                        )
                        persist()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }

    private fun safeBunkMessage(code: String, targetPercent: Double, future: Int): String {
        val rows = data.attendance.filter { it.subject == code }
        val attended = rows.count { it.status == "attended" }
        val total = rows.size
        if (total == 0) return "Record some classes for ${subject(code).name} first."
        val target = targetPercent / 100.0
        if (target == 1.0 && attended < total) {
            return "A 100% target cannot be reached after an absence has been recorded."
        }
        val maximumAbsences = kotlin.math.floor(
            (attended + future - target * (total + future)) / target + 1e-9
        ).toInt().coerceIn(0, future)
        val requiredAttendance = if (attended + 1e-9 >= target * total) 0 else if (target == 1.0) {
            Int.MAX_VALUE
        } else kotlin.math.ceil((target * total - attended) / (1.0 - target)).toInt()
        val state = if (requiredAttendance == 0) {
            "Current attendance: ${percent(attended, total)}%. "
        } else {
            "Below target now. Attend the next $requiredAttendance classes without absence to reach the target. "
        }
        return "$state" +
            "With $future upcoming classes, you can miss up to $maximumAbsences and remain at or above ${targetPercent.displayScore()}%. " +
            "Current: $attended/$total attended."
    }

    private fun renderMonthly(container: LinearLayout, month: String) {
        container.removeAllViews()
        val rows = data.attendance.filter { it.date.startsWith(month) }
        val present = rows.count { it.status == "attended" }
        container.addView(label(
            if (rows.isEmpty()) "No classes recorded for $month."
            else "$month · ${percent(present, rows.size)}% · $present attended · ${rows.size - present} absences · ${rows.size} classes",
            14, if (rows.isEmpty()) MUTED else WHITE
        ))
        SemesterSubjects.all.forEach { subject ->
            val subjectRows = rows.filter { it.subject == subject.code }
            if (subjectRows.isNotEmpty()) {
                container.addView(label(
                    "${subject.name}: ${subjectRows.count { it.status == "attended" }}/${subjectRows.size} attended (${percent(subjectRows.count { it.status == "attended" }, subjectRows.size)}%)",
                    13, MUTED
                ))
            }
        }
    }

    private fun summary(code: String): Triple<Int, Int, Int> {
        val rows = data.attendance.filter { it.subject == code }
        return Triple(rows.count { it.status == "attended" }, rows.size, rows.count { it.status == "bunked" })
    }

    private fun subject(code: String): Subject =
        SemesterSubjects.all.firstOrNull { it.code == code } ?: error("Unknown subject: $code")

    private fun persist(message: String? = null) {
        store.save(data)
        render()
        message?.let(::toast)
    }

    private fun scoreFrom(input: EditText, name: String): ScoreValue {
        val raw = input.text.toString().trim()
        if (raw.isEmpty()) return ScoreValue(valid = true, value = null)
        val score = raw.toDoubleOrNull()
        if (score == null || score !in 0.0..50.0) {
            input.error = "$name must be between 0 and 50"
            input.requestFocus()
            return ScoreValue(valid = false, value = null)
        }
        input.error = null
        return ScoreValue(valid = true, value = score)
    }

    private fun chooseDate(target: EditText) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            target.setText(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun isDate(value: String): Boolean =
        Regex("""\d{4}-\d{2}-\d{2}""").matches(value) &&
            try {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value) != null
            } catch (_: ParseException) {
                false
            }

    private fun isTime(value: String): Boolean {
        if (!Regex("""\d{2}:\d{2}""").matches(value)) return false
        val hour = value.take(2).toIntOrNull() ?: return false
        val minute = value.takeLast(2).toIntOrNull() ?: return false
        return hour in 0..23 && minute in 0..59
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    @Deprecated("Uses the platform document picker for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, result: Intent?) {
        super.onActivityResult(requestCode, resultCode, result)
        if (resultCode != RESULT_OK || result?.data == null) return
        val uri = result.data!!
        when (requestCode) {
            REQUEST_EXPORT -> try {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                    writer.write(store.export(data))
                } ?: throw IOException("Could not open the selected backup file.")
                toast("Backup exported.")
            } catch (error: IOException) {
                toast("Backup export failed: ${error.message ?: "file error"}")
            }
            REQUEST_IMPORT -> try {
                val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IOException("Could not read the selected backup file.")
                data = store.import(json)
                store.save(data)
                render()
                toast("Backup restored.")
            } catch (error: IOException) {
                toast("Backup restore failed: ${error.message ?: "file error"}")
            } catch (error: org.json.JSONException) {
                toast("Backup restore failed: the selected file is not valid JSON.")
            } catch (error: IllegalArgumentException) {
                toast("Backup restore failed: ${error.message ?: "invalid backup"}")
            }
        }
    }

    private fun confirm(message: String, action: () -> Unit) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Continue") { _, _ -> action() }
            .show()
    }

    private fun subjectSummary(parent: LinearLayout, name: String, detail: String, percentage: Int) {
        val item = row()
        val labels = column()
        labels.addView(label(name, 14, WHITE, bold = true))
        labels.addView(label(detail, 12, MUTED))
        labels.addView(progressLine(percentage))
        item.addView(labels, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        item.addView(label(if (detail.startsWith("0/0")) "—" else "$percentage%", 13, MUTED).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        })
        parent.addView(item)
        parent.addView(View(this).apply {
            setBackgroundColor(LINE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
            ).apply { topMargin = dp(7); bottomMargin = dp(7) }
        })
    }

    private fun statCard(title: String, value: String): LinearLayout =
        column().apply {
            background = rounded(PANEL, 18)
            setPadding(dp(15), dp(12), dp(15), dp(12))
            addView(label(title, 12, MUTED))
            addView(label(value, 24, WHITE, bold = true))
        }

    private fun card(title: String? = null, build: LinearLayout.() -> Unit): LinearLayout {
        val box = column().apply {
            background = rounded(PANEL, 18)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        if (title != null) {
            box.addView(label(title, 18, WHITE, bold = true).apply {
                setPadding(0, 0, 0, dp(6))
            })
        }
        box.build()
        pageBody.addView(box)
        return box
    }

    private fun button(text: String, primary: Boolean = false, action: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            setTextColor(if (primary) WHITE else MUTED)
            background = rounded(if (primary) ACCENT else PANEL_LIGHT, 12)
            setPadding(dp(12), 0, dp(12), 0)
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)
            ).apply { topMargin = dp(8) }
        }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        }

    private fun editField(hint: String, type: Int): EditText =
        EditText(this).apply {
            this.hint = hint
            inputType = type
            textSize = 15f
            setTextColor(WHITE)
            setHintTextColor(MUTED)
            setSingleLine(true)
            background = rounded(PANEL_LIGHT, 10)
            setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
            ).apply { topMargin = dp(5); bottomMargin = dp(5) }
        }

    private fun spinner(items: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, items)
        setBackgroundColor(PANEL_LIGHT)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(5); bottomMargin = dp(5) }
    }

    private fun progressLine(percentage: Int): View {
        val color = when {
            percentage >= 75 -> GREEN
            percentage == 0 -> MUTED
            else -> AMBER
        }
        return FrameLayout(this).apply {
            background = rounded(PANEL_LIGHT, 8)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(5)
            ).apply { topMargin = dp(6); bottomMargin = dp(4) }
            val fill = View(this@MainActivity).apply { background = rounded(color, 8) }
            addView(fill, FrameLayout.LayoutParams(0, dp(5), Gravity.START))
            post {
                val width = (this.width * percentage / 100).coerceAtLeast(if (percentage > 0) dp(2) else 0)
                fill.layoutParams = FrameLayout.LayoutParams(width, dp(5), Gravity.START)
            }
        }
    }

    private fun divider() {
        pageBody.addView(View(this).apply {
            setBackgroundColor(LINE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
            ).apply { topMargin = dp(7); bottomMargin = dp(7) }
        })
    }

    private fun row(build: LinearLayout.() -> Unit = {}): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = matchWrap()
            build()
        }

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = matchWrap()
    }

    private fun formColumn(): LinearLayout = column().apply {
        setPadding(dp(20), dp(10), dp(20), dp(2))
    }

    private fun space(height: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun weighted(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun matchWrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun percent(present: Int, total: Int): Int =
        if (total == 0) 0 else (present * 100.0 / total).toInt().coerceIn(0, 100)

    private fun Double.displayScore(): String =
        if (this % 1.0 == 0.0) toInt().toString() else String.format(Locale.US, "%.1f", this)

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object {
        private const val REQUEST_EXPORT = 21
        private const val REQUEST_IMPORT = 22
        private const val WHITE = 0xFFEEF4FF.toInt()
        private const val MUTED = 0xFF9AABC3.toInt()
        private const val ACCENT = 0xFF526FC5.toInt()
        private const val GREEN = 0xFF39C98A.toInt()
        private const val AMBER = 0xFFF5B84B.toInt()
        private const val PANEL = 0xFF121D30.toInt()
        private const val PANEL_LIGHT = 0xFF1B2A42.toInt()
        private const val LINE = 0xFF263750.toInt()

        private fun dp(value: Int): Int =
            (value * android.content.res.Resources.getSystem().displayMetrics.density).toInt()
    }

    private data class ScoreValue(val valid: Boolean, val value: Double?)
}
