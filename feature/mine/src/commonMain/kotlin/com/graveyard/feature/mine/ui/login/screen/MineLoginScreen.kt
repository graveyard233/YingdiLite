package com.graveyard.feature.mine.ui.login.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.graveyard.core.designsystem.component.SwitcherOption
import com.graveyard.core.designsystem.component.TwoOptionSwitcher
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.feature.mine.model.LegalAgreement
import com.graveyard.feature.mine.viewmodel.LoginFieldError
import com.graveyard.feature.mine.viewmodel.LoginMethod
import com.graveyard.feature.mine.viewmodel.LoginRegion
import com.graveyard.feature.mine.viewmodel.LoginSubmitResult
import com.graveyard.feature.mine.viewmodel.MineLoginUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.mine.generated.resources.Res
import yingdilite.feature.mine.generated.resources.mine_login_account
import yingdilite.feature.mine.generated.resources.mine_login_account_method
import yingdilite.feature.mine.generated.resources.mine_login_account_placeholder
import yingdilite.feature.mine.generated.resources.mine_login_agreement_notice
import yingdilite.feature.mine.generated.resources.mine_login_back
import yingdilite.feature.mine.generated.resources.mine_login_description
import yingdilite.feature.mine.generated.resources.mine_login_help
import yingdilite.feature.mine.generated.resources.mine_login_password
import yingdilite.feature.mine.generated.resources.mine_login_password_placeholder
import yingdilite.feature.mine.generated.resources.mine_login_show_password
import yingdilite.feature.mine.generated.resources.mine_login_hide_password
import yingdilite.feature.mine.generated.resources.mine_login_phone
import yingdilite.feature.mine.generated.resources.mine_login_phone_method
import yingdilite.feature.mine.generated.resources.mine_login_phone_placeholder
import yingdilite.feature.mine.generated.resources.mine_login_region_label
import yingdilite.feature.mine.generated.resources.mine_login_select_region
import yingdilite.feature.mine.generated.resources.mine_login_title
import yingdilite.feature.mine.generated.resources.mine_login_welcome
import yingdilite.feature.mine.generated.resources.mine_login_submitting
import yingdilite.feature.mine.generated.resources.mine_login_restoring
import yingdilite.feature.mine.generated.resources.mine_login_phone_required
import yingdilite.feature.mine.generated.resources.mine_login_phone_digits
import yingdilite.feature.mine.generated.resources.mine_login_phone_length
import yingdilite.feature.mine.generated.resources.mine_login_phone_invalid
import yingdilite.feature.mine.generated.resources.mine_login_account_required
import yingdilite.feature.mine.generated.resources.mine_login_password_required
import yingdilite.feature.mine.generated.resources.mine_region_hong_kong
import yingdilite.feature.mine.generated.resources.mine_region_macao
import yingdilite.feature.mine.generated.resources.mine_region_mainland_china
import yingdilite.feature.mine.generated.resources.mine_region_taiwan

private val LoginRegion.title: StringResource
    get() = when (this) {
        LoginRegion.MainlandChina -> Res.string.mine_region_mainland_china
        LoginRegion.HongKong -> Res.string.mine_region_hong_kong
        LoginRegion.Macao -> Res.string.mine_region_macao
        LoginRegion.Taiwan -> Res.string.mine_region_taiwan
    }

