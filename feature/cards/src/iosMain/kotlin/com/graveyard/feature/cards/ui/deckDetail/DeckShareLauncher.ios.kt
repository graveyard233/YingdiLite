@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.graveyard.feature.cards.ui.deckDetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@Composable
internal actual fun rememberDeckShareLauncher(): (title: String, url: String) -> Boolean {
    val presenter = LocalUIViewController.current
    return remember(presenter) {
        launch@{ title, url ->
            val view = presenter.view
            if (view.window == null || presenter.presentedViewController != null) return@launch false
            val link = NSURL.URLWithString(url) ?: return@launch false
            val controller = UIActivityViewController(listOf(title, link), applicationActivities = null)
            controller.popoverPresentationController?.apply {
                sourceView = view
                sourceRect = view.bounds
            }
            presenter.presentViewController(controller, animated = true, completion = null)
            true
        }
    }
}
