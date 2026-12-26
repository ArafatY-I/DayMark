package com.example.daymark

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.LocalTime

@Composable
fun rememberMinuteClock(): LocalTime {
    var time by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            time = LocalTime.now()
        }
    }
    return time
}

private fun hoursAndMinutes(totalMinutes: Int): String =
    "${totalMinutes / 60}h ${totalMinutes % 60}m"

/** Shows how much of the 24-hour day has passed and how much is left. */
@Composable
fun DayProgressCard() {
    val time = rememberMinuteClock()
    val passedMinutes = time.hour * 60 + time.minute
    val leftMinutes = 24 * 60 - passedMinutes
    val percent = passedMinutes * 100 / (24 * 60)
    val onCard = MaterialTheme.colorScheme.onPrimaryContainer

    SoftCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            "YOUR DAY",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = onCard
        )
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    hoursAndMinutes(passedMinutes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = onCard
                )
                Text("passed", style = MaterialTheme.typography.bodySmall, color = onCard)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    hoursAndMinutes(leftMinutes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = onCard,
                    textAlign = TextAlign.End
                )
                Text("left", style = MaterialTheme.typography.bodySmall, color = onCard)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (hour in 0 until 24) {
                val alpha = when {
                    hour < time.hour -> 1f
                    hour == time.hour -> 0.55f
                    else -> 0.2f
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "$percent% of today is gone · each block is one hour",
            style = MaterialTheme.typography.bodySmall,
            color = onCard
        )
    }
}