@Composable
private fun loginFieldMessage(error: LoginFieldError, region: LoginRegion): String = when (error) {
    LoginFieldError.PhoneRequired -> stringResource(Res.string.mine_login_phone_required)
    LoginFieldError.PhoneDigits -> stringResource(Res.string.mine_login_phone_digits)
    LoginFieldError.PhoneLength -> stringResource(Res.string.mine_login_phone_length, requireNotNull(region.phoneDigits))
    LoginFieldError.PhoneInvalid -> stringResource(Res.string.mine_login_phone_invalid)
    LoginFieldError.AccountRequired -> stringResource(Res.string.mine_login_account_required)
    LoginFieldError.PasswordRequired -> stringResource(Res.string.mine_login_password_required)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MineLoginScreen(
    uiState: MineLoginUiState,
    onBack: () -> Unit,
    onOpenAgreement: (LegalAgreement) -> Unit,
    onMethodSelected: (LoginMethod) -> Unit,
    onRegionSelected: (LoginRegion) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onAccountChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmit: () -> LoginSubmitResult,
    modifier: Modifier = Modifier,
) {
    val method = uiState.method
    val region = uiState.region
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val identityFocusRequester = remember { FocusRequester() }
    val passwordFocusRequester = remember { FocusRequester() }
    var passwordVisible by remember { mutableStateOf(false) }
    val identityErrorMessage = uiState.identityError?.let { loginFieldMessage(it, region) }
    val passwordErrorMessage = uiState.passwordError?.let { loginFieldMessage(it, region) }

    fun submit() {
        when (onSubmit()) {
            LoginSubmitResult.Accepted -> {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
            LoginSubmitResult.IdentityInvalid -> identityFocusRequester.requestFocus()
            LoginSubmitResult.PasswordInvalid -> passwordFocusRequester.requestFocus()
            LoginSubmitResult.Unavailable -> Unit
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.mine_login_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = AppIcon.ArrowBack.imageVector,
                            contentDescription = stringResource(Res.string.mine_login_back),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.mine_login_welcome),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.mine_login_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TwoOptionSwitcher(
                    first = SwitcherOption(
                        LoginMethod.Phone,
                        stringResource(Res.string.mine_login_phone_method),
                        loginPhoneIcon,
                    ),
                    second = SwitcherOption(
                        LoginMethod.Account,
                        stringResource(Res.string.mine_login_account_method),
                        loginAccountIcon,
                    ),
                    selected = method,
                    onSelected = onMethodSelected,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.enabled,
                )

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (method == LoginMethod.Phone) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            LoginRegionSelector(
                                selectedRegion = region,
                                onRegionSelected = onRegionSelected,
                                enabled = uiState.enabled,
                            )
                            OutlinedTextField(
                                value = uiState.phone,
                                onValueChange = onPhoneChanged,
                                enabled = uiState.enabled,
                                isError = identityErrorMessage != null,
                                supportingText = if (identityErrorMessage != null) {
                                    { Text(identityErrorMessage) }
                                } else null,
                                modifier = Modifier.weight(1f).focusRequester(identityFocusRequester),
                                label = { Text(stringResource(Res.string.mine_login_phone)) },
                                placeholder = { Text(stringResource(Res.string.mine_login_phone_placeholder)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next,
                                ),
                                keyboardActions = KeyboardActions(onNext = { passwordFocusRequester.requestFocus() }),
                                shape = MaterialTheme.shapes.large,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = uiState.account,
                            onValueChange = onAccountChanged,
                            enabled = uiState.enabled,
                            isError = identityErrorMessage != null,
                            supportingText = if (identityErrorMessage != null) {
                                { Text(identityErrorMessage) }
                            } else null,
                            modifier = Modifier.fillMaxWidth().focusRequester(identityFocusRequester),
                            label = { Text(stringResource(Res.string.mine_login_account)) },
                            placeholder = { Text(stringResource(Res.string.mine_login_account_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text, imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(onNext = { passwordFocusRequester.requestFocus() }),
                            shape = MaterialTheme.shapes.large,
                        )
                    }

                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = onPasswordChanged,
                        enabled = uiState.enabled,
                        isError = passwordErrorMessage != null,
                        supportingText = if (passwordErrorMessage != null) {
                            { Text(passwordErrorMessage) }
                        } else null,
                        modifier = Modifier.fillMaxWidth().focusRequester(passwordFocusRequester),
                        label = { Text(stringResource(Res.string.mine_login_password)) },
                        placeholder = { Text(stringResource(Res.string.mine_login_password_placeholder)) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        trailingIcon = {
                            val (image, description) = if (passwordVisible) {
                                AppIcon.Visibility.imageVector to stringResource(Res.string.mine_login_hide_password)
                            } else {
                                AppIcon.VisibilityOff.imageVector to stringResource(Res.string.mine_login_show_password)
                            }
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                enabled = uiState.enabled,
                            ) {
                                Icon(
                                    imageVector = image,
                                    contentDescription = description,
                                )
                            }
                        },
                        shape = MaterialTheme.shapes.large,
                    )

                    Button(
                        onClick = ::submit,
                        enabled = uiState.enabled,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                    ) {
                        if (uiState.isSubmitting || uiState.isRestoring) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                        Text(
                            text = stringResource(
                                when {
                                    uiState.isSubmitting -> Res.string.mine_login_submitting
                                    uiState.isRestoring -> Res.string.mine_login_restoring
                                    else -> Res.string.mine_login_title
                                },
                            ),
                            modifier = Modifier.padding(start = if (uiState.isSubmitting || uiState.isRestoring) 8.dp else 0.dp),
                        )
                    }

                    TextButton(
                        onClick = {
                            // TODO: Open existing-account recovery guidance.
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(stringResource(Res.string.mine_login_help))
                    }
                }

                LoginAgreements(
                    onOpenAgreement = { agreement ->
                        focusManager.clearFocus()
                        onOpenAgreement(agreement)
                    },
                )
            }
        }
    }
}

@Composable
private fun LoginRegionSelector(
    selectedRegion: LoginRegion,
    onRegionSelected: (LoginRegion) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) {
        if (!enabled) expanded = false
    }
    val colors = MaterialTheme.colorScheme
    val highlighted = expanded || focused
    val regionName = stringResource(selectedRegion.title)
    val selectRegionDescription = stringResource(Res.string.mine_login_select_region)
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "Login region arrow",
    )

    Box(
        modifier = modifier
            .widthIn(min = 104.dp)
            .width(IntrinsicSize.Max)
            .padding(top = 8.dp),
    ) {
        OutlinedButton(
            onClick = { expanded = !expanded },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .onFocusChanged { focused = it.isFocused }
                .semantics {
                    contentDescription = selectRegionDescription
                    stateDescription = "$regionName ${selectedRegion.dialCode}"
                },
            contentPadding = PaddingValues(horizontal = 8.dp),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) colors.primary else colors.outline,
            ),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedRegion.dialCode,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                )
                Icon(
                    imageVector = AppIcon.ExpandMore.imageVector,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = arrowRotation },
                    tint = colors.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(Res.string.mine_login_region_label),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = (-8).dp)
                .background(colors.background)
                .padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (highlighted) colors.primary else colors.onSurfaceVariant,
        )
        DropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(232.dp),
            offset = DpOffset(x = 0.dp, y = 4.dp),
            shape = MaterialTheme.shapes.medium,
            containerColor = colors.surfaceContainer,
        ) {
            LoginRegion.entries.forEach { option ->
                val isSelected = option == selectedRegion
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = stringResource(option.title), modifier = Modifier.weight(1f))
                            Text(text = option.dialCode, color = colors.onSurfaceVariant)
                        }
                    },
                    onClick = {
                        expanded = false
                        if (!isSelected) onRegionSelected(option)
                    },
                    modifier = Modifier
                        .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
                        .semantics { selected = isSelected },
                    trailingIcon = {
                        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcon.Check.imageVector,
                                    contentDescription = null,
                                    tint = colors.primary,
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun LoginAgreements(onOpenAgreement: (LegalAgreement) -> Unit) {
    val agreements = LegalAgreement.entries.map { it to stringResource(it.title) }
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
        focusedStyle = SpanStyle(background = MaterialTheme.colorScheme.secondaryContainer),
        pressedStyle = SpanStyle(background = MaterialTheme.colorScheme.secondaryContainer),
    )
    val links = buildAnnotatedString {
        agreements.forEachIndexed { index, (agreement, title) ->
            if (index > 0) append(" · ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = agreement.name,
                    styles = linkStyles,
                    linkInteractionListener = { onOpenAgreement(agreement) },
                ),
            ) { append(title) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(Res.string.mine_login_agreement_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // Inline links wrap with the text, including long translated titles and large fonts.
        Text(
            text = links,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
            textAlign = TextAlign.Center,
        )
    }
}

// Local to this control; no changes to the shared icon registry are needed.
private val loginPhoneIcon = loginMethodIcon(
    name = "LoginPhone",
    path = "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2Z M11 18h2",
)

private val loginAccountIcon = loginMethodIcon(
    name = "LoginAccount",
    path = "M9 6H5a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-4 " +
        "M9 3h6v5H9Z M9 11a2 2 0 1 0 0 4 2 2 0 0 0 0-4Z M6 18a3 3 0 0 1 6 0 M15 12h3 M15 16h3",
)

private fun loginMethodIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(path),
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
