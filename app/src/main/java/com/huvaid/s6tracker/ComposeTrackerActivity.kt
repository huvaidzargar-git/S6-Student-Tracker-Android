package com.huvaid.s6tracker

import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import org.json.JSONException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition

private val Ink = Color(0xFF0A0F1C)
private val Panel = Color(0xFF121B2B)
private val PanelRaised = Color(0xFF1A263A)
private val Stroke = Color(0xFF293750)
private val Primary = Color(0xFF9AB7FF)
private val Mint = Color(0xFF65D7B0)
private val Gold = Color(0xFFF3C978)
private val Rose = Color(0xFFFF8898)
private val TextMain = Color(0xFFF1F4FC)
private val TextMuted = Color(0xFFA0ADC3)

private val TrackerColors = darkColorScheme(
    primary = Primary,
    onPrimary = Color(0xFF102044),
    secondary = Mint,
    onSecondary = Color(0xFF092C25),
    tertiary = Gold,
    background = Ink,
    onBackground = TextMain,
    surface = Panel,
    onSurface = TextMain,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = TextMuted,
    outline = Stroke,
    error = Rose,
    onError = Color(0xFF3D0710)
)

class ComposeTrackerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            TrackerApp(store = TrackerStore(this))
        }
    }
}

private enum class TrackerPage(val title: String, val icon: ImageVector) {
    HOME("Overview", Icons.Rounded.Home),
    ATTENDANCE("Attendance", Icons.Rounded.CheckCircle),
    MARKS("Marks", Icons.Rounded.AutoGraph),
    SUBJECTS("Subjects", Icons.Rounded.MenuBook),
    MORE("More", Icons.Rounded.MoreHoriz),
    TIMETABLE("Timetable", Icons.Rounded.CalendarMonth),
    REPORTS("Reports", Icons.Rounded.TrendingUp),
    TASKS("Tasks", Icons.Rounded.Assignment),
    BACKUP("Backup", Icons.Rounded.Backup)
}

@Composable
private fun TrackerApp(store: TrackerStore) {
    val context = LocalContext.current
    var data by remember { mutableStateOf<TrackerData?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var page by rememberSaveable { mutableStateOf(TrackerPage.HOME) }
    var pendingConfirmation by remember { mutableStateOf<(() -> Unit)?>(null) }
    var confirmationText by remember { mutableStateOf("") }
    var timetableCandidates by remember { mutableStateOf<List<TimetableDraft>>(emptyList()) }
    var showTimetablePreview by remember { mutableStateOf(false) }
    var recognizingTimetable by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val latest = store.load()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(store.export(latest))
                } ?: throw IOException("Could not open the selected file.")
                scope.launch { snackbar.showSnackbar("Backup exported.") }
            } catch (error: Exception) {
                scope.launch { snackbar.showSnackbar("Backup export failed: ${error.message ?: "file error"}") }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IOException("Could not read the selected file.")
                val restored = store.import(json)
                store.save(restored)
                data = restored
                scope.launch { snackbar.showSnackbar("Backup restored.") }
            } catch (error: IOException) {
                scope.launch { snackbar.showSnackbar("Backup restore failed: ${error.message ?: "file error"}") }
            } catch (error: JSONException) {
                scope.launch { snackbar.showSnackbar("Backup restore failed: invalid JSON.") }
            } catch (error: IllegalArgumentException) {
                scope.launch { snackbar.showSnackbar("Backup restore failed: ${error.message ?: "invalid backup"}") }
            }

            val timetablePhotoLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    recognizingTimetable = true
                    try {
                        val bitmap = context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream)
                        if (bitmap == null) {
                            recognizingTimetable = false
                            scope.launch { snackbar.showSnackbar("Could not open the selected image.") }
                        } else {
                            val image = InputImage.fromBitmap(bitmap, 0)
                            val recognizer = TextRecognition.getClient()
                            recognizer.process(image)
                                .addOnSuccessListener { result ->
                                    val lines = result.textBlocks.flatMap { block ->
                                        block.lines.mapNotNull { line ->
                                            val box = line.boundingBox ?: return@mapNotNull null
                                            OcrTextLine(
                                                text = line.text,
                                                left = box.left,
                                                top = box.top,
                                                right = box.right,
                                                bottom = box.bottom
                                            )
                                        }
                                    }
                                    timetableCandidates = TimetableOcrParser.parse(lines)
                                    recognizingTimetable = false
                                    showTimetablePreview = true
                                    recognizer.close()
                                }
                                .addOnFailureListener { error ->
                                    recognizingTimetable = false
                                    scope.launch { snackbar.showSnackbar("OCR failed: ${error.message ?: "text recognition error"}") }
                                    recognizer.close()
                                }
                        }
                    } catch (error: Exception) {
                        recognizingTimetable = false
                        scope.launch { snackbar.showSnackbar("Could not open timetable photo: ${error.message ?: "image error"}") }
                    }
                }
            }
        }
    }

    fun announce(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun saveImportedTimetable(drafts: List<TimetableDraft>): Boolean {
        val latest = data ?: return false
        var subjects = latest.subjects
        val additions = drafts.mapIndexed { index, draft ->
            val (updatedSubjects, subjectCode) =
                upsertDynamicSubject(subjects, draft.subject, draft.subjectCode)
            subjects = updatedSubjects
            TimetableEntry(
                id = System.currentTimeMillis() + index,
                subject = subjectCode,
                day = draft.day,
                start = draft.start,
                end = draft.end,
                note = draft.room,
                room = draft.room
            )
        }
        val merged = TimetableOperations.merge(latest.timetable, additions)
        val updated = latest.copy(subjects = subjects, timetable = merged)
        return try {
            store.save(updated)
            data = updated
            showTimetablePreview = false
            announce("${merged.size - latest.timetable.size} timetable classes merged; existing entries kept.")
            true
        } catch (error: Exception) {
            announce(error.message ?: "Could not save the timetable.")
            false
        }
    }

    fun reload() {
        loading = true
        loadError = null
        try {
            data = store.load()
            loading = false
        } catch (error: Exception) {
            loading = false
            loadError = error.message ?: "Could not load saved tracker data."
        }
    }

    LaunchedEffect(Unit) { reload() }
    BackHandler(enabled = page != TrackerPage.HOME) {
        page = when (page) {
            TrackerPage.TIMETABLE, TrackerPage.REPORTS, TrackerPage.TASKS, TrackerPage.BACKUP -> TrackerPage.MORE
            else -> TrackerPage.HOME
        }
    }

    val current = data
    MaterialTheme(colorScheme = TrackerColors) {
        Scaffold(
            containerColor = Ink,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TrackerTopBar(
                    title = page.title,
                    subtitle = if (page == TrackerPage.HOME) "SEMESTER 6  ·  YOUR ACADEMIC SPACE" else null
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Panel,
                    contentColor = TextMain,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    listOf(TrackerPage.HOME, TrackerPage.ATTENDANCE, TrackerPage.MARKS, TrackerPage.SUBJECTS, TrackerPage.MORE)
                        .forEach { destination ->
                            NavigationBarItem(
                                selected = page == destination ||
                                    (page in listOf(TrackerPage.TIMETABLE, TrackerPage.REPORTS, TrackerPage.TASKS, TrackerPage.BACKUP) && destination == TrackerPage.MORE),
                                onClick = { page = destination },
                                icon = { Icon(destination.icon, contentDescription = destination.title) },
                                label = { Text(destination.title, maxLines = 1, fontSize = 11.sp) },
                                alwaysShowLabel = true
                            )
                        }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Ink)
            ) {
                when {
                    loading -> LoadingState()
                    loadError != null -> ErrorState(loadError!!, ::reload)
                    current == null -> LoadingState()
                    else -> TrackerScreen(
                        page = page,
                        data = current,
                        onPage = { page = it },
                        onData = { next ->
                            try {
                                store.save(next)
                                data = next
                            } catch (error: Exception) {
                                announce(error.message ?: "Could not save your changes.")
                            }
                        },
                        onExport = { exportLauncher.launch("s6-student-tracker-backup.json") },
                        onImport = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                        onPickTimetablePhoto = {
                            timetablePhotoLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        onReset = {
                            confirmationText = "Erase all attendance, marks, timetable and task data? This cannot be undone."
                            pendingConfirmation = {
                                val empty = TrackerData(subjects = SemesterSubjects.legacy.toMutableList())
                                try {
                                    store.save(empty)
                                    data = empty
                                    announce("Tracker data cleared.")
                                } catch (error: Exception) {
                                    announce(error.message ?: "Could not clear tracker data.")
                                }
                            }
                        },
                        onConfirmDelete = { prompt, action ->
                            confirmationText = prompt
                            pendingConfirmation = action
                        }
                    )
                }
            }
        }
    }

    if (recognizingTimetable) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Reading timetable") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("Recognising subjects, days and times on this device…")
                }
            },
            confirmButton = {},
            containerColor = PanelRaised,
            titleContentColor = TextMain,
            textContentColor = TextMuted
        )
    }

    if (showTimetablePreview) {
        TimetableImportPreviewDialog(
            initial = timetableCandidates,
            subjects = current?.subjects.orEmpty(),
            onDismiss = { showTimetablePreview = false },
            onSave = ::saveImportedTimetable
        )
    }

    pendingConfirmation?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingConfirmation = null },
            title = { Text("Please confirm") },
            text = { Text(confirmationText) },
            confirmButton = {
                TextButton(onClick = {
                    pendingConfirmation = null
                    action()
                }) { Text("Continue", color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmation = null }) { Text("Cancel") }
            },
            containerColor = PanelRaised,
            titleContentColor = TextMain,
            textContentColor = TextMuted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerTopBar(title: String, subtitle: String?) {
    androidx.compose.material3.TopAppBar(
        title = {
            Column(verticalArrangement = Arrangement.Center) {
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Primary, letterSpacing = 1.sp)
                    Text("Student Tracker", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                } else {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        navigationIcon = {
            Surface(shape = RoundedCornerShape(14.dp), color = PanelRaised, modifier = Modifier.padding(start = 16.dp, end = 12.dp)) {
                Icon(Icons.Rounded.School, contentDescription = "Student Tracker", tint = Primary, modifier = Modifier.padding(9.dp).size(22.dp))
            }
        },
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Ink, titleContentColor = TextMain),
        windowInsets = WindowInsets.statusBars
    )
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CircularProgressIndicator(color = Primary)
            Text("Opening your semester…", color = TextMuted)
        }
    }
}

