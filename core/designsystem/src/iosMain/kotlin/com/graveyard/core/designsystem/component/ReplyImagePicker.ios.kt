@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.graveyard.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSUUID
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIPresentationController
import platform.UIKit.UIViewController
import platform.UIKit.presentationController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.conformsToType
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume

@Composable
actual fun platformReplyImagePicker(onImagesSelected: (List<ReplyLocalImage>) -> Unit): (Int) -> Unit {
    val viewController = LocalUIViewController.current
    val scope = rememberCoroutineScope()
    val currentOnImagesSelected = rememberUpdatedState(onImagesSelected)
    // The native picker holds its delegate weakly; retain it across recompositions.
    val picker = remember(viewController, scope) {
        IosReplyImagePicker(viewController, scope) { images ->
            currentOnImagesSelected.value(images)
        }
    }
    DisposableEffect(picker) {
        onDispose { picker.dispose() }
    }
    return remember(picker) { { remaining: Int -> picker.launch(remaining) } }
}

private class IosReplyImagePicker(
    private val viewController: UIViewController,
    private val scope: CoroutineScope,
    private val onImagesSelected: (List<ReplyLocalImage>) -> Unit,
) : NSObject(), PHPickerViewControllerDelegateProtocol, UIAdaptivePresentationControllerDelegateProtocol {
    private var activePicker: PHPickerViewController? = null
    private var limit = 0

    fun launch(remaining: Int) {
        if (remaining <= 0 || activePicker != null) return
        limit = remaining
        val configuration = PHPickerConfiguration().apply {
            filter = PHPickerFilter.imagesFilter
            selectionLimit = remaining.toLong()
        }
        val picker = PHPickerViewController(configuration).apply {
            delegate = this@IosReplyImagePicker
        }
        activePicker = picker
        viewController.presentViewController(picker, animated = true, completion = null)
        picker.presentationController?.delegate = this
    }

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        if (picker != activePicker) return
        val results = didFinishPicking.filterIsInstance<PHPickerResult>().take(limit)
        dispose()
        if (results.isEmpty()) return
        scope.launch {
            // Load in result order and deliver the batch on the Compose main scope.
            val images = results.mapNotNull { it.loadReplyLocalImage() }
            if (images.isNotEmpty()) onImagesSelected(images)
        }
    }

    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        if (presentationController.presentedViewController == activePicker) {
            activePicker = null
        }
    }

    fun dispose() {
        val picker = activePicker ?: return
        activePicker = null
        picker.delegate = null
        picker.presentationController?.delegate = null
        picker.dismissViewControllerAnimated(true, completion = null)
    }
}

private suspend fun PHPickerResult.loadReplyLocalImage(): ReplyLocalImage? {
    val provider = itemProvider
    val imageType = provider.registeredTypeIdentifiers
        .filterIsInstance<String>()
        .firstNotNullOfOrNull { identifier ->
            UTType.typeWithIdentifier(identifier)?.takeIf { it.conformsToType(UTTypeImage) }
        } ?: return null
    val mimeType = imageType.preferredMIMEType ?: "image/*"
    val sourceKey = NSUUID().UUIDString
    return suspendCancellableCoroutine { continuation ->
        val progress = provider.loadDataRepresentationForTypeIdentifier(imageType.identifier) { data, error ->
            if (!continuation.isActive) return@loadDataRepresentationForTypeIdentifier
            val image = if (error == null && data != null && data.length > 0uL) {
                ReplyLocalImage(
                    bytes = data.toByteArray(),
                    mimeType = mimeType,
                    sourceKey = sourceKey,
                )
            } else {
                null
            }
            continuation.resume(image)
        }
        continuation.invokeOnCancellation { progress.cancel() }
    }
}

private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).also { result ->
    if (result.isNotEmpty()) {
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
    }
}
