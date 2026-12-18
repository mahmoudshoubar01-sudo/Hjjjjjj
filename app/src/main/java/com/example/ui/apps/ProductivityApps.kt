package com.example.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AlarmEntity
import com.example.data.CalendarEventEntity
import com.example.data.NoteEntity
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// -------------------- NOTES APP --------------------
@Composable
fun NotesApp(
    notes: List<NoteEntity>,
    onBack: () -> Unit,
    onSaveNote: (title: String, content: String, colorKey: String, isPinned: Boolean, id: Long) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var creating by remember { mutableStateOf(false) }

    val filtered = notes.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true)
    }

    AppWindowScaffold(
        title = "Notes",
        subtitle = "${notes.size} saved • Offline SQLite",
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { creating = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_note_fab")
            ) { Icon(Icons.Rounded.Add, contentDescription = "New note") }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search notes…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No notes found. Tap + to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { note ->
                        val accent = noteAccentColor(note.colorKey)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                .clickable { editing = note }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
                                        Spacer(Modifier.width(8.dp))
                                        Text(note.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (note.isPinned) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = accent, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (note.content.isNotBlank()) {
                                    Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                                if (note.syncStatus == "PENDING") {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Pending sync", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBBF24))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        val current = editing
        var title by remember(current) { mutableStateOf(current?.title ?: "") }
        var body by remember(current) { mutableStateOf(current?.content ?: "") }
        var colorKey by remember(current) { mutableStateOf(current?.colorKey ?: "cyan") }
        var pinned by remember(current) { mutableStateOf(current?.isPinned ?: false) }

        AlertDialog(
            onDismissRequest = { creating = false; editing = null },
            title = { Text(if (current == null) "New Note" else "Edit Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.testTag("note_title_input"))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Content") }, minLines = 4, modifier = Modifier.testTag("note_body_input"))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("cyan", "indigo", "emerald", "amber", "rose").forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(noteAccentColor(key))
                                    .border(if (colorKey == key) 3.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { colorKey = key }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Pin", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() || body.isNotBlank()) {
                        onSaveNote(title, body, colorKey, pinned, current?.id ?: 0)
                        creating = false
                        editing = null
                    }
                }, modifier = Modifier.testTag("save_note_button")) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { creating = false; editing = null }) { Text("Cancel") } }
        )
    }
}

private fun noteAccentColor(key: String): Color = when (key) {
    "indigo" -> Color(0xFF818CF8)
    "emerald" -> Color(0xFF34D399)
    "amber" -> Color(0xFFFBBF24)
    "rose" -> Color(0xFFFB7185)
    else -> Color(0xFF38BDF8)
}