@Composable
private fun ErrorState(message: String, retry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.EventNote, null, tint = Rose, modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(14.dp))
        Text("We couldn't load your tracker", style = MaterialTheme.typography.titleLarge, color = TextMain)
        Text(message, color = TextMuted, modifier = Modifier.padding(vertical = 12.dp))
        Button(onClick = retry) { Text("Try again") }
    }
}

@Composable
private fun TrackerScreen(
    page: TrackerPage,
    data: TrackerData,
    onPage: (TrackerPage) -> Unit,
    onData: (TrackerData) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onPickTimetablePhoto: () -> Unit,
    onReset: () -> Unit,
    onConfirmDelete: (String, () -> Unit) -> Unit
) {
    when (page) {
        TrackerPage.HOME -> HomeScreen(data, onPage)
        TrackerPage.ATTENDANCE -> AttendanceScreen(data, onData, onConfirmDelete)
        TrackerPage.MARKS -> MarksScreen(data, onData)
        TrackerPage.SUBJECTS -> SubjectsScreen(data)
        TrackerPage.MORE -> MoreScreen(onPage)
        TrackerPage.TIMETABLE -> TimetableScreen(data, onData, onConfirmDelete, onPickTimetablePhoto)
        TrackerPage.REPORTS -> ReportsScreen(data)
        TrackerPage.TASKS -> TasksScreen(data, onData, onConfirmDelete)
        TrackerPage.BACKUP -> BackupScreen(onExport, onImport, onReset)
    }
}

