package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.ui.component.LibrarySearchEmptyPlaceholder
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import com.metrolist.music.constants.AccountCustomPhotoPathKey
import com.metrolist.music.constants.AccountNameKey
import com.metrolist.music.constants.AccountPhotoUrlKey
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.AlbumTopGradientKey
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.db.entities.isCustomPlaylistImage
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.ui.component.AlbumCoverBackground
import com.metrolist.music.ui.component.collectionStatBadge
import com.metrolist.music.ui.component.AlbumTitle
import com.metrolist.music.ui.component.AlbumTitleGap
import com.metrolist.music.ui.component.CreatePlaylistDialog
import com.metrolist.music.ui.component.CreatorAvatarFrame
import com.metrolist.music.ui.component.CreatorAvatarNameGap
import com.metrolist.music.ui.component.CreatorNameTextColor
import com.metrolist.music.ui.component.creatorNameTextStyle
import com.metrolist.music.ui.component.EditableCollectionTitle
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.IrideArtworkSurface
import com.metrolist.music.ui.component.IrideCollectionPageLayout
import com.metrolist.music.ui.component.StarSoundFolioCollectionSearchBox
import com.metrolist.music.ui.component.StarSoundFolioCompactControls
import com.metrolist.music.ui.component.StarSoundFolioMenuAction
import com.metrolist.music.ui.component.IridePlaylistControlPanel
import com.metrolist.music.ui.component.LocalPerformance
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.component.albumCoverSize
import com.metrolist.music.ui.component.albumStats
import com.metrolist.music.ui.component.chartArtworkResource
import com.metrolist.music.ui.component.detailCoverEntrance
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.playlistCoverPatterns
import com.metrolist.music.ui.component.rememberCollectionBackdrop
import com.metrolist.music.ui.component.rememberCoverScroll
import com.metrolist.music.ui.component.rememberPlaylistCustomCover
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.playlistCoverId
import com.metrolist.music.utils.rememberPreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistDetailLayout(
    title: String,
    playlistId: String?,
    search: PlaylistSearch,
    state: LazyListState,
    artworkUrl: String? = null,
    thumbnails: List<String> = emptyList(),
    navigationIcon: (@Composable () -> Unit)? = null,
    menuSections: List<List<StarSoundFolioMenuAction>> = emptyList(),
    actions: @Composable RowScope.() -> Unit = {},
    topBarContent: (@Composable () -> Unit)? = null,
    showTopBar: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val enabled by rememberPreference(AlbumTopGradientKey, defaultValue = true)
    val custom = rememberPlaylistCustomCover(playlistId)
    val models = remember(enabled, custom, playlistId, artworkUrl, thumbnails) {
        val chart = playlistId?.let(ChartPlaylistIdentity::market)
        when {
            !enabled -> emptyList()
            custom != null -> listOf(custom)
            chart != null && !isCustomPlaylistImage(artworkUrl) -> listOf(chartArtworkResource(chart.code))
            !artworkUrl.isNullOrBlank() -> listOf(artworkUrl)
            thumbnails.isNotEmpty() -> {
                val tiles = thumbnails.take(4)
                if (tiles.size == 2) listOf(tiles[0], tiles[1], tiles[1], tiles[0]) else tiles
            }
            playlistId != null -> {
                val index = (playlistCoverId(playlistId).hashCode() and Int.MAX_VALUE) % playlistCoverPatterns.size
                listOf(playlistCoverPatterns[index])
            }
            else -> emptyList()
        }
    }
    val backdrop = rememberCollectionBackdrop(models)
    val surface = if (enabled) backdrop?.surface ?: Color(0xFF202020) else Color.Black
    val reduced = rememberReducedMotion() || LocalPerformance.current.animations
    val coverSize = albumCoverSize()
    val searching = search.active
    val dismissOnSwipe by rememberUpdatedState(searching && WindowInsets.isImeVisible)
    val closeSearch by rememberUpdatedState(search.close)
    val searchGesture = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!dismissOnSwipe) return@awaitEachGesture
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                if (!change.pressed || change.id != down.id) break
                val delta = change.position - down.position
                if (kotlin.math.abs(delta.x) > viewConfiguration.touchSlop && kotlin.math.abs(delta.x) > -delta.y) break
                if (delta.y > viewConfiguration.touchSlop) break
                if (-delta.y >= 28.dp.toPx()) {
                    change.consume()
                    closeSearch()
                    break
                }
            }
        }
    }
    val coverScroll = rememberCoverScroll(state, coverSize, reduced, searching)
    LaunchedEffect(searching, search.query.text) {
        if (searching && (state.firstVisibleItemIndex != 0 || state.firstVisibleItemScrollOffset != 0)) {
            if (reduced || search.query.text.isNotEmpty()) state.scrollToItem(0)
            else state.animateScrollToItem(0)
        }
    }
    IrideArtworkSurface(backgroundColor = surface, contentColor = Color.White, lowPerformanceSurfaceColor = surface) {
        IrideCollectionPageLayout(
            title = title,
            state = state,
            listModifier = searchGesture,
            showTopBar = showTopBar && !searching,
            showPageTitle = false,
            bottomPadding = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding(),
            topScrimColor = surface,
            lowPerformancePanelColor = surface,
            backgroundFrostUsesStableBlur = true,
            background = {
                if (backdrop != null) AlbumCoverBackground(backdrop, surface, coverScroll, reduced)
            },
            navigationIcon = navigationIcon,
            actions = actions,
            menuSections = if (searching) emptyList() else menuSections,
            topBarContent = if (searching) null else topBarContent,
            overlay = overlay,
            content = content,
        )
    }
}