// -------------------- CALCULATOR APP --------------------
@Composable
fun CalculatorApp(onBack: () -> Unit) {
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }
    val history = remember { mutableStateListOf<String>() }

    fun evaluateExpression(raw: String): Double {
        val tokens = raw.replace("×", "*").replace("÷", "/").replace(" ", "")
        return object {
            var pos = -1
            var ch = 0
            fun nextChar() { ch = if (++pos < tokens.length) tokens[pos].code else -1 }
            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) { nextChar(); return true }
                return false
            }
            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < tokens.length) throw IllegalArgumentException("Unexpected char")
                return x
            }
            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    x = when {
                        eat('+'.code) -> x + parseTerm()
                        eat('-'.code) -> x - parseTerm()
                        else -> return x
                    }
                }
            }
            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    x = when {
                        eat('*'.code) -> x * parseFactor()
                        eat('/'.code) -> x / parseFactor()
                        eat('%'.code) -> x % parseFactor()
                        else -> return x
                    }
                }
            }
            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                var x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = tokens.substring(startPos, pos).toDouble()
                } else {
                    throw IllegalArgumentException("Bad expression")
                }
                return x
            }
        }.parse()
    }

    fun formatNum(v: Double): String = if (v.isNaN() || v.isInfinite()) "Error"
    else if (v % 1.0 == 0.0 && kotlin.math.abs(v) < 1e12) v.toLong().toString()
    else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')

    AppWindowScaffold(title = "Calculator", subtitle = "Standard & Scientific", onBack = onBack) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
                history.take(3).reversed().forEach { h ->
                    Text(h, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = expr.ifBlank { " " },
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Text(
                    text = result,
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.testTag("calc_result_text")
                )
            }

            Spacer(Modifier.height(16.dp))

            val sci = listOf("√", "x²", "sin", "cos", "(", ")")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sci.forEach { op ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                val currentVal = result.toDoubleOrNull() ?: expr.toDoubleOrNull() ?: 0.0
                                when (op) {
                                    "√" -> { result = formatNum(sqrt(currentVal)); expr = "" }
                                    "x²" -> { result = formatNum(currentVal * currentVal); expr = "" }
                                    "sin" -> { result = formatNum(sin(Math.toRadians(currentVal))); expr = "" }
                                    "cos" -> { result = formatNum(cos(Math.toRadians(currentVal))); expr = "" }
                                    else -> expr += op
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(op, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "±", "=")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { btn ->
                            val isOp = btn in listOf("÷", "×", "-", "+", "=")
                            val bg = when {
                                btn == "=" -> MaterialTheme.colorScheme.primary
                                isOp -> MaterialTheme.colorScheme.primaryContainer
                                btn == "C" -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val fg = when {
                                btn == "=" -> MaterialTheme.colorScheme.onPrimary
                                isOp -> MaterialTheme.colorScheme.primary
                                btn == "C" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Surface(
                                color = bg,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clickable {
                                        when (btn) {
                                            "C" -> { expr = ""; result = "0" }
                                            "⌫" -> expr = expr.dropLast(1)
                                            "±" -> expr = if (expr.startsWith("-")) expr.drop(1) else "-$expr"
                                            "=" -> {
                                                runCatching { evaluateExpression(expr) }
                                                    .onSuccess {
                                                        val formatted = formatNum(it)
                                                        history.add(0, "$expr = $formatted")
                                                        result = formatted
                                                        expr = formatted
                                                    }
                                                    .onFailure { result = "Error" }
                                            }
                                            else -> expr += btn
                                        }
                                    }
                                    .testTag("calc_btn_$btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(btn, style = MaterialTheme.typography.headlineMedium, color = fg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------- CALENDAR APP --------------------
@Composable
fun CalendarApp(
    events: List<CalendarEventEntity>,
    onBack: () -> Unit,
    onSaveEvent: (title: String, desc: String, dateKey: String, timeLabel: String, id: Long) -> Unit,
    onDeleteEvent: (Long) -> Unit
) {
    val cal = remember { mutableStateOf(Calendar.getInstance()) }
    val monthCursor = cal.value
    val fmtKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val fmtMonth = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }
    var selectedDateKey by remember { mutableStateOf(fmtKey.format(Date())) }
    var showAdd by remember { mutableStateOf(false) }

    val daysInMonth = monthCursor.getActualMaximum(Calendar.DAY_OF_MONTH)
    val year = monthCursor.get(Calendar.YEAR)
    val month = monthCursor.get(Calendar.MONTH)
    val firstDayOffset = remember(year, month) {
        val c = Calendar.getInstance().apply { set(year, month, 1) }
        c.get(Calendar.DAY_OF_WEEK) - 1
    }

    val dayEvents = events.filter { it.dateKey == selectedDateKey }

    AppWindowScaffold(
        title = "Calendar",
        subtitle = selectedDateKey,
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_event_fab")
            ) { Icon(Icons.Rounded.Add, contentDescription = "Add event") }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val c = monthCursor.clone() as Calendar
                    c.add(Calendar.MONTH, -1)
                    cal.value = c
                }) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month") }
                Text(fmtMonth.format(monthCursor.time), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = {
                    val c = monthCursor.clone() as Calendar
                    c.add(Calendar.MONTH, 1)
                    cal.value = c
                }) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month") }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))

            val cells = List(firstDayOffset) { 0 } + (1..daysInMonth).toList()
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxWidth().height(250.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(cells) { day ->
                    if (day == 0) {
                        Spacer(Modifier.size(38.dp))
                    } else {
                        val key = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                        val hasEvent = events.any { it.dateKey == key }
                        val selected = key == selectedDateKey
                        Column(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDateKey = key },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = day.toString(),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (hasEvent) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary))
                            }
                        }
                    }
                }
            }

            Text("Events on $selectedDateKey", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
            if (dayEvents.isEmpty()) {
                Text("No events scheduled. Tap + to add one.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dayEvents, key = { it.id }) { ev ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(ev.timeLabel, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                    if (ev.description.isNotBlank()) {
                                        Text(ev.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var time by remember { mutableStateOf("09:00") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Event ($selectedDateKey)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:mm)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveEvent(title, desc, selectedDateKey, time, 0)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

// -------------------- CLOCK & ALARM APP --------------------
@Composable
fun ClockApp(
    alarms: List<AlarmEntity>,
    onBack: () -> Unit,
    onSaveAlarm: (hour: Int, minute: Int, label: String, enabled: Boolean) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showAddAlarm by remember { mutableStateOf(false) }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> showAddAlarm = true }

    // Stopwatch state
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }
    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(50)
            swElapsedMs += 50
        }
    }

    // Timer state
    var timerSec by remember { mutableIntStateOf(60) }
    var timerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSec > 0) {
            delay(1000)
            timerSec -= 1
        }
        if (timerSec == 0) timerRunning = false
    }

    var clockStr by remember { mutableStateOf(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            clockStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    AppWindowScaffold(
        title = "Clock & Alarm",
        subtitle = clockStr,
        onBack = onBack,
        floatingActionButton = {
            if (tab == 0) {
                FloatingActionButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showAddAlarm = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("add_alarm_fab")
                ) { Icon(Icons.Rounded.Add, contentDescription = "Add alarm") }
            }
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Alarms") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Stopwatch") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Timer") })
            }

            when (tab) {
                0 -> {
                    if (alarms.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No alarms scheduled. Tap + to add one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(alarms, key = { it.id }) { a ->
                                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                String.format(Locale.US, "%02d:%02d", a.hour, a.minute),
                                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = if (a.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text("${a.label} • ${a.repeatDays}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(checked = a.enabled, onCheckedChange = { onToggleAlarm(a, it) })
                                        IconButton(onClick = { onDeleteAlarm(a) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete alarm", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val sec = (swElapsedMs / 1000) % 60
                    val min = (swElapsedMs / 60_000) % 60
                    val cs = (swElapsedMs % 1000) / 10
                    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily)
                        )
                        Spacer(Modifier.height(24.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { swRunning = !swRunning }) { Text(if (swRunning) "Pause" else "Start") }
                            OutlinedButton(onClick = {
                                if (swRunning) laps.add(0, String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs))
                                else { swElapsedMs = 0; laps.clear() }
                            }) { Text(if (swRunning) "Lap" else "Reset") }
                        }
                        Spacer(Modifier.height(16.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(laps) { lap ->
                                Text(lap, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                2 -> {
                    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(
                            String.format(Locale.US, "%02d:%02d", timerSec / 60, timerSec % 60),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFamily)
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { timerSec += 30 }) { Text("+30s") }
                            OutlinedButton(onClick = { timerSec += 60 }) { Text("+1m") }
                            OutlinedButton(onClick = { timerRunning = false; timerSec = 0 }) { Text("Clear") }
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { if (timerSec > 0) timerRunning = !timerRunning }) {
                            Text(if (timerRunning) "Pause" else "Start Timer")
                        }
                    }
                }
            }
        }
    }

    if (showAddAlarm) {
        var hourText by remember { mutableStateOf("07") }
        var minText by remember { mutableStateOf("30") }
        var label by remember { mutableStateOf("Morning alarm") }
        AlertDialog(
            onDismissRequest = { showAddAlarm = false },
            title = { Text("Add Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hourText, onValueChange = { hourText = it.filter(Char::isDigit).take(2) }, label = { Text("Hour (0-23)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minText, onValueChange = { minText = it.filter(Char::isDigit).take(2) }, label = { Text("Min (0-59)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (minText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSaveAlarm(h, m, label, true)
                    showAddAlarm = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAlarm = false }) { Text("Cancel") } }
        )
    }
}
