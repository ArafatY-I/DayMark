package com.example.daymark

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TimerScreen(
    timer: FocusTimer,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = rememberNow(timer.running)
    val remaining = timer.remaining(now)
    val total = timer.fullMillis(timer.mode)
    val progress = if (total > 0) (1f - remaining.toFloat() / total).coerceIn(0f, 1f) else 0f
    val focusing = timer.mode == TimerMode.FOCUS
    val cardColor =
        if (focusing) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.primaryContainer
    val onCard =
        if (focusing) MaterialTheme.colorScheme.onTertiaryContainer
        else MaterialTheme.colorScheme.onPrimaryContainer

    var focusText by remember { mutableStateOf(timer.focusMinutes.toString()) }
    var breakText by remember { mutableStateOf(timer.breakMinutes.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    val presets = listOf(
        Triple("Pomodoro", 25, 5),
        Triple("Long", 50, 10),
        Triple("Short", 15, 3)
    )
    val today = LocalDate.now()
    val todayCount = timer.history.count { it.date == today }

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
            "Timer",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Focus in rounds, with breaks in between.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        timer.justFinished?.let { message ->
            Spacer(Modifier.height(12.dp))
            SoftCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    message,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                TextButton(onClick = { timer.dismissMessage() }) { Text("OK") }
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard(containerColor = cardColor) {
            Text(
                if (focusing) "FOCUS" else "BREAK",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onCard,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                formatCountdown(remaining),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = onCard,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = onCard.copy(alpha = 0.15f)
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (timer.running) timer.pause() else timer.start() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when {
                            timer.running -> "Pause"
                            remaining < total -> "Resume"
                            else -> "Start"
                        }
                    )
                }
                OutlinedButton(onClick = { timer.reset() }, modifier = Modifier.weight(1f)) {
                    Text("Reset")
                }
                OutlinedButton(onClick = { timer.switchMode() }, modifier = Modifier.weight(1f)) {
                    Text("Skip")
                }
            }
        }

        if (focusing) {
            Spacer(Modifier.height(12.dp))
            SoftCard {
                OutlinedTextField(
                    value = timer.label,
                    onValueChange = { timer.updateLabel(it) },
                    label = { Text("What are you focusing on?") },
                    placeholder = { Text("e.g. Studying, Coding, Writing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            Text(
                "Lengths",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            ChipRow {
                presets.forEach { (name, f, b) ->
                    ChoiceChip(
                        "$name $f/$b",
                        timer.focusMinutes == f && timer.breakMinutes == b,
                        onClick = {
                            if (timer.running) {
                                error = "Pause or reset the timer first."
                            } else {
                                timer.setDurations(f, b)
                                focusText = f.toString()
                                breakText = b.toString()
                                error = null
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Or set your own (minutes):", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = focusText,
                    onValueChange = { focusText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Focus") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = breakText,
                    onValueChange = { breakText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Break") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                val f = focusText.toIntOrNull()
                val b = breakText.toIntOrNull()
                if (timer.running) {
                    error = "Pause or reset the timer first."
                } else if (f == null || b == null || f !in 1..180 || b !in 1..60) {
                    error = "Focus can be 1 to 180 minutes and break 1 to 60."
                } else {
                    timer.setDurations(f, b)
                    error = null
                }
            }) { Text("Use these lengths") }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            Text(
                "Focused today",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${formatMinutes(timer.minutesOn(today).toDouble())} · " +
                        "$todayCount ${if (todayCount == 1) "session" else "sessions"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            SectionHeader("Focus history")
            if (timer.history.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Finished focus sessions will show up here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            timer.history.take(30).forEach { s ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            s.date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("${s.minutes} min", fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { timer.deleteSession(s.id) }) { Text("✕") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}