@Composable
private fun StarSoundCreator(personal: Boolean) {
    val user = if (personal) rememberPreference(AccountNameKey, "").value.ifBlank {
        stringResource(R.string.playlist_creator_you)
    } else ""
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (personal) {
            Text(stringResource(R.string.playlist_made_by), style = creatorNameTextStyle(), color = CreatorNameTextColor)
            Spacer(Modifier.width(CreatorAvatarNameGap))
        }
        Box(Modifier.width(if (personal) 27.dp else 16.dp)) {
            if (personal) {
                val path = rememberPreference(AccountCustomPhotoPathKey, "").value
                val remote = rememberPreference(AccountPhotoUrlKey, "").value
                val photo = remember(path, remote) { java.io.File(path).takeIf { it.isFile } ?: remote.ifBlank { null } }
                CreatorAvatarFrame(Modifier.offset(x = 11.dp)) {
                    if (photo == null) Icon(
                        painterResource(R.drawable.person),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.size(9.dp),
                    )
                    else coil3.compose.AsyncImage(
                        model = photo, contentDescription = user, modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                }
            }
            CreatorAvatarFrame(backgroundColor = Color.Black) {
                Image(painterResource(R.drawable.ic_starsound_mark), contentDescription = null, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(Modifier.width(CreatorAvatarNameGap))
        Text(
            text = stringResource(R.string.about_iride_name),
            style = creatorNameTextStyle(),
            color = CreatorNameTextColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        Image(
            painterResource(R.drawable.ic_starsound_verified),
            contentDescription = stringResource(R.string.playlist_verified),
            modifier = Modifier.size(16.dp),
        )
        if (personal) Text(
            text = " & " + user, style = creatorNameTextStyle(), color = CreatorNameTextColor,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val YouTubeMusicOfficialChannelId = "UC-9-kyTW8ZkZNDHQJ6FgpwQ"
private const val YouTubeMusicDynamicMixPrefix = "RDTMAK5"

@Composable
private fun YouTubeMusicCreator() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CreatorAvatarFrame(backgroundColor = Color.Black) {
            Image(
                painterResource(R.drawable.youtube_music_logo),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color(0xFFFF0000)),
                modifier = Modifier.size(12.dp),
            )
        }
        Spacer(Modifier.width(CreatorAvatarNameGap))
        Text(
            text = stringResource(R.string.share_platform_youtube_music),
            style = creatorNameTextStyle(),
            color = CreatorNameTextColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(4.dp))
        Image(
            painterResource(R.drawable.ic_starsound_verified),
            contentDescription = stringResource(R.string.playlist_verified),
            modifier = Modifier.size(16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistDetailHeader(
    title: String,
    playlistId: String,
    thumbnails: List<String>,
    count: Int?,
    totalDuration: Int?,
    thumbnailUrl: String? = null,
    author: String? = null,
    authorId: String? = null,
    personal: Boolean = false,
    isPodcast: Boolean = false,
    generated: GeneratedPlaylist? = null,
    onRefresh: (() -> Unit)? = null,
    onRename: ((String) -> Unit)? = null,
    artwork: (@Composable (Modifier) -> Unit)? = null,
) {
    val custom = rememberPlaylistCustomCover(playlistId)
    val isOfficialYouTubeMusicPlaylist = authorId == YouTubeMusicOfficialChannelId
    val isDynamicYouTubeMusicMix = isOfficialYouTubeMusicPlaylist &&
        playlistId.removePrefix("VL").startsWith(YouTubeMusicDynamicMixPrefix)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val cover = Modifier.size(albumCoverSize()).detailCoverEntrance()
        if (artwork != null && custom == null) artwork(cover)
        else PlaylistArtwork(
            title = title, playlistId = playlistId, thumbnailUrl = thumbnailUrl,
            thumbnails = thumbnails, hasItems = (count ?: 0) > 0,
            modifier = cover, expansionTarget = true,
        )
        Spacer(Modifier.height(AlbumTitleGap))
        Column(Modifier.fillMaxWidth().detailItemEntrance(EntrancePart.Heading), horizontalAlignment = Alignment.CenterHorizontally) {
            if (onRename == null) AlbumTitle(title) else EditableCollectionTitle(title, onRename)
            if (personal || generated != null) {
                Spacer(Modifier.height(3.dp))
                StarSoundCreator(personal)
            } else if (isOfficialYouTubeMusicPlaylist) {
                Spacer(Modifier.height(3.dp))
                YouTubeMusicCreator()
            } else if (!author.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(author, fontFamily = IBMPlexMonoFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (count != null) {
                val quantity = pluralStringResource(if (isPodcast) R.plurals.n_episode else R.plurals.n_song, count, count)
                Spacer(Modifier.height(3.dp))
                val statsStyle = TextStyle(
                    fontFamily = IBMPlexMonoFontFamily, fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.62f),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    Text(
                        text = albumStats(null, quantity, totalDuration ?: 0, false, ""),
                        style = statsStyle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    if (personal) {
                        Row(
                            Modifier.collectionStatBadge(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(R.drawable.lock), null, Modifier.size(16.dp), tint = statsStyle.color)
                            Spacer(Modifier.width(2.dp))
                            Text(stringResource(R.string.playlist_private_label), style = statsStyle)
                        }
                    } else if (generated?.isRecurring == true || isDynamicYouTubeMusicMix) {
                        val turn = remember(playlistId) { Animatable(0f) }
                        val reduced = rememberReducedMotion() || LocalPerformance.current.animations
                        var spinning by remember(playlistId) { mutableStateOf(false) }
                        LaunchedEffect(spinning) {
                            if (spinning) {
                                turn.snapTo(0f)
                                turn.animateTo(1f, tween(560))
                                spinning = false
                            }
                        }
                        Row(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = if (reduced) 1f else 1f + 0.09f * kotlin.math.sin(turn.value * Math.PI).toFloat()
                                    scaleY = scaleX
                                }
                                .then(if (onRefresh == null) Modifier else Modifier.clickable(
                                    enabled = !spinning, role = androidx.compose.ui.semantics.Role.Button,
                                ) {
                                    spinning = true
                                    onRefresh()
                                })
                                .collectionStatBadge(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painterResource(R.drawable.sync), contentDescription = null,
                                modifier = Modifier.size(16.dp).graphicsLayer { if (!reduced) rotationZ = 360f * turn.value }, tint = statsStyle.color,
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(stringResource(R.string.playlist_dynamic), style = statsStyle)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistControls(
    search: PlaylistSearch,
    onShuffleClick: () -> Unit,
    onPlayClick: () -> Unit,
    isPlaying: Boolean,
    searchEnabled: Boolean = true,
) {
    val simple = rememberReducedMotion() || LocalPerformance.current.animations
    val progress by animateFloatAsState(
        targetValue = if (search.active) 1f else 0f,
        animationSpec = if (simple) snap() else tween(360, easing = IrideMotion.EaseOutQuart),
        label = "playlistSearch",
    )
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height((74 - 14 * progress).dp),
        contentAlignment = Alignment.Center,
    ) {
        if (progress < 0.65f) {
            Box(Modifier.graphicsLayer {
                alpha = (1f - progress / 0.65f).coerceIn(0f, 1f)
                scaleX = 1f - progress * 0.46f
                scaleY = 1f - progress * 0.22f
            }) {
                StarSoundFolioCompactControls {
                    IridePlaylistControlPanel(
                        onShuffleClick = onShuffleClick, onPlayClick = onPlayClick, isPlaying = isPlaying,
                        onSearchClick = search.open.takeIf { searchEnabled },
                    )
                }
            }
        }
        if (search.active || progress > 0f) {
            var placed by remember(search.active) { mutableStateOf(false) }
            var dismissOnImeClose by remember(search.active) { mutableStateOf(false) }
            val imeVisible = WindowInsets.isImeVisible
            val reveal = ((progress - 0.18f) / 0.82f).coerceIn(0f, 1f)
            Box(Modifier.widthIn(max = 480.dp).fillMaxWidth(0.38f + 0.62f * reveal)
                .graphicsLayer { alpha = reveal }.clip(RoundedCornerShape((22 - 10 * reveal).dp))) {
                StarSoundFolioCollectionSearchBox(
                    query = search.query,
                    onQueryChange = search.update,
                    placeholderText = stringResource(R.string.search_in_playlist),
                    focusRequester = requester,
                    onFocusChanged = {},
                    onSearch = {
                        dismissOnImeClose = false
                        keyboard?.hide()
                    },
                    onClear = { search.update(TextFieldValue()) },
                    modifier = Modifier.onGloballyPositioned { placed = it.isAttached && it.size.width > 0 },
                )
            }
            // A lazy header can be composed before it is placed or recycled during the scroll.
            LaunchedEffect(search.active, placed) {
                if (!search.active || !placed) return@LaunchedEffect
                withFrameNanos { }
                if (requester.requestFocus()) keyboard?.show()
            }
            LaunchedEffect(search.active, imeVisible) {
                if (!search.active) return@LaunchedEffect
                if (imeVisible) dismissOnImeClose = true
                else if (dismissOnImeClose) search.close()
            }
        }
    }
}

@Composable
internal fun LazyItemScope.playlistRowMotion(): Modifier =
    if (rememberReducedMotion() || LocalPerformance.current.animations) Modifier
    else Modifier.animateItem(fadeInSpec = tween(155), placementSpec = IrideMotion.PlacementSpec, fadeOutSpec = tween(115))

@Composable
internal fun rememberCreatePlaylistAction(navController: NavController): StarSoundFolioMenuAction {
    var create by rememberSaveable { mutableStateOf(false) }
    if (create) {
        CreatePlaylistDialog(
            onDismiss = { create = false },
            onPlaylistCreated = { id ->
                create = false
                navController.navigate(AppRoutes.localPlaylist(id))
            },
        )
    }
    return StarSoundFolioMenuAction(stringResource(R.string.create_playlist), R.drawable.playlist_add, { create = true })
}

internal fun LazyListScope.playlistSearchEmpty(search: PlaylistSearch, empty: Boolean) {
    if (empty && search.active && search.query.text.isNotBlank()) {
        item(key = "playlist_search_empty") {
            LibrarySearchEmptyPlaceholder(modifier = playlistRowMotion())
        }
    }
}
