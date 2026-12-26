package com.example.daymark

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun InsightsScreen(state: DaymarkState, modifier: Modifier = Modifier) {
    val total = state.tasks.size
    val done = state.tasks.count { it.done }
    val percent = if (total == 0) 0 else done * 100 / total

    val today = LocalDate.now()
    val weekStart = today.minusDays(6)
    val thisWeek = state.tasks.filter { !it.date.isBefore(weekStart) && !it.date.isAfter(today) }
    val thisWeekDone = thisWeek.count { it.done }

    Column(modifier.padding(horizontal = 16.dp)) {
        Text("Insights", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        StatCard("Tasks completed", "$done of $total ($percent%)")
        Spacer(Modifier.height(12.dp))
        StatCard("Last 7 days", "$thisWeekDone of ${thisWeek.size} tasks done")
        Spacer(Modifier.height(12.dp))
        StatCard("Days with a note", state.noteCount.toString())
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}