@Composable
private fun HomeScreen(data: TrackerData, onPage: (TrackerPage) -> Unit) {
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    val attendanceTotal = data.attendance.size
    val present = data.attendance.count { it.status == "attended" }
    val attendancePercent = percent(present, attendanceTotal)
    val enteredMarks = subjects.count {
        data.marks[it.code]?.let { marks -> marks.minor != null || marks.major != null } == true
    }
    val marksAverage = subjects.mapNotNull { subject ->
        val marks = data.marks[subject.code] ?: return@mapNotNull null
        if (marks.minor == null && marks.major == null) null
        else {
            val maximum = if (subject.internalOnly) 50.0 else 100.0
            ((marks.minor ?: 0.0) + (marks.major ?: 0.0)) / maximum * 100.0
        }
    }.takeIf { it.isNotEmpty() }?.average()
    val upcoming = data.assessments.filter { it.date >= today() }.sortedBy { it.date }.take(3)

    ResponsiveList {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFF263B62), Color(0xFF152438), Panel)))
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text("YOUR ATTENDANCE", color = TextMuted, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.2.sp)
                                Text("$attendancePercent%", color = TextMain, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                                CircularProgressIndicator(
                                    progress = { attendancePercent / 100f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = if (attendancePercent >= 75) Mint else Gold,
                                    trackColor = Color.White.copy(alpha = .12f),
                                    strokeWidth = 7.dp
                                )
                                Text("$attendancePercent", color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { attendancePercent / 100f },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                            color = if (attendancePercent >= 75) Mint else Gold,
                            trackColor = Color.White.copy(alpha = .12f)
                        )
                        Text(
                            if (attendanceTotal == 0) "Log your first class to see your progress."
                            else "$present attended · ${attendanceTotal - present} absences · $attendanceTotal classes",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (attendanceTotal > 0) {
                            Text(
                                if (attendancePercent >= 75) "You're at or above the 75% safety mark."
                                else "You're below the 75% safety mark. Check Reports for a recovery plan.",
                                color = if (attendancePercent >= 75) Mint else Gold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
        item {
            BoxWithConstraints {
                val compact = maxWidth < 390.dp
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Classes", attendanceTotal.toString(), Icons.Rounded.Class, Modifier.weight(1f), if (compact) 14.sp else 16.sp)
                    StatCard("Bunked", data.attendance.count { it.status == "bunked" }.toString(), Icons.Rounded.EventNote, Modifier.weight(1f), if (compact) 14.sp else 16.sp)
                    StatCard("Marks", "$enteredMarks/${subjects.size}", Icons.Rounded.AutoGraph, Modifier.weight(1f), if (compact) 14.sp else 16.sp)
                }
            }
        }
        item {
            SectionHeading("Quick actions", "Keep today's progress up to date")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = { onPage(TrackerPage.ATTENDANCE) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Attendance")
                }
                FilledTonalButton(onClick = { onPage(TrackerPage.MARKS) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoGraph, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Update marks")
                }
            }
        }
        item {
            SectionHeading("Subject progress", "Attendance at a glance")
            subjects.take(4).forEach { subject ->
                val classes = data.attendance.filter { it.subject == subject.code }
                val attended = classes.count { it.status == "attended" }
                SubjectProgressRow(subject.name, attended, classes.size)
            }
            if (subjects.size > 4) {
                TextButton(onClick = { onPage(TrackerPage.SUBJECTS) }) { Text("View all ${subjects.size} subjects") }
            }
        }
        item {
            SectionHeading("Marks snapshot", "Keep your scores moving forward")
            if (enteredMarks == 0) {
                EmptyCard("No marks entered", "Add internal and external scores to see your progress.", Icons.Rounded.AutoGraph, "Update marks") {
                    onPage(TrackerPage.MARKS)
                }
            } else {
                CardBlock {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text("CURRENT AVERAGE", color = TextMuted, style = MaterialTheme.typography.labelSmall, letterSpacing = .8.sp)
                                Text("${marksAverage?.displayScore()}%", color = TextMain, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("$enteredMarks of ${subjects.size} subjects", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        subjects.filter { subject ->
                            data.marks[subject.code]?.let { it.minor != null || it.major != null } == true
                        }.take(3).forEach { subject ->
                            val marks = data.marks.getValue(subject.code)
                            val total = (marks.minor ?: 0.0) + (marks.major ?: 0.0)
                            val maximum = if (subject.internalOnly) 50.0 else 100.0
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(subject.name, color = TextMuted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text("${total.displayScore()} / ${maximum.toInt()}", color = TextMain, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        TextButton(onClick = { onPage(TrackerPage.MARKS) }) { Text("View and edit marks") }
                    }
                }
            }
        }
        item {
            SectionHeading("Upcoming tasks", "Assignments and practicals")
            if (upcoming.isEmpty()) {
                EmptyCard(
                    title = "Your task list is clear",
                    detail = "Add an assignment or practical to keep it on your radar.",
                    icon = Icons.Rounded.Assignment,
                    action = "Open tasks",
                    onAction = { onPage(TrackerPage.TASKS) }
                )
            } else {
                CardBlock {
                    upcoming.forEachIndexed { index, task ->
                        TaskRow(task)
                        if (index != upcoming.lastIndex) ThinDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier,
    valueSize: TextUnit
) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Primary, modifier = Modifier.size(19.dp))
            Text(value, color = TextMain, fontWeight = FontWeight.Bold, fontSize = valueSize, maxLines = 1)
            Text(title, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AttendanceScreen(
    data: TrackerData,
    onData: (TrackerData) -> Unit,
    confirmDelete: (String, () -> Unit) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    ResponsiveList {
        item {
            PageIntro(
                eyebrow = "CLASS LOG",
                title = "Attendance",
                detail = "Record each class and keep an eye on your subject-wise progress."
            )
        }
        item {
            Button(onClick = { showForm = true }, enabled = subjects.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.CheckCircle, null)
                Spacer(Modifier.width(8.dp))
                Text("Record a class")
            }
        }
        item {
            SectionHeading("By subject", "Leave, missed and bunked classes count as absences")
            CardBlock {
                subjects.forEachIndexed { index, subject ->
                    val records = data.attendance.filter { it.subject == subject.code }
                    SubjectProgressRow(subject.name, records.count { it.status == "attended" }, records.size)
                    if (index != subjects.lastIndex) ThinDivider()
                }
                if (subjects.isEmpty()) Text("Add subjects in Timetable first.", color = TextMuted)
            }
        }
        item {
            SectionHeading("Class history", "${data.attendance.size} records")
            if (data.attendance.isEmpty()) {
                EmptyCard("Nothing logged yet", "Your saved classes will appear here.", Icons.Rounded.EventNote, "Record a class") {
                    showForm = true
                }
            }
        }
        items(data.attendance.sortedWith(compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.id }), key = { it.id }) { record ->
            AttendanceRecordCard(record, data.subjects, confirmDelete) {
                onData(data.copy(attendance = data.attendance.filterNot { it.id == record.id }.toMutableList()))
            }
        }
    }
    if (showForm) {
        AttendanceFormDialog(
            subjects = subjects,
            onDismiss = { showForm = false },
            onSave = { record ->
                onData(data.copy(attendance = (data.attendance + record).toMutableList()))
                showForm = false
            }
        )
    }
}

@Composable
private fun AttendanceRecordCard(
    record: AttendanceRecord,
    subjects: List<Subject>,
    confirmDelete: (String, () -> Unit) -> Unit,
    delete: () -> Unit
) {
    CardBlock {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = statusColor(record.status).copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.EventNote, null, tint = statusColor(record.status), modifier = Modifier.padding(11.dp).size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(subjectName(record.subject, subjects), color = TextMain, fontWeight = FontWeight.SemiBold)
                Text("${record.date} · ${record.status.titleCase()}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                if (record.note.isNotBlank()) Text(record.note, color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { confirmDelete("Delete this attendance record?", delete) }) {
                Icon(Icons.Rounded.DeleteOutline, "Delete attendance record", tint = TextMuted)
            }
        }
    }
}

@Composable
private fun MarksScreen(data: TrackerData, onData: (TrackerData) -> Unit) {
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    val inputs = remember(data.marks) {
        subjects.associate { subject ->
            val marks = data.marks[subject.code]
            subject.code to mutableStateOf(
                (marks?.minor?.displayScore().orEmpty()) to (marks?.major?.displayScore().orEmpty())
            )
        }
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    val entered = subjects.count {
        val pair = inputs[it.code]!!.value
        pair.first.isNotBlank() || pair.second.isNotBlank()
    }
    val totals = subjects.mapNotNull { subject ->
        val mark = data.marks[subject.code] ?: return@mapNotNull null
        if (mark.minor == null && mark.major == null) null
        else {
            val maximum = if (subject.internalOnly) 50.0 else 100.0
            ((mark.minor ?: 0.0) + (mark.major ?: 0.0)) / maximum * 100.0
        }
    }
    val average = if (totals.isEmpty()) null else totals.average()
    ResponsiveList {
        item {
            PageIntro("ACADEMIC SCORES", "Marks", "Track internals and externals, then estimate the final score you're aiming for.")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallMetric("Subjects entered", "$entered / ${subjects.size}", Modifier.weight(1f))
                SmallMetric("Current average", average?.let { "${it.displayScore()}%" } ?: "—", Modifier.weight(1f))
            }
        }
        item { SectionHeading("Subject marks", "Each score is out of 50") }
        items(subjects, key = { it.code }) { subject ->
            val (minor, major) = inputs.getValue(subject.code).value
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(subject.name, color = TextMain, fontWeight = FontWeight.SemiBold)
                            Text(subject.code, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        val total = minor.toDoubleOrNull()?.plus(major.toDoubleOrNull() ?: 0.0)
                        Text(
                            total?.let { "${it.displayScore()} / ${if (subject.internalOnly) 50 else 100}" } ?: "Not entered",
                            color = Primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = minor,
                            onValueChange = { inputs.getValue(subject.code).value = it to major },
                            label = { Text("Minor / 50") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        if (!subject.internalOnly) {
                            OutlinedTextField(
                                value = major,
                                onValueChange = { inputs.getValue(subject.code).value = minor to it },
                                label = { Text("Major / 50") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                        } else {
                            Surface(Modifier.weight(1f).heightIn(min = 56.dp), color = PanelRaised, shape = RoundedCornerShape(12.dp)) {
                                Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                                    Text("Internal only", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    var invalid = false
                    val newMarks = data.marks.filterKeys { code ->
                        subjects.none { it.code == code }
                    }.toMutableMap()
                    subjects.forEach { subject ->
                        val values = inputs.getValue(subject.code).value
                        val minor = values.first.toScore()
                        val major = if (subject.internalOnly) null else values.second.toScore()
                        if ((values.first.isNotBlank() && minor == null) ||
                            (values.second.isNotBlank() && major == null) ||
                            (subject.internalOnly && values.second.isNotBlank())
                        ) invalid = true
                        if (minor != null || major != null) newMarks[subject.code] = SubjectMarks(minor, major)
                        else newMarks.remove(subject.code)
                    }
                    if (invalid) {
                        feedback = "Marks must be valid numbers from 0 to 50."
                    } else {
                        onData(data.copy(marks = newMarks))
                        feedback = "Marks saved on this device."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save marks") }
            feedback?.let { Text(it, color = if (it.startsWith("Marks must")) Rose else Mint, modifier = Modifier.padding(top = 8.dp)) }
        }
        item {
            SectionHeading("Marks prediction", "A planning estimate, not an official result")
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.filterNot { it.internalOnly }.forEach { subject ->
                        val saved = data.marks[subject.code]
                        val expected = inputs.getValue(subject.code).value.second.toScore()
                        val internal = saved?.minor
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(subject.name, color = TextMuted, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (internal == null) "Enter internal marks"
                                else "${((internal + (expected ?: 0.0))).displayScore()} / 100",
                                color = TextMain,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectsScreen(data: TrackerData) {
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    val average = subjects.mapNotNull { subject ->
        val marks = data.marks[subject.code] ?: return@mapNotNull null
        if (marks.minor == null && marks.major == null) null
        else {
            val maximum = if (subject.internalOnly) 50.0 else 100.0
            ((marks.minor ?: 0.0) + (marks.major ?: 0.0)) / maximum * 100.0
        }
    }.takeIf { it.isNotEmpty() }?.average()
    ResponsiveList {
        item {
            PageIntro("YOUR SEMESTER", "Subjects", "Your subjects, with attendance and marks together.")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallMetric("Subjects", subjects.size.toString(), Modifier.weight(1f))
                SmallMetric("Overall marks avg.", average?.let { "${it.displayScore()}%" } ?: "—", Modifier.weight(1f))
            }
        }
        items(subjects, key = { it.code }) { subject ->
            val rows = data.attendance.filter { it.subject == subject.code }
            val attended = rows.count { it.status == "attended" }
            val marks = data.marks[subject.code]
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(color = Primary.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.MenuBook, null, tint = Primary, modifier = Modifier.padding(10.dp).size(20.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(subject.name, color = TextMain, fontWeight = FontWeight.SemiBold)
                            Text("${subject.code} · ${subject.kind}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(color = PanelRaised, shape = RoundedCornerShape(50)) {
                            Text(subject.kind, color = TextMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                    Divider(color = Stroke)
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ATTENDANCE", color = TextMuted, style = MaterialTheme.typography.labelSmall, letterSpacing = .7.sp)
                        Text(if (rows.isEmpty()) "No classes" else "${percent(attended, rows.size)}% · $attended/${rows.size}", color = if (rows.isEmpty()) TextMuted else Mint, style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { percent(attended, rows.size) / 100f },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        color = if (percent(attended, rows.size) >= 75) Mint else Gold,
                        trackColor = PanelRaised
                    )
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("MARKS", color = TextMuted, style = MaterialTheme.typography.labelSmall, letterSpacing = .7.sp)
                        Text(
                            if (marks == null || (marks.minor == null && marks.major == null)) "Not entered"
                            else "${marks.minor?.displayScore() ?: "—"} / 50 · ${if (subject.internalOnly) "seminar" else "${marks.major?.displayScore() ?: "—"} / 50"}",
                            color = TextMain,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreScreen(onPage: (TrackerPage) -> Unit) {
    ResponsiveList {
        item { PageIntro("TOOLS", "More", "Everything else you need for this semester.") }
        items(listOf(
            Triple(TrackerPage.TIMETABLE, Icons.Rounded.CalendarMonth, "Weekly timetable"),
            Triple(TrackerPage.REPORTS, Icons.Rounded.TrendingUp, "Attendance reports & safe bunks"),
            Triple(TrackerPage.TASKS, Icons.Rounded.Assignment, "Assignments & practicals"),
            Triple(TrackerPage.BACKUP, Icons.Rounded.Backup, "Backup and restore")
        ), key = { it.first.name }) { (destination, icon, title) ->
            Card(
                onClick = { onPage(destination) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Panel)
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = Primary)
                    Text(title, color = TextMain, modifier = Modifier.weight(1f).padding(horizontal = 14.dp), fontWeight = FontWeight.Medium)
                    Text("›", color = TextMuted, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
private fun TimetableScreen(
    data: TrackerData,
    onData: (TrackerData) -> Unit,
    confirmDelete: (String, () -> Unit) -> Unit,
    pickPhoto: () -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var showSubjectForm by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var weekStart by rememberSaveable { mutableStateOf(TimetableOperations.mondayOfWeek(today())) }
    val weekDates = remember(weekStart) { TimetableOperations.datesForWeek(weekStart) }
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    ResponsiveList {
        item { PageIntro("WEEKLY PLAN", "Timetable", "Your Monday–Saturday classes, in one calm view.") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                FilledTonalButton(onClick = pickPhoto, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PhotoLibrary, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Import timetable photo")
                }
                Button(onClick = { showForm = true }, enabled = subjects.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CalendarMonth, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add timetable class")
                }
                OutlinedButton(onClick = { editingSubject = null; showSubjectForm = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add or manage subjects")
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { weekStart = TimetableOperations.shiftDate(weekStart, -7) }) { Text("‹ Previous") }
                Text("$weekStart – ${weekDates["Saturday"]}", color = TextMain, style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { weekStart = TimetableOperations.shiftDate(weekStart, 7) }) { Text("Next ›") }
            }
        }
        item {
            SectionHeading("Subjects", "${subjects.size} active")
            if (subjects.isEmpty()) EmptyCard("No subjects yet", "Add a subject or import a timetable.", Icons.Rounded.MenuBook)
            else CardBlock {
                subjects.forEachIndexed { index, subject ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(subject.name, color = TextMain, fontWeight = FontWeight.Medium)
                            subject.courseCode?.let { Text(it, color = TextMuted, style = MaterialTheme.typography.labelSmall) }
                        }
                        IconButton(onClick = { editingSubject = subject; showSubjectForm = true }) {
                            Icon(Icons.Rounded.Edit, "Edit subject", tint = Primary)
                        }
                        IconButton(onClick = {
                            confirmDelete("Archive ${subject.name}? Attendance, marks and coursework history will be kept; timetable entries will be removed.") {
                                onData(data.copy(
                                    subjects = data.subjects.map {
                                        if (it.code == subject.code) it.copy(archived = true) else it
                                    }.toMutableList(),
                                    timetable = data.timetable.filterNot { it.subject == subject.code }.toMutableList()
                                ))
                            }
                        }) { Icon(Icons.Rounded.DeleteOutline, "Archive subject", tint = TextMuted) }
                    }
                    if (index != subjects.lastIndex) ThinDivider()
                }
            }
            data.subjects.filter { it.archived }.forEach { archived ->
                OutlinedButton(
                    onClick = {
                        onData(data.copy(subjects = data.subjects.map {
                            if (it.code == archived.code) it.copy(archived = false) else it
                        }.toMutableList()))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Restore ${archived.name}") }
            }
        }
        items(SemesterSubjects.days) { day ->
            val classes = data.timetable.filter { it.day == day }.sortedBy { it.start }
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(day, color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${classes.size} ${if (classes.size == 1) "class" else "classes"}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    }
                    if (classes.isEmpty()) {
                        Text("Nothing scheduled. Add a class when you’re ready.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    } else classes.forEachIndexed { index, item ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(item.start, color = Primary, style = MaterialTheme.typography.labelMedium)
                                Text(item.end, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Divider(Modifier.height(35.dp).width(2.dp), color = Primary.copy(alpha = .6f))
                            Column(Modifier.weight(1f)) {
                                Text(subjectName(item.subject, data.subjects), color = TextMain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                if (item.note.isNotBlank()) Text(item.note, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = {
                                confirmDelete("Remove this timetable class?") {
                                    onData(data.copy(timetable = data.timetable.filterNot { it.id == item.id }.toMutableList()))
                                }
                            }) { Icon(Icons.Rounded.DeleteOutline, "Delete class", tint = TextMuted) }
                        }
                        val date = weekDates[day] ?: weekStart
                        val occurrenceKey = TimetableOperations.occurrenceKey(item, date)
                        val attendance = data.attendance.firstOrNull { it.occurrenceKey == occurrenceKey }
                        Text(
                            attendance?.let { "Recorded: ${it.status.titleCase()} · tap to correct" } ?: "Mark this class",
                            color = attendance?.let { statusColor(it.status) } ?: TextMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(
                                "Attend" to "attended",
                                "Leave" to "leave",
                                "Missed" to "missed",
                                "Bunked" to "bunked"
                            ).forEach { (label, status) ->
                                val selected = attendance?.status == status
                                FilledTonalButton(
                                    onClick = {
                                        onData(data.copy(attendance =
                                            TimetableOperations.recordOccurrence(data.attendance, item, date, status)
                                        ))
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (selected) Primary else PanelRaised,
                                        contentColor = if (selected) Ink else TextMain
                                    )
                                ) { Text(label, maxLines = 1, fontSize = 10.sp) }
                            }
                        }
                        if (index != classes.lastIndex) ThinDivider()
                    }
                }
            }
        }
    }
    if (showForm) TimetableFormDialog(
        subjects = subjects,
        onDismiss = { showForm = false },
        onSave = { entry ->
            onData(data.copy(timetable = TimetableOperations.merge(data.timetable, listOf(entry))))
            showForm = false
        }
    )
    if (showSubjectForm) SubjectFormDialog(
        initial = editingSubject,
        existing = data.subjects,
        onDismiss = { showSubjectForm = false },
        onSave = { subject ->
            val changed = if (editingSubject == null) {
                upsertDynamicSubject(data.subjects, subject.name, subject.courseCode).first
            } else {
                data.subjects.map {
                    if (it.code == editingSubject?.code) subject.copy(code = it.code) else it
                }
            }
            onData(data.copy(subjects = changed.toMutableList()))
            showSubjectForm = false
        }
    )
}

@Composable
private fun ReportsScreen(data: TrackerData) {
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    var selectedCode by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.code.orEmpty()) }
    var target by remember { mutableStateOf("75") }
    var futureClasses by remember { mutableStateOf("0") }
    var month by remember { mutableStateOf(today().take(7)) }
    var message by remember { mutableStateOf<String?>(null) }
    val monthly = data.attendance.filter { it.date.startsWith(month) }
    val monthlyPresent = monthly.count { it.status == "attended" }
    ResponsiveList {
        item { PageIntro("INSIGHTS", "Reports", "Understand your trends and plan your next move.") }
        item {
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Safe-bunk planner", "Set a target and upcoming class count")
                    if (subjects.isEmpty()) Text("Add subjects in Timetable first.", color = TextMuted)
                    else TrackerDropdown("Subject", subjects.map { it.name }, subjects.indexOfFirst { it.code == selectedCode }.coerceAtLeast(0)) {
                        selectedCode = subjects[it].code
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(target, { target = it }, label = { Text("Target %") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        OutlinedTextField(futureClasses, { futureClasses = it }, label = { Text("Future classes") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    Button(enabled = subjects.isNotEmpty(), onClick = {
                        val goal = target.toDoubleOrNull()
                        val upcoming = futureClasses.toIntOrNull()
                        message = if (goal == null || goal !in 1.0..100.0 || upcoming == null || upcoming < 0) {
                            "Enter a target between 1–100 and a non-negative class count."
                        } else safeBunkMessage(data, selectedCode, goal, upcoming)
                    }, modifier = Modifier.fillMaxWidth()) { Text("Calculate plan") }
                    message?.let {
                        Surface(color = PanelRaised, shape = RoundedCornerShape(14.dp)) {
                            Text(it, color = TextMain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            }
        }
        item {
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Monthly attendance", "See this month's class summary")
                    OutlinedTextField(month, { month = it }, label = { Text("Month (YYYY-MM)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    val validMonth = Regex("""\d{4}-\d{2}""").matches(month)
                    if (!validMonth) {
                        Text("Use the YYYY-MM format.", color = Rose, style = MaterialTheme.typography.bodySmall)
                    } else if (monthly.isEmpty()) {
                        Text("No classes recorded for $month.", color = TextMuted)
                    } else {
                        Text("${percent(monthlyPresent, monthly.size)}%", color = Primary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("$monthlyPresent attended · ${monthly.size - monthlyPresent} absences · ${monthly.size} total", color = TextMuted)
                        subjects.forEach { subject ->
                            val rows = monthly.filter { it.subject == subject.code }
                            if (rows.isNotEmpty()) {
                                Text("${subject.name}: ${rows.count { it.status == "attended" }}/${rows.size} attended", color = TextMain, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksScreen(
    data: TrackerData,
    onData: (TrackerData) -> Unit,
    confirmDelete: (String, () -> Unit) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    val subjects = data.subjects.activeSubjects().ifEmpty { SemesterSubjects.legacy }
    ResponsiveList {
        item { PageIntro("COURSEWORK", "Assignments & practicals", "Keep coursework scores separate from your exam marks.") }
        item {
            Button(onClick = { showForm = true }, enabled = subjects.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Assignment, null)
                Spacer(Modifier.width(8.dp))
                Text("Add assignment or practical")
            }
        }
        if (data.assessments.isEmpty()) {
            item {
                EmptyCard("No coursework yet", "Add your first assignment or practical score here.", Icons.Rounded.Assignment, "Add coursework") {
                    showForm = true
                }
            }
        }
        items(data.assessments.sortedByDescending { it.date }, key = { it.id }) { task ->
            CardBlock {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(color = if (task.date < today()) Rose.copy(alpha = .14f) else Primary.copy(alpha = .13f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Assignment, null, tint = if (task.date < today()) Rose else Primary, modifier = Modifier.padding(11.dp).size(20.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(task.title, color = TextMain, fontWeight = FontWeight.SemiBold)
                        Text("${task.type.titleCase()} · ${subjectName(task.subject, data.subjects)} · ${task.date}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${task.obtained.displayScore()}/${task.maximum.displayScore()}", color = Primary, fontWeight = FontWeight.Bold)
                        Text("MARKS", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { confirmDelete("Delete “${task.title}”?", {
                        onData(data.copy(assessments = data.assessments.filterNot { it.id == task.id }.toMutableList()))
                    }) }) { Icon(Icons.Rounded.DeleteOutline, "Delete coursework", tint = TextMuted) }
                }
            }
        }
    }
    if (showForm) AssessmentFormDialog(
        subjects = subjects,
        onDismiss = { showForm = false },
        onSave = { assessment ->
            onData(data.copy(assessments = (data.assessments + assessment).toMutableList()))
            showForm = false
        }
    )
}

@Composable
private fun BackupScreen(export: () -> Unit, import: () -> Unit, reset: () -> Unit) {
    ResponsiveList {
        item { PageIntro("YOUR DATA", "Backup & restore", "Your data stays on this device. Export a copy before switching phones.") }
        item {
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Backup, null, tint = Primary, modifier = Modifier.size(28.dp))
                    Text("Export your tracker", color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Save attendance, marks, timetable and coursework as a JSON backup.", color = TextMuted)
                    Button(onClick = export, modifier = Modifier.fillMaxWidth()) { Text("Export backup") }
                }
            }
        }
        item {
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Restore a backup", color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Restoring replaces the current data on this device.", color = TextMuted)
                    OutlinedButton(onClick = import, modifier = Modifier.fillMaxWidth()) { Text("Choose backup file") }
                }
            }
        }
        item {
            CardBlock {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Reset tracker", color = Rose, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Erase all locally stored student data. This cannot be undone.", color = TextMuted)
                    OutlinedButton(onClick = reset, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose)) {
                        Text("Erase all data")
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableImportPreviewDialog(
    initial: List<TimetableDraft>,
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (List<TimetableDraft>) -> Boolean
) {
    var rows by remember(initial) { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }

    fun update(index: Int, transform: (TimetableDraft) -> TimetableDraft) {
        rows = rows.mapIndexed { i, row -> if (i == index) transform(row) else row }
        error = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review timetable", color = TextMain) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Review every detected field before saving. Existing timetable entries are kept and duplicates are skipped.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                if (rows.isEmpty()) EmptyCard("No class rows detected", "OCR could not identify a timetable. Cancel and try a clearer photo.", Icons.Rounded.EventNote)
                rows.forEachIndexed { index, row ->
                    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Class ${index + 1}", color = TextMain, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                TextButton(onClick = { rows = rows.filterIndexed { i, _ -> i != index } }) {
                                    Text("Remove", color = Rose)
                                }
                            }
                            Text("Detected: ${row.sourceText}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            val match = subjects.firstOrNull {
                                normalizeSubjectName(it.name) == normalizeSubjectName(row.subject) ||
                                    (!row.subjectCode.isNullOrBlank() && it.courseCode.equals(row.subjectCode, true))
                            }
                            if (match != null) Text("Matches existing subject: ${match.name}", color = Mint, style = MaterialTheme.typography.labelSmall)
                            OutlinedTextField(
                                row.subject,
                                { value -> update(index) { it.copy(subject = value, uncertainFields = if (value.isBlank()) it.uncertainFields + "subject" else it.uncertainFields - "subject") } },
                                label = { Text(if ("subject" in row.uncertainFields) "Subject · review" else "Subject") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                isError = row.subject.isBlank() || "subject" in row.uncertainFields
                            )
                            OutlinedTextField(
                                row.subjectCode.orEmpty(),
                                { value -> update(index) { it.copy(subjectCode = value.ifBlank { null }) } },
                                label = { Text("Subject code (optional)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                row.room,
                                { value -> update(index) { it.copy(room = value) } },
                                label = { Text("Room (optional)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            val dayIndex = SemesterSubjects.days.indexOf(row.day).coerceAtLeast(0)
                            TrackerDropdown(
                                if ("day" in row.uncertainFields) "Day · review" else "Day",
                                SemesterSubjects.days,
                                dayIndex
                            ) { value ->
                                update(index) { it.copy(day = SemesterSubjects.days[value], uncertainFields = it.uncertainFields - "day") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    row.start,
                                    { value -> update(index) { it.copy(start = value, uncertainFields = if (validTime(value)) it.uncertainFields - "start" else it.uncertainFields + "start") } },
                                    label = { Text("Start") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    isError = !validTime(row.start)
                                )
                                OutlinedTextField(
                                    row.end,
                                    { value -> update(index) { it.copy(end = value, uncertainFields = if (validTime(value)) it.uncertainFields - "end" else it.uncertainFields + "end") } },
                                    label = { Text("End") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    isError = !validTime(row.end)
                                )
                            }
                            if (row.uncertainFields.isNotEmpty()) {
                                Text(
                                    "Review highlighted fields: ${row.uncertainFields.joinToString()}",
                                    color = Gold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
                error?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = rows.isNotEmpty(),
                onClick = {
                    val invalid = rows.any {
                        it.subject.isBlank() ||
                            it.day !in SemesterSubjects.days ||
                            !validTime(it.start) ||
                            !validTime(it.end) ||
                            it.end <= it.start
                    }
                    if (rows.any { it.uncertainFields.isNotEmpty() }) {
                        error = "Review every highlighted field before saving."
                    } else if (invalid) {
                        error = "Check subject, day and valid class times."
                    } else onSave(rows)
                }
            ) { Text("Confirm & merge") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = PanelRaised,
        titleContentColor = TextMain,
        textContentColor = TextMuted
    )
}

@Composable
private fun SubjectFormDialog(
    initial: Subject?,
    existing: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (Subject) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var code by remember(initial) { mutableStateOf(initial?.courseCode.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(
        title = if (initial == null) "Add subject" else "Edit subject",
        dismiss = onDismiss,
        confirm = {
            val cleanCode = code.trim()
            val duplicate = existing.firstOrNull {
                it.code != initial?.code &&
                    (normalizeSubjectName(it.name) == normalizeSubjectName(name) ||
                        (cleanCode.isNotEmpty() && it.courseCode.equals(cleanCode, true)))
            }
            when {
                name.isBlank() -> error = "Enter a subject name."
                duplicate != null -> error = "That subject already exists."
                else -> onSave(Subject(
                    code = initial?.code ?: "subject-${java.util.UUID.randomUUID()}",
                    name = name.trim(),
                    kind = initial?.kind ?: "Subject",
                    internalOnly = initial?.internalOnly ?: false,
                    courseCode = cleanCode.ifBlank { null }
                ))
            }
        }
    ) {
        OutlinedTextField(name, { name = it; error = null }, label = { Text("Subject name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(code, { code = it; error = null }, label = { Text("Subject code (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        error?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun AttendanceFormDialog(
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (AttendanceRecord) -> Unit
) {
    var subjectIndex by remember { mutableStateOf(0) }
    var statusIndex by remember { mutableStateOf(0) }
    var date by remember { mutableStateOf(today()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showDate by remember { mutableStateOf(false) }
    FormDialog(title = "Record attendance", dismiss = onDismiss, confirm = {
        val parsed = validateDate(date)
        if (parsed == null) error = "Choose a valid date."
        else if (subjects.isNotEmpty()) onSave(AttendanceRecord(System.currentTimeMillis(), subjects[subjectIndex].code, parsed, SemesterSubjects.statuses[statusIndex].lowercase(), note.trim()))
    }) {
        TrackerDropdown("Subject", subjects.map { it.name }, subjectIndex) { subjectIndex = it }
        TrackerDropdown("Class status", SemesterSubjects.statuses, statusIndex) { statusIndex = it }
        OutlinedTextField(
            date, { date = it; error = null }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(),
            trailingIcon = { IconButton(onClick = { showDate = true }) { Icon(Icons.Rounded.CalendarMonth, "Choose date") } },
            singleLine = true, isError = error != null
        )
        OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 3)
        error?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
    }
    if (showDate) TrackerDatePicker(date, { date = it; error = null }, { showDate = false })
}

@Composable
private fun TimetableFormDialog(
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (TimetableEntry) -> Unit
) {
    var subjectIndex by remember { mutableStateOf(0) }
    var dayIndex by remember { mutableStateOf(0) }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(title = "Add to timetable", dismiss = onDismiss, confirm = {
        if (!validTime(start) || !validTime(end) || end <= start) error = "Enter valid times; end must be after start."
        else if (subjects.isNotEmpty()) onSave(TimetableEntry(
            System.currentTimeMillis(),
            subjects[subjectIndex].code,
            SemesterSubjects.days[dayIndex],
            start,
            end,
            note.trim(),
            room = note.trim()
        ))
    }) {
        TrackerDropdown("Subject", subjects.map { it.name }, subjectIndex) { subjectIndex = it }
        TrackerDropdown("Day", SemesterSubjects.days, dayIndex) { dayIndex = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(start, { start = it }, label = { Text("Start (HH:MM)") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text("End (HH:MM)") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        OutlinedTextField(note, { note = it }, label = { Text("Room / faculty (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        error?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun AssessmentFormDialog(
    subjects: List<Subject>,
    onDismiss: () -> Unit,
    onSave: (Assessment) -> Unit
) {
    var subjectIndex by remember { mutableStateOf(0) }
    var typeIndex by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var obtained by remember { mutableStateOf("") }
    var maximum by remember { mutableStateOf("10") }
    var date by remember { mutableStateOf(today()) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDate by remember { mutableStateOf(false) }
    FormDialog(title = "Add coursework", dismiss = onDismiss, confirm = {
        val score = obtained.toDoubleOrNull()
        val max = maximum.toDoubleOrNull()
        val parsed = validateDate(date)
        if (title.isBlank() || score == null || max == null || max <= 0 || score < 0 || score > max || parsed == null) {
            error = "Enter a title, valid date and marks within the maximum."
        } else {
            if (subjects.isNotEmpty()) onSave(Assessment(
                System.currentTimeMillis(),
                subjects[subjectIndex].code,
                listOf("assignment", "practical")[typeIndex],
                title.trim(),
                score,
                max,
                parsed
            ))
        }
    }) {
        TrackerDropdown("Subject", subjects.map { it.name }, subjectIndex) { subjectIndex = it }
        TrackerDropdown("Type", listOf("Assignment", "Practical"), typeIndex) { typeIndex = it }
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(obtained, { obtained = it }, label = { Text("Score") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(maximum, { maximum = it }, label = { Text("Out of") }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        OutlinedTextField(date, { date = it; error = null }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), trailingIcon = {
            IconButton(onClick = { showDate = true }) { Icon(Icons.Rounded.CalendarMonth, "Choose date") }
        }, singleLine = true, isError = error != null)
        error?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
    }
    if (showDate) TrackerDatePicker(date, { date = it; error = null }, { showDate = false })
}

@Composable
private fun FormDialog(
    title: String,
    dismiss: () -> Unit,
    confirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title, color = TextMain, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        },
        confirmButton = {
            Button(onClick = confirm) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
        containerColor = PanelRaised,
        titleContentColor = TextMain,
        textContentColor = TextMuted
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerDatePicker(initial: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    val initialMillis = parseDateMillis(initial)
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onSelect(formatDateMillis(it)) }
                onDismiss()
            }) { Text("Choose") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = PanelRaised)
    ) {
        DatePicker(state = state, colors = androidx.compose.material3.DatePickerDefaults.colors(containerColor = PanelRaised))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerDropdown(label: String, options: List<String>, selected: Int, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = options.getOrElse(selected) { options.firstOrNull().orEmpty() },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            singleLine = true
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onSelected(index); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
private fun SmallMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = TextMain, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, color = TextMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SubjectProgressRow(name: String, attended: Int, total: Int) {
    Column(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(name, color = TextMain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(if (total == 0) "—" else "${percent(attended, total)}%", color = if (total == 0) TextMuted else if (percent(attended, total) >= 75) Mint else Gold, style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { percent(attended, total) / 100f },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            color = if (percent(attended, total) >= 75) Mint else Gold,
            trackColor = PanelRaised
        )
        Text("$attended attended · $total recorded", color = TextMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TaskRow(task: Assessment) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Assignment, null, tint = Primary)
        Column(Modifier.weight(1f)) {
            Text(task.title, color = TextMain, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${task.date} · ${task.type.titleCase()}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
        }
        Text("${task.obtained.displayScore()}/${task.maximum.displayScore()}", color = TextMuted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun PageIntro(eyebrow: String, title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)) {
        Text(eyebrow, color = Primary, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp)
        Text(title, color = TextMain, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(detail, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SectionHeading(title: String, detail: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 3.dp, bottom = 7.dp)) {
        Text(title, color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        detail?.let { Text(it, color = TextMuted, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun CardBlock(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun EmptyCard(title: String, detail: String, icon: ImageVector, action: String? = null, onAction: (() -> Unit)? = null) {
    CardBlock {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(color = Primary.copy(alpha = .12f), shape = CircleShape) {
                Icon(icon, null, tint = Primary, modifier = Modifier.padding(13.dp).size(24.dp))
            }
            Text(title, color = TextMain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, color = TextMuted, style = MaterialTheme.typography.bodySmall)
            if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun ResponsiveList(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().align(Alignment.TopCenter),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 18.dp, end = 18.dp, top = 14.dp, bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(13.dp),
            content = content
        )
    }
}

@Composable
private fun ThinDivider() {
    Divider(color = Stroke.copy(alpha = .7f), modifier = Modifier.padding(vertical = 3.dp))
}

private fun statusColor(status: String): Color = when (status.lowercase()) {
    "attended" -> Mint
    "bunked" -> Rose
    else -> Gold
}

private fun subjectName(code: String, subjects: List<Subject> = emptyList()): String =
    (subjects + SemesterSubjects.legacy).firstOrNull { it.code == code }?.name ?: code

private fun percent(present: Int, total: Int): Int =
    if (total == 0) 0 else (present * 100.0 / total).toInt().coerceIn(0, 100)

private fun Double.displayScore(): String =
    if (this % 1.0 == 0.0) toInt().toString() else String.format(Locale.US, "%.1f", this)

private fun String.titleCase(): String = replaceFirstChar { it.uppercase() }

private fun String.toScore(): Double? {
    if (isBlank()) return null
    return toDoubleOrNull()?.takeIf { it in 0.0..50.0 }
}

private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun validateDate(value: String): String? {
    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(value)) return null
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    return try {
        format.parse(value)?.let { format.format(it) }
    } catch (_: Exception) {
        null
    }
}

private fun validTime(value: String): Boolean {
    if (!Regex("""\d{2}:\d{2}""").matches(value)) return false
    val hour = value.take(2).toIntOrNull() ?: return false
    val minute = value.takeLast(2).toIntOrNull() ?: return false
    return hour in 0..23 && minute in 0..59
}

private fun parseDateMillis(value: String): Long? =
    try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value)?.time
    } catch (_: Exception) {
        null
    }

private fun formatDateMillis(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

private fun safeBunkMessage(data: TrackerData, code: String, targetPercent: Double, future: Int): String {
    val records = data.attendance.filter { it.subject == code }
    val present = records.count { it.status == "attended" }
    val total = records.size
    if (total == 0) return "Record some classes for ${subjectName(code, data.subjects)} first."
    val target = targetPercent / 100.0
    if (target == 1.0 && present < total) return "A 100% target cannot be reached after an absence has been recorded."
    val possibleAbsences = if (target == 1.0) 0 else
        kotlin.math.floor((present + future - target * (total + future)) / (1.0 - target) + 1e-9)
            .toInt().coerceIn(0, future)
    val recovery = if (present >= target * total) 0 else
        kotlin.math.ceil((target * total - present) / (1.0 - target)).toInt()
    val current = percent(present, total)
    val status = when {
        recovery == 0 -> "Current attendance is $current%."
        future < recovery -> "Below target now. You need $recovery consecutive attended classes; $future are included in this plan."
        else -> "Below target now. Attend the next $recovery classes without absence to reach the target."
    }
    val plan = if (recovery > future) {
        "Attending all $future planned classes will not yet reach ${targetPercent.displayScore()}%."
    } else {
        "With $future upcoming classes, miss up to $possibleAbsences and remain at or above ${targetPercent.displayScore()}%."
    }
    return "$status $plan"
}
