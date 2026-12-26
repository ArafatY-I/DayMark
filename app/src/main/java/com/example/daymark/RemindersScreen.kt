package com.example.daymark

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    store: ReminderStore,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val is24 = DateFormat.is24HourFormat(context)
    val timeFormat = remember(is24) {
        DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a")
    }
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE, MMM d") }

    rememberMinuteClock() // keeps Upcoming and Past fresh as time passes
    val nowMillis = System.currentTimeMillis()

    val start = remember { LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(start.toLocalDate()) }
    var time by remember { mutableStateOf(start.toLocalTime()) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    fun pick(dt: LocalDateTime) {
        date = dt.toLocalDate()
        time = dt.toLocalTime().withSecond(0).withNano(0)
        error = null
    }

    val upcoming = store.reminders.filter { it.triggerMillis > nowMillis }
        .sortedBy { it.triggerMillis }
    val past = store.reminders.filter { it.triggerMillis <= nowMillis }
        .sortedByDescending { it.triggerMillis }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Button(onClick = onBack) { Text("Done") }
        }
        Text(
            "Reminders",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Daymark will ring you at the time you pick.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        NotificationPermissionCard()

        SoftCard {
            Text(
                "New reminder",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What should I remind you about?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                    Text("📅 " + date.format(dateFormat))
                }
                OutlinedButton(onClick = { showTime = true }, modifier = Modifier.weight(1f)) {
                    Text("⏰ " + time.format(timeFormat))
                }
            }
            Spacer(Modifier.height(8.dp))
            ChipRow {
                ChoiceChip("In 15 min", false, onClick = { pick(LocalDateTime.now().plusMinutes(15)) })
                ChoiceChip("In 1 hour", false, onClick = { pick(LocalDateTime.now().plusHours(1)) })
                ChoiceChip("Tomorrow 9:00", false, onClick = {
                    pick(LocalDate.now().plusDays(1).atTime(9, 0))
                })
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val trigger = LocalDateTime.of(date, time)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    if (title.isBlank()) {
                        error = "Give your reminder a name first."
                    } else if (trigger <= System.currentTimeMillis()) {
                        error = "Pick a time in the future."
                    } else {
                        store.add(title, trigger)
                        title = ""
                        error = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Set reminder") }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader("Upcoming")
            if (upcoming.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Nothing coming up. Set one above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            upcoming.forEach { r ->
                ReminderRow(r, dateFormat, timeFormat, onDelete = { store.delete(r.id) })
            }
        }

        if (past.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SoftCard {
                SectionHeader("Earlier", actionLabel = "Clear", onAction = { store.clearPast() })
                past.take(20).forEach { r ->
                    ReminderRow(r, dateFormat, timeFormat, onDelete = { store.delete(r.id) })
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis =
                date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        error = null
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showTime) {
        val timeState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = is24
        )
        Dialog(
            onDismissRequest = { showTime = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timeState)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showTime = false }) { Text("Cancel") }
                        TextButton(onClick = {
                            time = LocalTime.of(timeState.hour, timeState.minute)
                            error = null
                            showTime = false
                        }) { Text("OK") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: Reminder,
    dateFormat: DateTimeFormatter,
    timeFormat: DateTimeFormatter,
    onDelete: () -> Unit
) {
    val whenText = Instant.ofEpochMilli(reminder.triggerMillis)
        .atZone(ZoneId.systemDefault())
        .let { it.format(dateFormat) + " · " + it.format(timeFormat) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(reminder.title, fontWeight = FontWeight.SemiBold)
            Text(
                whenText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onDelete) { Text("✕") }
    }
}