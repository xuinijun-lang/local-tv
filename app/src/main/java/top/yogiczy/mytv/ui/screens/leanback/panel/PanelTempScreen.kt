package io.github.localtv.ui.screens.leanback.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.localtv.data.entities.Channel
import io.github.localtv.ui.rememberLeanbackChildPadding
import io.github.localtv.ui.screens.leanback.panel.components.LeanbackPanelChannelNo
import io.github.localtv.ui.theme.LeanbackTheme

@Composable
fun LeanbackPanelTempScreen(
    modifier: Modifier = Modifier,
    channelNoProvider: () -> Int = { 0 },
    currentChannelProvider: () -> Channel = { Channel.EMPTY },
    currentEpisodeIdxProvider: () -> Int = { 0 },
    navigationHintProvider: () -> String = { "" },
) {
    val childPadding = rememberLeanbackChildPadding()
    val channel = currentChannelProvider()
    val episodeIdx = currentEpisodeIdxProvider()
    val navigationHint = navigationHintProvider()

    Box(modifier = modifier.fillMaxSize()) {
        LeanbackPanelChannelNo(
            channelNoProvider = { channelNoProvider().toString().padStart(2, '0') },
            modifier = Modifier
                .padding(top = childPadding.top, end = childPadding.end)
                .align(Alignment.TopEnd),
        )

        Column(
            modifier = Modifier
                .padding(start = childPadding.start, bottom = childPadding.bottom)
                .align(Alignment.BottomStart)
                .background(
                    MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                    MaterialTheme.shapes.medium,
                )
                .clip(MaterialTheme.shapes.medium)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .sizeIn(maxWidth = 680.dp),
        ) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
            )
            Text(
                text = "${episodeIdx + 1}/${channel.episodes.size}  ${channel.episodes.getOrNull(episodeIdx)?.displayName ?: ""}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                maxLines = 1,
            )
            if (navigationHint.isNotBlank()) {
                Text(
                    text = navigationHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackPanelTempScreenPreview() {
    LeanbackTheme {
        LeanbackPanelTempScreen(
            channelNoProvider = { 1 },
            currentChannelProvider = { Channel.EXAMPLE },
            currentEpisodeIdxProvider = { 2 },
            navigationHintProvider = { "上键：上一部  下键：下一部  左/右：切换集数" },
        )
    }
}
