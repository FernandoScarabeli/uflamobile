package io.github.fernandoscarabeli.uflamobile.ui.login

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.fernandoscarabeli.uflamobile.R
import io.github.fernandoscarabeli.uflamobile.ui.components.AppButton
import io.github.fernandoscarabeli.uflamobile.ui.components.AppTextField
import io.github.fernandoscarabeli.uflamobile.ui.components.ButtonLook
import io.github.fernandoscarabeli.uflamobile.ui.components.Notice
import io.github.fernandoscarabeli.uflamobile.ui.components.NoticeKind
import io.github.fernandoscarabeli.uflamobile.ui.components.TextVisibility
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppMotion
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppTheme
import io.github.fernandoscarabeli.uflamobile.ui.theme.AppType

private const val SIG_URL = "https://sig.ufla.br/"
private const val DISABLED_ALPHA = 0.5f

/** Quanto da altura o desenho precisa cobrir pra nunca acabar antes do painel. */
private const val ART_MIN_SCREEN_FRACTION = 0.72f

private val LogoMinScreenHeight = 480.dp

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WhiteStatusBarIcons()
    LoginContent(state, viewModel.username, viewModel.password, viewModel::enter)
}

@Composable
fun LoginContent(state: LoginState, username: TextFieldState, password: TextFieldState, onEnter: () -> Unit) {
    var isPrivacyOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(AppTheme.colors.sign)) {
        CampusArt()
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(AppTheme.colors.background)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                )
                .animateContentSize(tween(AppMotion.TAB_MILLIS, easing = AppMotion.enter))
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LoginForm(state, username, password, onEnter, onHelp = { isPrivacyOpen = true })
        }
    }
    if (isPrivacyOpen) PrivacySheet(onDismiss = { isPrivacyOpen = false })
}

/** O desenho é igual no claro e no escuro, então as cores são fixas. */
@Composable
private fun CampusArt() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(
            painterResource(R.drawable.login_campus),
            contentDescription = null,
            Modifier.fillMaxWidth().height(maxOf(maxWidth * 700 / 412, maxHeight * ART_MIN_SCREEN_FRACTION)),
            contentScale = ContentScale.Crop
        )
        // Com o celular deitado, o painel cobriria metade das letras.
        if (maxHeight < LogoMinScreenHeight) return@BoxWithConstraints
        val appName = stringResource(R.string.app_name)
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                )
                .padding(start = 20.dp, top = 36.dp, end = 20.dp)
                .widthIn(max = 372.dp)
                .clearAndSetSemantics {
                    contentDescription = appName
                    heading()
                }
        ) {
            Image(painterResource(R.drawable.logo_ufla), null, Modifier.fillMaxWidth().aspectRatio(302 / 100f))
            // Faz parte do logo, então não cresce com a letra do sistema.
            val logoTextSize = with(LocalDensity.current) { 26.dp.toSp() }
            Text(
                "mobile",
                Modifier.padding(top = 10.dp),
                AppTheme.colors.onSign,
                style = AppType.titleLarge.copy(fontSize = logoTextSize)
            )
        }
    }
}

@Composable
private fun LoginForm(
    state: LoginState,
    username: TextFieldState,
    password: TextFieldState,
    onEnter: () -> Unit,
    onHelp: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val passwordFocus = remember { FocusRequester() }
    val canEnter = username.text.isNotBlank() && password.text.isNotEmpty()
    val enter = {
        if (canEnter) {
            focusManager.clearFocus()
            onEnter()
        }
    }

    if (state.isSessionExpired) {
        SessionExpired()
        // O usuário já vem preenchido, só falta a senha.
        LaunchedEffect(Unit) { passwordFocus.requestFocus() }
    }
    Box {
        AppTextField(
            state = username,
            label = stringResource(R.string.login_username),
            icon = R.drawable.ic_user,
            placeholder = stringResource(R.string.login_username_example),
            isEnabled = !state.isSigningIn,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            autofillType = ContentType.Username
        )
        HelpLink(onHelp, isEnabled = !state.isSigningIn, Modifier.align(Alignment.TopEnd))
    }
    PasswordField(
        state = password,
        errorMessage = stringResource(R.string.login_rejected).takeIf { state.problem == LoginProblem.REJECTED },
        isEnabled = !state.isSigningIn,
        onDone = enter,
        modifier = Modifier.focusRequester(passwordFocus)
    )
    AppButton(
        text = stringResource(if (state.isSigningIn) R.string.login_entering else R.string.login_enter),
        onClick = enter,
        modifier = Modifier.fillMaxWidth(),
        isEnabled = canEnter || state.isSigningIn,
        isLoading = state.isSigningIn
    )
    LoginProblemAction(state.problem, onRetry = enter)
}

@Composable
private fun LoginProblemAction(problem: LoginProblem?, onRetry: () -> Unit) {
    val message = when (problem) {
        null -> return

        LoginProblem.REJECTED -> {
            val uriHandler = LocalUriHandler.current
            AppButton(
                stringResource(R.string.open_sig),
                onClick = {
                    try {
                        uriHandler.openUri(SIG_URL)
                    } catch (_: IllegalArgumentException) {
                        // Celular sem navegador: não há onde abrir.
                    }
                },
                Modifier.fillMaxWidth(),
                look = ButtonLook.TEXT
            )
            return
        }

        LoginProblem.OFFLINE -> R.string.sig_offline

        LoginProblem.UNAVAILABLE -> R.string.sig_unavailable

        LoginProblem.NOT_SAVED -> R.string.login_not_saved
    }
    Notice(stringResource(message), stringResource(R.string.retry), onRetry, NoticeKind.PROBLEM)
}

@Composable
private fun PasswordField(
    state: TextFieldState,
    errorMessage: String?,
    isEnabled: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isShown by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { isShown = false }
    AppTextField(
        state = state,
        label = stringResource(R.string.login_password),
        icon = R.drawable.ic_lock,
        modifier = modifier,
        errorMessage = errorMessage,
        isEnabled = isEnabled,
        visibility = if (isShown) TextVisibility.SECRET_SHOWN else TextVisibility.SECRET_HIDDEN,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        onKeyboardAction = { onDone() },
        autofillType = ContentType.Password,
        trailing = {
            val description = if (isShown) R.string.login_hide_password else R.string.login_show_password
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(isEnabled, role = Role.Button) { isShown = !isShown },
                contentAlignment = Alignment.Center
            ) {
                val color = if (isShown) AppTheme.colors.accent else AppTheme.colors.secondaryText
                Icon(painterResource(R.drawable.ic_eye), stringResource(description), Modifier.size(22.dp), color)
            }
        }
    )
}

/** Fica na linha do rótulo "Usuário". A área de toque sobe pelo espaço vazio de cima. */
@Composable
private fun HelpLink(onClick: () -> Unit, isEnabled: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(y = (-28).dp)
            .alpha(if (isEnabled) 1f else DISABLED_ALPHA)
            .clip(RoundedCornerShape(8.dp))
            .clickable(isEnabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(start = 12.dp, top = 28.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(stringResource(R.string.login_help), color = AppTheme.colors.accent, style = AppType.labelStrong)
    }
}

@Composable
private fun SessionExpired() {
    val colors = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.warningBackground, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_alert), null, Modifier.size(20.dp), colors.warning)
        Text(
            stringResource(R.string.session_expired),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(top = 2.dp),
            colors.warning,
            style = AppType.labelStrong
        )
    }
}

/** O topo do desenho é verde-escuro nos dois temas. */
@Composable
private fun WhiteStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val wasDark = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = wasDark }
    }
}
