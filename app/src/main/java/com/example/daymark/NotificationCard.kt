package com.example.daymark

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Only shows up when notifications are switched off. Gives a one-tap way to fix it. */
@Composable
fun NotificationPermissionCard() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(Notifier.canNotify(context)) }

    // Re-check every second so the card disappears right after you turn them on.
    LaunchedEffect(Unit) {
        while (true) {
            on = Notifier.canNotify(context)
            delay(1000)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (!Notifier.canNotify(context)) Notifier.openSettings(context)
    }

    if (!on) {
        SoftCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
            Text(
                "Notifications are off",
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                "Daymark can't ring you when a reminder or the timer finishes until you turn them on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                if (Notifier.needsPermission(context)) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    Notifier.openSettings(context)
                }
            }) { Text("Turn on notifications") }
        }
        Spacer(Modifier.height(12.dp))
    }
}