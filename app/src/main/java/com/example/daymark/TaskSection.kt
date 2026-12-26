package com.example.daymark

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
fun TaskSection(state: DaymarkState) {
    val todays = state.tasks.filter { it.date == state.selectedDate }
    val pending = todays.filter { !it.done }
    val completed = todays.filter { it.done }
    var newTitle by remember { mutableStateOf("") }

    Column(Modifier.fillMaxWidth()) {
        Text(
            "Tasks (${completed.size} of ${todays.size} done)",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("New task") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                state.addTask(newTitle)
                newTitle = ""
            }) { Text("Add") }
        }

        if (todays.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("No tasks for this day yet.", style = MaterialTheme.typography.bodyMedium)
        }
        if (pending.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Pending", style = MaterialTheme.typography.labelLarge)
            pending.forEach { TaskRow(it, state) }
        }
        if (completed.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Completed", style = MaterialTheme.typography.labelLarge)
            completed.forEach { TaskRow(it, state) }
        }
    }
}

@Composable
private fun TaskRow(task: Task, state: DaymarkState) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = task.done, onCheckedChange = { state.toggleTask(task.id) })
        Text(
            task.title,
            modifier = Modifier.weight(1f),
            textDecoration = if (task.done) TextDecoration.LineThrough else null
        )
        TextButton(onClick = { state.deleteTask(task.id) }) { Text("✕") }
    }
}