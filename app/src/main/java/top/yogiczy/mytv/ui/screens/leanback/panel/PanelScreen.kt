package io.github.localtv.ui.screens.leanback.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.entities.channelIdx
import io.github.localtv.data.utils.Constants
import io.github.localtv.ui.rememberLeanbackChildPadding
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelChannelNo
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelChannelInfo
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelChannelList
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelDateTime
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelPlayerInfo
import io.github.localtv.ui.screens.leanback.video.player.LeanbackVideoPlayer
import io.github.localtv.ui.theme.LeanbackTheme

@Composable
fun LeanbackPanelScreen(
    modifier: Modifier = Modifier,
    channelListProvider: () -> List<Channel> = { emptyList() },
    currentChannelProvider: () -> Channel = { Channel.EMPTY },
    currentEpisodeIdxProvider: () -> Int = { 0 },
    videoPlayerMetadataProvider: () -> LeanbackVideoPlayer.Metadata = { LeanbackVideoPlayer.Metadata() },
    favoriteEnabledProvider: () -> Boolean = { false },
    favoriteChannelPathsProvider: () -> Set<String> = { emptySet() },
    onChannelSelected: (Channel) -> Unit = {},
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    onClose: () -> Unit = {},
    autoCloseState: PanelAutoCloseState = rememberPanelAutoCloseState(
        timeout = Constants.UI_SCREEN_AUTO_CLOSE_DELAY,
        onTimeout = onClose,
    ),
) {
    LaunchedEffect(Unit) {
        autoCloseState.active()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClose() }) },
    ) {
        LeanbackPanelScreenTopRight(
            channelNoProvider = {
                (channelListProvider().channelIdx(currentChannelProvider()).coerceAtLeast(0) + 1)
                    .toString()
                    .padStart(2, '0')
            }
        )

        LeanbackPanelScreenBottom(
            channelListProvider = channelListProvider,
            currentChannelProvider = currentChannelProvider,
            currentEpisodeIdxProvider = currentEpisodeIdxProvider,
            videoPlayerMetadataProvider = videoPlayerMetadataProvider,
            favoriteEnabledProvider = favoriteEnabledProvider,
            favoriteChannelPathsProvider = favoriteChannelPathsProvider,
            onChannelSelected = onChannelSelected,
            onChannelFavoriteToggle = onChannelFavoriteToggle,
            onUserAction = { autoCloseState.active() },
        )
    }
}

@Composable
fun LeanbackPanelScreenTopRight(
    modifier: Modifier = Modifier,
    channelNoProvider: () -> String = { "" },
) {
    val childPadding = rememberLeanbackChildPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = childPadding.top, end = childPadding.end),
    ) {
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeanbackPanelChannelNo(channelNoProvider = channelNoProvider)

            Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                Spacer(
                    modifier = Modifier
                        .background(Color.White)
                        .width(2.dp)
                        .height(30.dp),
                )
            }

            LeanbackPanelDateTime()
        }
    }
}

@Composable
private fun LeanbackPanelScreenBottom(
    modifier: Modifier = Modifier,
    channelListProvider: () -> List<Channel> = { emptyList() },
    currentChannelProvider: () -> Channel = { Channel.EMPTY },
    currentEpisodeIdxProvider: () -> Int = { 0 },
    videoPlayerMetadataProvider: () -> LeanbackVideoPlayer.Metadata = { LeanbackVideoPlayer.Metadata() },
    favoriteEnabledProvider: () -> Boolean = { false },
    favoriteChannelPathsProvider: () -> Set<String> = { emptySet() },
    onChannelSelected: (Channel) -> Unit = {},
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val childPadding = rememberLeanbackChildPadding()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            LeanbackPanelChannelInfo(
                modifier = Modifier.padding(start = childPadding.start),
                channelProvider = currentChannelProvider,
                episodeIdxProvider = currentEpisodeIdxProvider,
            )

            LeanbackPanelPlayerInfo(
                modifier = Modifier.padding(start = childPadding.start),
                metadataProvider = videoPlayerMetadataProvider,
            )

            LeanbackPanelChannelList(
                channelListProvider = channelListProvider,
                currentChannelProvider = currentChannelProvider,
                favoriteEnabledProvider = favoriteEnabledProvider,
                favoriteChannelPathsProvider = favoriteChannelPathsProvider,
                onChannelSelected = onChannelSelected,
                onChannelFavoriteToggle = onChannelFavoriteToggle,
                onUserAction = onUserAction,
            )
        }
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackPanelScreenPreview() {
    val channels = listOf(
        Channel.EXAMPLE,
        Channel.EXAMPLE.copy(
            name = "漫长的季节",
            folderPath = "/storage/emulated/0/LocalTV/漫长的季节",
        ),
    )
    LeanbackTheme {
        LeanbackPanelScreen(
            channelListProvider = { channels },
            currentChannelProvider = { channels.first() },
            currentEpisodeIdxProvider = { 2 },
        )
    }
}
