package com.graveyard.core.designsystem.component

import androidx.compose.runtime.Composable

@Composable
expect fun platformReplyImagePicker(onImagesSelected: (List<ReplyLocalImage>) -> Unit): (Int) -> Unit
