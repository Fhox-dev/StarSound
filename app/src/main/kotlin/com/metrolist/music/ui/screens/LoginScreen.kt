/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AccountChannelHandleKey
import com.metrolist.music.constants.AccountEmailKey
import com.metrolist.music.constants.AccountNameKey
import com.metrolist.music.constants.DataSyncIdKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.MainTopGradientKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.constants.VisitorDataKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.IrideFolioWebView
import com.metrolist.music.ui.component.IrideFolioBrowserSurface
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageHeaderLayout
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONTokener
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(navController: NavController) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata by
        remember(playerConnection) {
                playerConnection?.mediaMetadata ?: MutableStateFlow<MediaMetadata?>(null)
            }
            .collectAsStateWithLifecycle()
    val mainTopGradient by rememberPreference(MainTopGradientKey, defaultValue = true)
    val playerBackgroundStyle by
        rememberEnumPreference(
            PlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT,
        )
    val pageScrollState = rememberScrollState()
    val browserHeight = (LocalConfiguration.current.screenHeightDp * 0.46f).dp.coerceIn(300.dp, 440.dp)
    IridePageHeaderLayout(
        title = stringResource(R.string.sync_youtube_account),
        scrollState = pageScrollState,
        scrollOffset = { pageScrollState.value },
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (mainTopGradient) {
            TopScreenGradientBackground(
                mediaMetadata = mediaMetadata,
                playerBackground = playerBackgroundStyle,
            )
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        }
        YouTubeLoginPanel(
            modifier = Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ).padding(horizontal = 20.dp, vertical = 16.dp).fillMaxWidth(0.88f).height(browserHeight),
            onSignedIn = {
                val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                if (intent != null) {
                    context.startActivity(intent)
                    Runtime.getRuntime().exit(0)
                }
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubeLoginPanel(
    modifier: Modifier,
    onSignedIn: () -> Unit,
    onFailure: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val completed by androidx.compose.runtime.rememberUpdatedState(onSignedIn)
    val failed by androidx.compose.runtime.rememberUpdatedState(onFailure)
    var browser by remember { mutableStateOf<WebView?>(null) }
    var pageLoading by remember { mutableStateOf(true) }
    var validating by remember { mutableStateOf(false) }

    IrideFolioBrowserSurface(modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { webViewContext ->
                IrideFolioWebView(webViewContext, forwardUnconsumedScrollToParent = false).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            pageLoading = true
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            pageLoading = false
                            val uri = url?.let(Uri::parse)
                            if (uri?.scheme != "https" || uri.host != "music.youtube.com" || validating) return
                            val cookie = CookieManager.getInstance().getCookie(url).orEmpty()
                            if (cookie.split(';').none { it.trimStart().startsWith("SAPISID=") }) return
                            validating = true
                            view.evaluateJavascript(
                                "JSON.stringify([window.yt?.config_?.VISITOR_DATA || '', window.yt?.config_?.DATASYNC_ID || ''])",
                            ) { raw ->
                                val info = runCatching { org.json.JSONArray(JSONTokener(raw).nextValue() as String) }.getOrNull()
                                val visitor = info?.optString(0).orEmpty()
                                val syncId = info?.optString(1).orEmpty().substringBefore("||")
                                scope.launch {
                                    val previousCookie = YouTube.cookie
                                    val previousVisitor = YouTube.visitorData
                                    val previousSyncId = YouTube.dataSyncId
                                    var saved = false
                                    try {
                                        YouTube.cookie = cookie
                                        YouTube.visitorData = visitor
                                        YouTube.dataSyncId = syncId
                                        val account = YouTube.accountInfo().getOrThrow()
                                        context.dataStore.edit {
                                            it[InnerTubeCookieKey] = cookie
                                            it[VisitorDataKey] = visitor
                                            it[DataSyncIdKey] = syncId
                                            it[AccountNameKey] = account.name
                                            it[AccountEmailKey] = account.email.orEmpty()
                                            it[AccountChannelHandleKey] = account.channelHandle.orEmpty()
                                        }
                                        saved = true
                                        completed()
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        failed()
                                    } finally {
                                        if (!saved) {
                                            YouTube.cookie = previousCookie
                                            YouTube.visitorData = previousVisitor
                                            YouTube.dataSyncId = previousSyncId
                                            validating = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                    browser = this
                    loadUrl("https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com")
                }
            },
            onRelease = { view ->
                view.stopLoading()
                view.destroy()
            },
        )
        if (pageLoading || validating) {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
    }

    BackHandler(enabled = browser?.canGoBack() == true && !validating) {
        browser?.goBack()
    }
}
