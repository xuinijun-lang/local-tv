package io.github.localtv.ui.screens.leanback.main.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.entities.channelByNumber
import io.github.localtv.data.entities.channelIdx
import io.github.localtv.ui.screens.leanback.components.LeanbackVisible
import io.github.localtv.ui.screens.leanback.panel.LeanbackPanelChannelNoSelectScreen
import io.github.localtv.ui.screens.leanback.panel.LeanbackPanelDateTimeScreen
import io.github.localtv.ui.screens.leanback.panel.LeanbackPanelScreen
import io.github.localtv.ui.screens.leanback.panel.LeanbackPanelTempScreen
import io.github.localtv.ui.screens.leanback.panel.rememberLeanbackPanelChannelNoSelectState
import io.github.localtv.ui.screens.leanback.settings.LeanbackSettingsScreen
import io.github.localtv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import io.github.localtv.ui.screens.leanback.toast.LeanbackToastState
import io.github.localtv.ui.screens.leanback.video.LeanbackVideoScreen
import io.github.localtv.ui.screens.leanback.video.rememberLeanbackVideoPlayerState
import io.github.localtv.ui.utils.SP
import io.github.localtv.ui.utils.handleLeanbackDragGestures
import io.github.localtv.ui.utils.handleLeanbackKeyEvents
import io.github.localtv.utils.Logger

