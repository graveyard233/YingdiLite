package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*

@Composable
internal fun PostBackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(AppIcon.ArrowBack.imageVector, stringResource(Res.string.community_back))
    }
}
