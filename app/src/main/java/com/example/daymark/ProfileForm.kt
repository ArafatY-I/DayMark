package com.example.daymark

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A round picture: the photo if there is one, otherwise the first letter of the name. */
@Composable
fun PhotoAvatar(
    photoPath: String?,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberPhoto(photoPath)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                name.trim().take(1).uppercase().ifEmpty { "?" },
                style = if (size > 80.dp) MaterialTheme.typography.displaySmall
                else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

/** Name, age and photo fields. Used on the first-launch screen and when editing the profile. */
@Composable
fun ProfileForm(
    initialName: String,
    initialAge: Int?,
    initialPhoto: String?,
    submitLabel: String,
    onSubmit: (String, Int?, String?) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialName) }
    var ageText by remember { mutableStateOf(initialAge?.toString() ?: "") }
    var photoPath by remember { mutableStateOf(initialPhoto) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = savePhoto(context, uri)
            if (saved != null) {
                val previous = photoPath
                if (previous != null && previous != initialPhoto) deletePhotoFile(previous)
                photoPath = saved
                error = null
            } else {
                error = "Could not use that photo. Try another one."
            }
        }
    }
    val choosePhoto = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PhotoAvatar(photoPath, name, 96.dp, Modifier.clickable { choosePhoto() })
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { choosePhoto() }) {
                    Text(if (photoPath == null) "Add photo" else "Change photo")
                }
                if (photoPath != null) {
                    TextButton(onClick = {
                        val current = photoPath
                        if (current != null && current != initialPhoto) deletePhotoFile(current)
                        photoPath = null
                    }) { Text("Remove") }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Your name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = ageText,
            onValueChange = { ageText = it.filter { c -> c.isDigit() }.take(3) },
            label = { Text("Age (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val age = ageText.trim().toIntOrNull()
                    if (cleanName.isEmpty()) {
                        error = "Please enter your name."
                    } else if (ageText.isNotBlank() && (age == null || age !in 1..120)) {
                        error = "Enter an age between 1 and 120, or leave it empty."
                    } else {
                        val finalPhoto = photoPath
                        if (initialPhoto != null && initialPhoto != finalPhoto) {
                            deletePhotoFile(initialPhoto)
                        }
                        onSubmit(cleanName, age, finalPhoto)
                    }
                },
                modifier = if (onCancel == null) Modifier.fillMaxWidth() else Modifier
            ) { Text(submitLabel) }

            if (onCancel != null) {
                OutlinedButton(onClick = {
                    val current = photoPath
                    if (current != null && current != initialPhoto) deletePhotoFile(current)
                    onCancel()
                }) { Text("Cancel") }
            }
        }
    }
}

/** Shown once, the first time the app opens. */
@Composable
fun ProfileSetupScreen(state: DaymarkState, modifier: Modifier = Modifier) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            "Welcome to Daymark",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Set up your profile. It stays on this phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        SoftCard {
            ProfileForm(
                initialName = "",
                initialAge = null,
                initialPhoto = null,
                submitLabel = "Continue",
                onSubmit = { name, age, photo -> state.saveProfile(name, age, photo) }
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}