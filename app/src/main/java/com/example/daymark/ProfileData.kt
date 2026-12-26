package com.example.daymark

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

data class Profile(
    val name: String,
    val age: Int?,
    val photoPath: String?
)

private const val MAX_PHOTO_SIZE = 512

/** Shrinks the chosen picture and saves a private copy inside the app. Returns its path. */
fun savePhoto(context: Context, uri: Uri): String? {
    return try {
        val bitmap = decodePhoto(context, uri) ?: return null
        val file = File(context.filesDir, "profile_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
        file.absolutePath
    } catch (e: Exception) {
        null
    }
}

fun deletePhotoFile(path: String) {
    try {
        File(path).delete()
    } catch (e: Exception) {
        // nothing to do
    }
}

private fun decodePhoto(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver

    // 1) read only the size, so huge photos don't use too much memory
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > MAX_PHOTO_SIZE * 2 ||
        bounds.outHeight / sample > MAX_PHOTO_SIZE * 2
    ) {
        sample *= 2
    }

    // 2) decode a smaller version
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    } ?: return null

    // 3) fix sideways photos
    val orientation = try {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (e: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }
    val rotation = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    // 4) shrink to the final size
    val scale = MAX_PHOTO_SIZE.toFloat() / maxOf(decoded.width, decoded.height)
    val matrix = Matrix()
    if (scale < 1f) matrix.postScale(scale, scale)
    if (rotation != 0f) matrix.postRotate(rotation)
    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}

@Composable
fun rememberPhoto(path: String?): ImageBitmap? {
    return remember(path) {
        path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() }
    }
}