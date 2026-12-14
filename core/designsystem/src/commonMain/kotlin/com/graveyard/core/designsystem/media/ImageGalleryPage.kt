package com.graveyard.core.designsystem.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.core.designsystem.icons.AppIcon
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.image_gallery_close
import yingdilite.core.designsystem.generated.resources.image_gallery_download
import yingdilite.core.designsystem.generated.resources.image_gallery_load_failed
import yingdilite.core.designsystem.generated.resources.image_gallery_loading_original
import yingdilite.core.designsystem.generated.resources.image_gallery_retry_original
import yingdilite.core.designsystem.generated.resources.image_gallery_view_original

/** Double tap cycles through these zoom steps, in order. */
private val DOUBLE_TAP_SCALES = listOf(2f, 4f)

/**
 * Translucent black behind every gallery control and every indicator drawn on the scrim.
 *
 * Fixed rather than themed because the gallery overlays arbitrary image content and must read the
 * same in light and dark themes.
 */
private val ChromeBackground = Color.Black.copy(alpha = 0.48f)

/** Content color on [ChromeBackground]. */
private val ChromeContent = Color.White

private enum class ImageLoadStatus { Loading, Loaded, Failed }

private class OriginalImageRequest(val url: String) {
    var status by mutableStateOf(ImageLoadStatus.Loading)
}

/**
 * Full-screen gallery for a set of article images.
 *
 * The caller presents the overlay and can supply [resolveOriginalUrl] for images with an original.
 * [onDownload] receives the gallery URL for the current page.
 *
 * The chrome is immersive: tapping shows or hides it, double tapping hides it, and while it is
 * hidden the system bars hide with it. At the resting zoom level, a vertical start enables free
 * two-dimensional dragging to dismiss the image in either vertical direction.
 */
@Composable
fun ImageGalleryPage(
    urls: List<String>,
    initialIndex: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onDownload: (String) -> Unit = {},
    resolveOriginalUrl: (String) -> String? = { null },
) {
    if (urls.isEmpty()) return
    MediaSystemBars()
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(urls.indices),
        pageCount = { urls.size },
    )
    var chromeVisible by rememberSaveable { mutableStateOf(true) }
    // A SideEffect keeps the very first frame in sync; a LaunchedEffect would flash the bars.
    MediaSystemBarsVisibility(hidden = !chromeVisible)
    val currentPage = pagerState.currentPage
    val currentUrl by rememberUpdatedState(urls[currentPage])
    val originalRequests = remember(urls) { mutableStateMapOf<Int, OriginalImageRequest>() }
    val originalUrl = remember(currentUrl, resolveOriginalUrl) {
        resolveOriginalUrl(currentUrl)?.takeUnless { it == currentUrl }
    }
    val originalStatus = originalRequests[currentPage]?.status
    val download by rememberUpdatedState(onDownload)
    val close by rememberUpdatedState(onClose)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissState = remember(scope, density) {
        ImageGalleryDismissState(scope, density, onClose = { close() })
    }
    DisposableEffect(dismissState, currentPage) {
        onDispose { dismissState.reset() }
    }
    DisposableEffect(originalRequests, currentPage) {
        onDispose {
            if (originalRequests[currentPage]?.status == ImageLoadStatus.Loading) {
                originalRequests.remove(currentPage)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged(dismissState::updateViewport)
            .guardImageGalleryInput(dismissState),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - dismissState.progress }
                .background(MaterialTheme.colorScheme.scrim),
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = dismissState.isIdle,
        ) { page ->
            // Leaving the current page removes an in-flight AsyncImage and cancels its Coil request.
            val originalRequest = originalRequests[page]?.takeIf {
                it.status == ImageLoadStatus.Loaded ||
                    (it.status == ImageLoadStatus.Loading && page == pagerState.currentPage)
            }
            ZoomableImage(
                url = urls[page],
                originalRequest = originalRequest,
                onOriginalResult = { request, status ->
                    if (originalRequests[page] === request &&
                        (request.status == ImageLoadStatus.Loaded || page == pagerState.currentPage)
                    ) {
                        request.status = status
                        true
                    } else {
                        false
                    }
                },
                onTap = { chromeVisible = !chromeVisible },
                // Hiding regardless of the zoom direction keeps the chrome out of the way.
                onDoubleTap = { chromeVisible = false },
                dismissState = dismissState,
                canStartDismiss = { page == pagerState.currentPage && !pagerState.isScrollInProgress },
            )
        }
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = dismissState.chromeAlpha }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Equal spacers center the position indicator in the row, not between the icons.
                Spacer(Modifier.weight(1f))
                // A single image needs no position indicator.
                if (urls.size > 1) {
                    Surface(shape = CircleShape, color = ChromeBackground) {
                        Text(
                            text = "${currentPage + 1} / ${urls.size}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = ChromeContent,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                GalleryChromeButton(
                    icon = AppIcon.Close,
                    contentDescription = stringResource(Res.string.image_gallery_close),
                    onClick = dismissState::close,
                    enabled = dismissState.isIdle,
                )
            }
        }
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = dismissState.chromeAlpha }
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (originalUrl != null && originalStatus != ImageLoadStatus.Loaded) {
                    val label = when (originalStatus) {
                        ImageLoadStatus.Loading -> Res.string.image_gallery_loading_original
                        ImageLoadStatus.Failed -> Res.string.image_gallery_retry_original
                        else -> Res.string.image_gallery_view_original
                    }
                    Button(
                        onClick = {
                            val request = originalRequests[currentPage]
                            if (dismissState.isIdle && chromeVisible && pagerState.currentPage == currentPage &&
                                !pagerState.isScrollInProgress &&
                                (request == null || request.status == ImageLoadStatus.Failed)
                            ) {
                                originalRequests[currentPage] = OriginalImageRequest(originalUrl)
                            }
                        },
                        enabled = dismissState.isIdle && chromeVisible && !pagerState.isScrollInProgress &&
                            originalStatus != ImageLoadStatus.Loading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChromeBackground,
                            contentColor = ChromeContent,
                            disabledContainerColor = ChromeBackground,
                            disabledContentColor = ChromeContent.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(stringResource(label))
                    }
                }
                GalleryChromeButton(
                    icon = AppIcon.Download,
                    contentDescription = stringResource(Res.string.image_gallery_download),
                    onClick = { if (dismissState.isIdle) download(currentUrl) },
                    enabled = dismissState.isIdle,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

/** Circular icon button on [ChromeBackground], legible over any image. */
@Composable
private fun GalleryChromeButton(
    icon: AppIcon,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = CircleShape, color = ChromeBackground) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(icon.imageVector, contentDescription, tint = ChromeContent)
        }
    }
}

