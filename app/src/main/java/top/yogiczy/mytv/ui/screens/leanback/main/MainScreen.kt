package io.github.localtv.ui.screens.leanback.main

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.localtv.ui.rememberLeanbackChildPadding
import io.github.localtv.ui.screens.leanback.components.LeanbackVisible
import io.github.localtv.ui.screens.leanback.main.components.LeanbackBackPressHandledArea
import io.github.localtv.ui.screens.leanback.main.components.LeanbackMainContent
import io.github.localtv.ui.screens.leanback.settings.LeanbackSettingsScreen
import io.github.localtv.ui.theme.LeanbackTheme
import io.github.localtv.ui.utils.handleLeanbackKeyEvents

@Composable
fun LeanbackMainScreen(
    modifier: Modifier = Modifier,
    onBackPressed: () -> Unit = {},
    mainViewModel: LeanbackMainViewModel = viewModel(),
) {
    val uiState by mainViewModel.uiState.collectAsState()

    when (val s = uiState) {
        is LeanbackMainUiState.Ready -> LeanbackMainContent(
            modifier = modifier,
            channelList = s.channels,
            onBackPressed = onBackPressed,
        )

        is LeanbackMainUiState.Loading -> LeanbackMainSettingsHandle(onBackPressed = onBackPressed) {
            LeanbackMainScreenLoading(
                messageProvider = { s.message },
                scanPathsProvider = { s.scanPaths },
            )
        }

        is LeanbackMainUiState.NoUsb -> LeanbackMainSettingsHandle(
            onBackPressed = onBackPressed,
            onSelect = { mainViewModel.refreshChannels() },
        ) {
            LeanbackMainScreenNoUsb { s.scanPaths }
        }

        is LeanbackMainUiState.Empty -> LeanbackMainSettingsHandle(
            onBackPressed = onBackPressed,
            onSelect = { mainViewModel.refreshChannels() },
        ) {
            LeanbackMainScreenEmpty(
                scannedRootsProvider = { s.scannedRoots },
                scanPathsProvider = { s.scanPaths },
            )
        }

        is LeanbackMainUiState.Error -> LeanbackMainSettingsHandle(
            onBackPressed = onBackPressed,
            onSelect = { mainViewModel.refreshChannels() },
        ) {
            LeanbackMainScreenError(
                messageProvider = { s.message },
                scanPathsProvider = { s.scanPaths },
            )
        }
    }
}

@Composable
private fun LeanbackMainScreenLoading(
    messageProvider: () -> String?,
    scanPathsProvider: () -> List<String>,
) = LeanbackMainStatusScreen(
    badgeText = "载",
    title = "正在扫描本地视频",
    message = messageProvider() ?: "请稍候",
    detail = scanPathDetail(scanPathsProvider()),
)

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackMainScreenLoadingPreview() {
    LeanbackTheme {
        LeanbackMainScreenLoading(
            messageProvider = { "正在读取 U 盘中的剧集目录..." },
            scanPathsProvider = { emptyList() },
        )
    }
}

@Composable
private fun LeanbackMainScreenError(
    messageProvider: () -> String?,
    scanPathsProvider: () -> List<String>,
) = LeanbackMainStatusScreen(
    badgeText = "错",
    title = "扫描失败",
    message = messageProvider() ?: "读取本地媒体时发生错误",
    detail = scanPathDetail(scanPathsProvider()),
    actionLabel = "重新扫描",
    emphasizeError = true,
)

@Composable
private fun LeanbackMainScreenNoUsb(
    scanPathsProvider: () -> List<String>,
) = LeanbackMainStatusScreen(
    badgeText = "USB",
    title = "请插入 U 盘",
    message = "没有检测到包含视频文件的可读存储设备",
    detail = scanPathDetail(scanPathsProvider()),
    actionLabel = "插入后按确认重试",
)

@Composable
private fun LeanbackMainScreenEmpty(
    scannedRootsProvider: () -> List<String>,
    scanPathsProvider: () -> List<String>,
) = LeanbackMainStatusScreen(
    badgeText = "空",
    title = "没有找到视频文件",
    message = "已识别存储设备，但扫描结果为空",
    detail = buildString {
        append("扫描路径：")
        append(scanPathText(scanPathsProvider()))
        val scannedRoots = scannedRootsProvider()
        if (scannedRoots.isNotEmpty()) {
            append("\n已扫描目录：")
            append(scannedRoots.joinToString("、"))
        }
    },
    actionLabel = "调整设置后重试",
)

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackMainScreenErrorPreview() {
    LeanbackTheme {
        LeanbackMainScreenError(
            messageProvider = { "扫描文件时权限被拒绝" },
            scanPathsProvider = { listOf("/storage/") },
        )
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackMainScreenErrorLongPreview() {
    LeanbackTheme {
        LeanbackMainScreenError(
            messageProvider = { "Caused by: java.io.IOException: failed to query MediaStore or read usb mount point" },
            scanPathsProvider = { listOf("/mnt/media_rw/", "/storage/") },
        )
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackMainScreenNoUsbPreview() {
    LeanbackTheme {
        LeanbackMainScreenNoUsb { emptyList() }
    }
}

@Preview(device = "id:Android TV (720p)")
@Composable
private fun LeanbackMainScreenEmptyPreview() {
    LeanbackTheme {
        LeanbackMainScreenEmpty(
            scannedRootsProvider = { listOf("/storage/AAAA-1111/电视剧") },
            scanPathsProvider = { listOf("/storage/") },
        )
    }
}

@Composable
private fun LeanbackMainStatusScreen(
    badgeText: String,
    title: String,
    message: String,
    detail: String? = null,
    actionLabel: String? = null,
    emphasizeError: Boolean = false,
) {
    val childPadding = rememberLeanbackChildPadding()
    val headlineColor = if (emphasizeError) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onBackground
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = childPadding.start, bottom = childPadding.bottom),
        ) {
            LeanbackMainStatusBadge(
                text = badgeText,
                backgroundAlpha = if (emphasizeError) 0.18f else 0.12f,
                size = 64.dp,
            )

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = headlineColor,
                modifier = Modifier.padding(top = 18.dp),
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = headlineColor.copy(alpha = 0.86f),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .sizeIn(maxWidth = 640.dp),
            )

            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .sizeIn(maxWidth = 700.dp),
                )
            }

            if (!actionLabel.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.padding(top = 18.dp),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LeanbackMainStatusBadge(
                            text = "OK",
                            size = 30.dp,
                            backgroundAlpha = 0.16f,
                        )
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeanbackMainStatusBadge(
    text: String,
    size: Dp,
    backgroundAlpha: Float,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = backgroundAlpha)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private fun scanPathDetail(scanPaths: List<String>): String =
    "扫描路径：${scanPathText(scanPaths)}"

private fun scanPathText(scanPaths: List<String>): String =
    if (scanPaths.isEmpty()) "自动探测已挂载 U 盘"
    else scanPaths.joinToString("、")

@Composable
private fun LeanbackMainSettingsHandle(
    modifier: Modifier = Modifier,
    onBackPressed: () -> Unit = {},
    onSelect: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LeanbackBackPressHandledArea(onBackPressed = onBackPressed) {
        Box(
            modifier = modifier
                .focusRequester(focusRequester)
                .focusable()
                .handleLeanbackKeyEvents(
                    onSelect = {
                        onSelect?.invoke()
                    },
                    onSettings = {
                        showSettings = true
                    },
                ),
        ) {
            content()

            LeanbackVisible({ showSettings }) {
                LeanbackSettingsScreen()
            }
        }
    }
}
