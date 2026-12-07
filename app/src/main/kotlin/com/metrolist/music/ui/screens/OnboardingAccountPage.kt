package com.metrolist.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.IrideFolioSecondaryButton
import com.metrolist.music.ui.component.IrideFolioTertiaryButton
import com.metrolist.music.ui.component.irideFolioPanelBorder
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class AccountService { SPOTIFY, YOUTUBE_MUSIC }

internal const val ACCOUNT_SIGN_IN_ROUTE = "settings/my_account/sign_in"

private enum class AccountPanel { Choices, Spotify, YouTube }

@Composable
internal fun OnboardingAccountPage(
    onContinue: (Boolean) -> Unit,
    enabled: Boolean,
    saveFailed: Boolean,
    modifier: Modifier = Modifier,
) {
    val sync = LocalSyncUtils.current
    val spotify by sync.accountFavorites.status.collectAsStateWithLifecycle()
    val cookie by rememberPreference(InnerTubeCookieKey, "")
    val youtubeConnected = cookie.split(';').any { it.trimStart().startsWith("SAPISID=") }
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf(AccountPanel.Choices) }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeLength by remember { mutableIntStateOf(0) }
    var codeRequest by remember { mutableStateOf<CompletableDeferred<String>?>(null) }
    var login by remember { mutableStateOf<Job?>(null) }
    var loginFailed by remember { mutableStateOf(false) }
    var youtubeAttempt by remember { mutableIntStateOf(0) }
    val needsCode = codeRequest != null
    val spotifyBusy = login != null && !needsCode

    fun cancel() {
        login?.cancel()
        login = null
        codeRequest?.cancel()
        codeRequest = null
        code = ""
        loginFailed = false
        panel = AccountPanel.Choices
    }

    fun signInSpotify() {
        if (login != null) return
        loginFailed = false
        login = scope.launch {
            try {
                sync.accountFavorites.signIn(email.trim()) { length ->
                    withContext(Dispatchers.Main.immediate) {
                        val challenge = CompletableDeferred<String>()
                        code = ""
                        codeLength = length
                        codeRequest = challenge
                        try {
                            challenge.await()
                        } finally {
                            if (codeRequest === challenge) codeRequest = null
                            code = ""
                        }
                    }
                }
                email = ""
                panel = AccountPanel.Choices
                sync.refreshSpotifyFavorites()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                loginFailed = true
            } finally {
                login = null
            }
        }
    }

    LaunchedEffect(Unit) {
        sync.accountFavorites.restoreSpotifySignIn()
        sync.refreshSpotifyFavorites(force = false)
        if (youtubeConnected) sync.primeYouTubeLibrary()
    }
    BackHandler(enabled = panel != AccountPanel.Choices) { cancel() }

    val pageModifier = Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .then(modifier)
    if (panel == AccountPanel.YouTube) {
        Box(pageModifier, contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxHeight()
                    .imePadding().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.onboarding_sign_in_youtube_music), style = iridePageTitleTextStyle())
                key(youtubeAttempt) {
                    YouTubeLoginPanel(
                        Modifier.fillMaxWidth().weight(1f),
                        onSignedIn = {
                            panel = AccountPanel.Choices
                            sync.primeYouTubeLibrary()
                        },
                        onFailure = { loginFailed = true },
                    )
                }
                if (loginFailed) {
                    Text(stringResource(R.string.onboarding_youtube_sign_in_error), color = MaterialTheme.colorScheme.textSecondary)
                    ExperienceButton(stringResource(R.string.onboarding_retry_youtube_music), {
                        loginFailed = false
                        youtubeAttempt++
                    }, secondary = true)
                }
                IrideFolioTertiaryButton(stringResource(R.string.onboarding_accounts_cancel), ::cancel)
            }
        }
        return
    }

    Box(pageModifier.imePadding()) {
        if (panel == AccountPanel.Choices) {
        ExperiencePage(
            title = stringResource(R.string.onboarding_accounts_title),
            illustration = { NavigationMotionIllustration(NavigationDemo.Account) },
            applyInsets = false,
            actions = {
                Column(
                    Modifier.fillMaxWidth().then(if (reducedMotion) Modifier else Modifier.animateContentSize()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AccountServiceButton("Spotify", spotify.connected, enabled) {
                        if (spotify.connected) sync.refreshSpotifyFavorites(force = false)
                        else panel = AccountPanel.Spotify
                    }
                    AccountServiceButton("YouTube Music", youtubeConnected, enabled) {
                        if (youtubeConnected) sync.primeYouTubeLibrary()
                        else panel = AccountPanel.YouTube
                    }
                    ExperienceButton(
                        stringResource(if (spotify.connected || youtubeConnected) R.string.onboarding_accounts_continue
                            else R.string.onboarding_continue_without_account),
                        { onContinue(spotify.connected || youtubeConnected) }, enabled = enabled,
                    )
                    if (saveFailed) {
                        Text(stringResource(R.string.experience_save_failed), color = MaterialTheme.colorScheme.textSecondary)
                    }
                }
            },
        )
        } else {
            val canSubmit = if (needsCode) code.length == codeLength
                else !spotifyBusy && android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
            val submit = {
                if (canSubmit) {
                    if (needsCode) {
                        codeRequest?.complete(code)
                        codeRequest = null
                    } else signInSpotify()
                }
            }
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.onboarding_sign_in_spotify), style = iridePageTitleTextStyle())
                Text(stringResource(R.string.spotify_import_desc), color = MaterialTheme.colorScheme.textSecondary)
                if (needsCode) {
                    Text(stringResource(R.string.onboarding_spotify_code_sent, email),
                        color = MaterialTheme.colorScheme.textSecondary,
                        style = MaterialTheme.typography.bodyMedium)
                    AccountField(code, { code = it.filter { char -> char in '0'..'9' }.take(codeLength) },
                        stringResource(R.string.onboarding_spotify_code), KeyboardType.Number, true, submit)
                } else {
                    AccountField(email, { email = it }, stringResource(R.string.onboarding_spotify_email),
                        KeyboardType.Email, !spotifyBusy, submit)
                }
                if (loginFailed) {
                    Text(stringResource(R.string.onboarding_spotify_sign_in_error),
                        color = MaterialTheme.colorScheme.textSecondary,
                        style = MaterialTheme.typography.bodyMedium)
                }
                ExperienceButton(
                    stringResource(if (needsCode) R.string.onboarding_spotify_verify_code else R.string.onboarding_spotify_send_code),
                    submit, secondary = true, enabled = canSubmit,
                )
                IrideFolioTertiaryButton(stringResource(R.string.onboarding_accounts_cancel), ::cancel)
            }
        }
    }
}

@Composable
internal fun AccountServiceButton(
    name: String,
    connected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit,
) {
    val green = Color(0xFF399B67)
    IrideFolioSecondaryButton(onClick, modifier, enabled) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (connected) {
                val description = stringResource(R.string.onboarding_accounts_connected)
                Box(
                    Modifier.align(Alignment.CenterStart).size(22.dp)
                        .background(green.copy(alpha = 0.12f), CircleShape).border(1.dp, green, CircleShape)
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.check), null, Modifier.size(14.dp), tint = green)
                }
            }
            Text(name, color = MaterialTheme.colorScheme.textPrimary)
        }
    }
}

@Composable
private fun AccountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    enabled: Boolean,
    submit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        enabled = enabled,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.textPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        decorationBox = { field ->
            Box(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
                    .background(colors.surface, IrideFolio.ControlsShape)
                    .irideFolioPanelBorder(IrideFolio.ControlsShape).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(label, style = style.copy(color = colors.textSecondary))
                field()
            }
        },
    )
}