@Composable
fun LeanbackMainContent(
    modifier: Modifier = Modifier,
    onBackPressed: () -> Unit = {},
    channelList: List<Channel> = emptyList(),
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
) {
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val log = remember { Logger.create("LeanbackMainContent") }

    val videoPlayerState = rememberLeanbackVideoPlayerState(
        defaultAspectRatioProvider = {
            when (settingsViewModel.videoPlayerAspectRatio) {
                SP.VideoPlayerAspectRatio.ORIGINAL -> null
                SP.VideoPlayerAspectRatio.SIXTEEN_NINE -> 16f / 9f
                SP.VideoPlayerAspectRatio.FOUR_THREE -> 4f / 3f
                SP.VideoPlayerAspectRatio.AUTO -> {
                    configuration.screenHeightDp.toFloat() / configuration.screenWidthDp.toFloat()
                }
            }
        }
    )
    val mainContentState = rememberLeanbackMainContentState(
        videoPlayerState = videoPlayerState,
        channelList = channelList,
    )
    val panelChannelNoSelectState = rememberLeanbackPanelChannelNoSelectState(
        onChannelNoConfirm = { channelNo ->
            channelList.channelByNumber(channelNo.toInt())?.let { channel ->
                mainContentState.changeCurrentChannel(channel)
            }
        }
    )

    DisposableEffect(lifecycleOwner, mainContentState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                mainContentState.persistPlaybackState()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mainContentState.persistPlaybackState()
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        while (true) {
            if (!mainContentState.isPanelVisible && !mainContentState.isSettingsVisible) {
                focusRequester.requestFocus()
            }
            delay(100)
        }
    }

    LeanbackBackPressHandledArea(
        modifier = modifier,
        onBackPressed = {
            if (mainContentState.isPanelVisible) {
                log.d("返回键关闭频道面板")
                mainContentState.isPanelVisible = false
            } else if (mainContentState.isSettingsVisible) {
                log.d("返回键关闭设置页")
                mainContentState.isSettingsVisible = false
            } else {
                log.d("返回键交给退出确认")
                onBackPressed()
            }
        },
    ) {
        LeanbackVideoScreen(
            state = videoPlayerState,
            showMetadataProvider = { settingsViewModel.debugShowVideoPlayerMetadata },
            modifier = Modifier
                .focusRequester(focusRequester)
                .focusable()
                .handleLeanbackKeyEvents(
                    onUp = {
                        if (settingsViewModel.channelChangeFlip) mainContentState.nextChannel()
                        else mainContentState.prevChannel()
                    },
                    onDown = {
                        if (settingsViewModel.channelChangeFlip) mainContentState.prevChannel()
                        else mainContentState.nextChannel()
                    },
                    onLeft = { mainContentState.prevEpisode() },
                    onRight = { mainContentState.nextEpisode() },
                    onSelect = {
                        log.d("OK 键打开频道面板")
                        mainContentState.isPanelVisible = true
                    },
                    onLongSelect = {
                        log.d("长按 OK 打开设置页")
                        mainContentState.isSettingsVisible = true
                    },
                    onSettings = {
                        log.d("设置键打开设置页")
                        mainContentState.isSettingsVisible = true
                    },
                    onNumber = {
                        if (settingsViewModel.channelNoSelectEnable) {
                            log.d("数字键输入: $it")
                            panelChannelNoSelectState.input(it)
                        }
                    },
                    onLongDown = {
                        log.d("长按下键打开设置页")
                        mainContentState.isSettingsVisible = true
                    },
                )
                .handleLeanbackDragGestures(
                    onSwipeDown = {
                        if (settingsViewModel.channelChangeFlip) mainContentState.nextChannel()
                        else mainContentState.prevChannel()
                    },
                    onSwipeUp = {
                        if (settingsViewModel.channelChangeFlip) mainContentState.prevChannel()
                        else mainContentState.nextChannel()
                    },
                    onSwipeRight = { mainContentState.prevEpisode() },
                    onSwipeLeft = { mainContentState.nextEpisode() },
                ),
        )

        CompositionLocalProvider(
            LocalDensity provides Density(
                density = LocalDensity.current.density * settingsViewModel.uiDensityScaleRatio,
                fontScale = LocalDensity.current.fontScale * settingsViewModel.uiFontScaleRatio,
            )
        ) {
            LeanbackVisible({
                !mainContentState.isTempPanelVisible &&
                    !mainContentState.isSettingsVisible &&
                    !mainContentState.isPanelVisible &&
                    panelChannelNoSelectState.channelNo.isEmpty()
            }) {
                LeanbackPanelDateTimeScreen(
                    showModeProvider = { settingsViewModel.uiTimeShowMode }
                )
            }

            LeanbackPanelChannelNoSelectScreen(
                channelNoProvider = { panelChannelNoSelectState.channelNo }
            )

            LeanbackVisible({
                mainContentState.isTempPanelVisible &&
                    !mainContentState.isSettingsVisible &&
                    !mainContentState.isPanelVisible &&
                    panelChannelNoSelectState.channelNo.isEmpty()
            }) {
                LeanbackPanelTempScreen(
                    channelNoProvider = {
                        (channelList.channelIdx(mainContentState.currentChannel).coerceAtLeast(0) + 1)
                    },
                    currentChannelProvider = { mainContentState.currentChannel },
                    currentEpisodeIdxProvider = { mainContentState.currentEpisodeIdx },
                    navigationHintProvider = {
                        channelNavigationHint(
                            channelList = channelList,
                            currentChannel = mainContentState.currentChannel,
                            isFlipped = settingsViewModel.channelChangeFlip,
                        )
                    },
                )
            }

            LeanbackVisible({ mainContentState.isPanelVisible }) {
                LeanbackPanelScreen(
                    channelListProvider = { channelList },
                    currentChannelProvider = { mainContentState.currentChannel },
                    currentEpisodeIdxProvider = { mainContentState.currentEpisodeIdx },
                    videoPlayerMetadataProvider = { videoPlayerState.metadata },
                    favoriteChannelPathsProvider = { settingsViewModel.channelFavoritePaths },
                    favoriteEnabledProvider = { settingsViewModel.channelFavoriteEnable },
                    onChannelSelected = {
                        log.d("频道面板选择: ${it.name}")
                        mainContentState.changeCurrentChannel(it)
                    },
                    onChannelFavoriteToggle = { channel ->
                        if (!settingsViewModel.channelFavoriteEnable) return@LeanbackPanelScreen

                        if (settingsViewModel.channelFavoritePaths.contains(channel.folderPath)) {
                            settingsViewModel.channelFavoritePaths -= channel.folderPath
                            LeanbackToastState.I.showToast("取消收藏: ${channel.name}")
                        } else {
                            settingsViewModel.channelFavoritePaths += channel.folderPath
                            LeanbackToastState.I.showToast("已收藏: ${channel.name}")
                        }
                    },
                    onClose = {
                        log.d("频道面板关闭")
                        mainContentState.isPanelVisible = false
                    },
                )
            }
        }

        LeanbackVisible({ mainContentState.isSettingsVisible }) {
            LeanbackSettingsScreen()
        }
    }
}

@Composable
fun LeanbackBackPressHandledArea(
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) = Box(
    modifier = Modifier
        .onPreviewKeyEvent {
            if (it.key == Key.Back && it.type == KeyEventType.KeyUp) {
                onBackPressed()
                true
            } else {
                false
            }
        }
        .then(modifier),
    content = content,
)

private fun channelNavigationHint(
    channelList: List<Channel>,
    currentChannel: Channel,
    isFlipped: Boolean,
): String {
    if (channelList.isEmpty()) {
        return "上/下：切换剧  左/右：切换集数"
    }

    val currentIndex = channelList.channelIdx(currentChannel).coerceAtLeast(0)
    val prevChannel = channelList[(currentIndex - 1 + channelList.size) % channelList.size]
    val nextChannel = channelList[(currentIndex + 1) % channelList.size]
    val upChannel = if (isFlipped) nextChannel else prevChannel
    val downChannel = if (isFlipped) prevChannel else nextChannel

    return "上键：${upChannel.name}  下键：${downChannel.name}  左/右：切换集数"
}
