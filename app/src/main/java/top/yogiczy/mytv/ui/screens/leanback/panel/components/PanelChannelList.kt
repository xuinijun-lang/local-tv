package io.github.localtv.ui.screens.leanback.panel.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import kotlinx.coroutines.flow.distinctUntilChanged
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.entities.channelIdx
import io.github.localtv.ui.rememberLeanbackChildPadding
import io.github.localtv.ui.theme.LeanbackTheme
import kotlin.math.max

@Composable
fun LeanbackPanelChannelList(
    modifier: Modifier = Modifier,
    channelListProvider: () -> List<Channel> = { emptyList() },
    currentChannelProvider: () -> Channel = { Channel.EMPTY },
    favoriteEnabledProvider: () -> Boolean = { false },
    favoriteChannelPathsProvider: () -> Set<String> = { emptySet() },
    onChannelSelected: (Channel) -> Unit = {},
    onChannelFavoriteToggle: (Channel) -> Unit = {},
    onUserAction: () -> Unit = {},
) {
    val channelList = channelListProvider()
    val listState = rememberTvLazyListState(
        max(0, channelList.channelIdx(currentChannelProvider()) - 2)
    )
    val childPadding = rememberLeanbackChildPadding()
    var hasFocused by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { _ -> onUserAction() }
    }

    TvLazyRow(
        state = listState,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(
            start = childPadding.start,
            end = childPadding.end,
            bottom = childPadding.bottom,
        ),
    ) {
        items(channelList) { channel ->
            LeanbackPanelChannelItem(
                channelProvider = { channel },
                favoriteProvider = {
                    favoriteEnabledProvider() && favoriteChannelPathsProvider().contains(channel.folderPath)
                },
                onChannelSelected = { onChannelSelected(channel) },
                onChannelFavoriteToggle = { onChannelFavoriteToggle(channel) },
                initialFocusedProvider = {
                    channel.folderPath == currentChannelProvider().folderPath && !hasFocused
                },
                onHasFocused = { hasFocused = true },
            )
        }
    }
}

@Preview
@Composable
private fun LeanbackPanelChannelListPreview() {
    val channels = listOf(
        Channel.EXAMPLE,
        Channel.EXAMPLE.copy(name = "漫长的季节", folderPath = "/test/2"),
    )
    LeanbackTheme {
        LeanbackPanelChannelList(
            channelListProvider = { channels },
            currentChannelProvider = { channels.first() },
            favoriteEnabledProvider = { true },
            favoriteChannelPathsProvider = { setOf(channels.first().folderPath) },
        )
    }
}
