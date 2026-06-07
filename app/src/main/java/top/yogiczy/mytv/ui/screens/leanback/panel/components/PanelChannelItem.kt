package io.github.localtv.ui.screens.leanback.panel.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.CardDefaults
import io.github.localtv.data.entities.Channel
import io.github.localtv.ui.theme.LeanbackTheme
import io.github.localtv.ui.utils.handleLeanbackKeyEvents

@Composable
fun LeanbackPanelChannelItem(
    modifier: Modifier = Modifier,
    channelProvider: () -> Channel = { Channel.EMPTY },
    favoriteProvider: () -> Boolean = { false },
    onChannelSelected: () -> Unit = {},
    onChannelFavoriteToggle: () -> Unit = {},
    initialFocusedProvider: () -> Boolean = { false },
    onHasFocused: () -> Unit = {},
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val channel = channelProvider()

    LaunchedEffect(Unit) {
        if (initialFocusedProvider()) {
            onHasFocused()
            focusRequester.requestFocus()
        }
    }

    androidx.tv.material3.Card(
        onClick = { },
        modifier = modifier
            .width(178.dp)
            .height(246.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
            .handleLeanbackKeyEvents(
                onSelect = {
                    if (isFocused) onChannelSelected()
                    else focusRequester.requestFocus()
                },
                onLongSelect = {
                    if (isFocused) onChannelFavoriteToggle()
                    else focusRequester.requestFocus()
                },
            ),
        colors = CardDefaults.colors(containerColor = Color.Transparent),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground),
            ),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = if (isFocused) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.background.copy(alpha = 0.84f),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LeanbackPanelChannelPoster(
                    posterPath = channel.posterPath,
                    placeholderText = channel.name.take(1).ifBlank { "剧" },
                    isFocused = isFocused,
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        color = if (isFocused) MaterialTheme.colorScheme.background
                        else MaterialTheme.colorScheme.onBackground,
                    )

                    Text(
                        text = buildString {
                            append("${channel.episodes.size} 集")
                            if (favoriteProvider()) append("  已收藏")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.alpha(0.84f),
                        color = if (isFocused) MaterialTheme.colorScheme.background
                        else MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

@Composable
private fun LeanbackPanelChannelPoster(
    posterPath: String?,
    placeholderText: String,
    isFocused: Boolean,
) {
    val posterBitmap = remember(posterPath) {
        posterPath
            ?.takeIf { it.isNotBlank() }
            ?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() }
    }

    Box(
        modifier = Modifier
            .width(158.dp)
            .aspectRatio(2f / 3f)
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (isFocused) MaterialTheme.colorScheme.background.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f),
            ),
    ) {
        if (posterBitmap != null) {
            Image(
                bitmap = posterBitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (isFocused) MaterialTheme.colorScheme.background
                    else MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "VIDEO",
                    color = if (isFocused) MaterialTheme.colorScheme.background.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                    fontSize = 11.sp,
                    letterSpacing = TextUnit.Unspecified,
                )
            }
        }
    }
}

@Preview
@Composable
private fun LeanbackPanelChannelItemPreview() {
    LeanbackTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            LeanbackPanelChannelItem(
                channelProvider = { Channel.EXAMPLE },
                favoriteProvider = { true },
            )
        }
    }
}
