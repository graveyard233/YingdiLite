package com.graveyard.core.designsystem.component

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun platformReplyImagePicker(onImagesSelected: (List<ReplyLocalImage>) -> Unit): (Int) -> Unit {
    val context = LocalContext.current
    var limit by remember { mutableIntStateOf(3) }
    val onUrisSelected: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            val selected = uris.take(limit).mapNotNull { uri ->
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ReplyLocalImage(
                            bytes = stream.readBytes(),
                            mimeType = context.contentResolver.getType(uri) ?: "image/*",
                            sourceKey = uri.toString(),
                        )
                    }
                }.getOrNull()
            }
            onImagesSelected(selected)
        }
    }
    // These contracts fall back to ACTION_OPEN_DOCUMENT when no photo picker is available.
    val singleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        onUrisSelected(listOfNotNull(uri))
    }
    val multipleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3),
        onResult = onUrisSelected,
    )
    return remember(singleLauncher, multipleLauncher) {
        { remaining: Int ->
            if (remaining > 0) {
                limit = remaining
                val request = PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (remaining == 1) {
                    singleLauncher.launch(request.build())
                } else {
                    multipleLauncher.launch(request.setMaxItems(remaining).build())
                }
            }
        }
    }
}
