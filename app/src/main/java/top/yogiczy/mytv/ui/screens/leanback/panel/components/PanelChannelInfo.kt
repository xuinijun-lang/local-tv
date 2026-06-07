package io.github.localtv.ui.screens.leanback.panel.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.localtv.data.entities.Channel
import io.github.localtv.ui.theme.LeanbackTheme

@Composable
fun LeanbackPanelChannelInfo(
    modifier: Modifier = Modifier,
    channelProvider: () -> Channel = { Channel.EMPTY },
    episodeIdxProvider: () -> Int = { 0 },
) {
    val channel = channelProvider()
    val episodeIdx = episodeIdxProvider()
    val episode = channel.episodes.getOrNull(episodeIdx)

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.alignByBaseline(),
                maxLines = 1,
            )

            Spacer(modifier = Modifier.width(6.dp))

            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.labelMedium,
                LocalContentColor provides LocalContentColor.current.copy(alpha = 0.8f),
            ) {
                Text(
                    text = "${episodeIdx + 1}/${channel.episodes.size}",
                    modifier = Modifier
                        .background(
                            LocalContentColor.current.copy(alpha = 0.3f),
                            MaterialTheme.shapes.extraSmall,
                        )
                        .padding(vertical = 2.dp, horizontal = 6.dp),
                )
            }
        }

        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.bodyLarge,
            LocalContentColor provides LocalContentColor.current.copy(alpha = 0.8f),
        ) {
            Text(
                text = "当前剧集：${episode?.displayName ?: "暂无"}",
                maxLines = 1,
            )
            Text(
                text = "文件名：${episode?.fileName ?: "暂无"}",
                maxLines = 1,
            )
        }
    }
}

@Preview
@Composable
private fun LeanbackPanelChannelInfoPreview() {
    LeanbackTheme {
        LeanbackPanelChannelInfo(
            channelProvider = { Channel.EXAMPLE },
            episodeIdxProvider = { 1 },
        )
    }
}
