package com.example.daymark

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    state: DaymarkState,
    onOpenNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { state.selectDate(LocalDate.now()) }) { Text("Today") }
        }

        Spacer(Modifier.height(12.dp))
        SoftCard {
            MonthGrid(
                month = state.visibleMonth,
                selectedDate = state.selectedDate,
                onDateClick = state::selectDate,
                onMonthChange = state::showMonth
            )
        }

        // tasks first, then time tracked, then the note
        Spacer(Modifier.height(12.dp))
        SoftCard { TaskSection(state) }

        Spacer(Modifier.height(12.dp))
        TimeLogCard(state)

        Spacer(Modifier.height(12.dp))
        NoteRow(state, onOpenNote)

        Spacer(Modifier.height(24.dp))
    }
}