@Composable
private fun ZoomableImage(
    url: String,
    originalRequest: OriginalImageRequest?,
    onOriginalResult: (OriginalImageRequest, ImageLoadStatus) -> Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    dismissState: ImageGalleryDismissState,
    canStartDismiss: () -> Boolean,
) {
    val zoomState = rememberZoomState()
    val tap by rememberUpdatedState(onTap)
    val doubleTap by rememberUpdatedState(onDoubleTap)
    val canStart by rememberUpdatedState(canStartDismiss)
    var previewStatus by remember(url) { mutableStateOf(ImageLoadStatus.Loading) }
    var originalReady by remember(originalRequest) { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .imageGalleryDismissGestures(zoomState, dismissState, canStart = { canStart() }),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = dismissState.offset.x
                    translationY = dismissState.offset.y
                    val scale = 1f - 0.15f * dismissState.progress
                    scaleX = scale
                    scaleY = scale
                    alpha = dismissState.imageAlpha
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!originalReady) {
                when (previewStatus) {
                    ImageLoadStatus.Loading -> CircularProgressIndicator(color = ChromeContent)
                    ImageLoadStatus.Failed -> Text(
                        text = stringResource(Res.string.image_gallery_load_failed),
                        color = ChromeContent,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    ImageLoadStatus.Loaded -> Unit
                }
            }
            // Both requests share a single transform so a successful upgrade keeps the viewport in place.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zoomable(
                        zoomState = zoomState,
                        zoomEnabled = dismissState.isIdle,
                        onTap = { if (dismissState.isIdle) tap() },
                        onDoubleTap = { position ->
                            if (dismissState.isIdle) {
                                doubleTap()
                                val target = DOUBLE_TAP_SCALES.firstOrNull { zoomState.scale < it - 0.01f }
                                zoomState.changeScale(target ?: 1f, position)
                            }
                        },
                    ),
            ) {
                if (!originalReady && previewStatus != ImageLoadStatus.Failed) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        onLoading = { previewStatus = ImageLoadStatus.Loading },
                        onSuccess = {
                            if (!originalReady) zoomState.setContentSize(it.painter.intrinsicSize)
                            previewStatus = ImageLoadStatus.Loaded
                        },
                        onError = { previewStatus = ImageLoadStatus.Failed },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (originalRequest != null) {
                    key(originalRequest) {
                        AsyncImage(
                            model = originalRequest.url,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alpha = if (originalReady) 1f else 0f,
                            onSuccess = {
                                if (onOriginalResult(originalRequest, ImageLoadStatus.Loaded)) {
                                    zoomState.setContentSize(it.painter.intrinsicSize)
                                    originalReady = true
                                }
                            },
                            onError = {
                                originalReady = false
                                onOriginalResult(originalRequest, ImageLoadStatus.Failed)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
