package io.github.localtv.ui.screens.leanback.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.foundation.lazy.list.TvLazyColumn
import io.github.localtv.data.scanner.ThumbnailGenerator
import io.github.localtv.data.store.PlayStateManager
import io.github.localtv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import io.github.localtv.ui.screens.leanback.main.LeanbackMainViewModel
import io.github.localtv.ui.screens.leanback.toast.LeanbackToastState
import io.github.localtv.ui.theme.LeanbackTheme
import io.github.localtv.ui.utils.SP

@Composable
fun LeanbackSettingsCategoryApp(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
    mainViewModel: LeanbackMainViewModel = viewModel(),
) {
    val context = LocalContext.current

    TvLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "开机自启",
                supportingContent = "请确保当前设备支持该功能",
                trailingContent = {
                    Switch(checked = settingsViewModel.appBootLaunch, onCheckedChange = null)
                },
                onSelected = {
                    settingsViewModel.appBootLaunch = !settingsViewModel.appBootLaunch
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "扫描路径",
                supportingContent = settingsViewModel.scanPathSupportingText,
                trailingContent = settingsViewModel.scanPathLabel,
                onSelected = {
                    settingsViewModel.cycleScanPaths()
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("扫描路径已切换为 ${settingsViewModel.scanPathLabel}")
                },
                onLongSelected = {
                    settingsViewModel.resetScanPathsToAuto()
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("扫描路径已恢复为自动探测")
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "重新扫描媒体库",
                supportingContent = "立即按当前扫描路径重新识别本地视频",
                trailingContent = "开始",
                onSelected = {
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("正在重新扫描本地视频")
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "清除缓存",
                supportingContent = "清空缩略图缓存与断点续播进度",
                trailingContent = "清理",
                onSelected = {
                    ThumbnailGenerator(context).clearCache()
                    PlayStateManager().clearPlaybackState()
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("缓存已清除")
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "显示模式",
                supportingContent = "当前版本固定为 TV 模式展示",
                trailingContent = when (settingsViewModel.appDeviceDisplayType) {
                    SP.AppDeviceDisplayType.LEANBACK -> "TV"
                    SP.AppDeviceDisplayType.PAD -> "Pad"
                    SP.AppDeviceDisplayType.MOBILE -> "手机"
                },
                locK = true,
            )
        }
    }
}

@Preview
@Composable
private fun LeanbackSettingsCategoryAppPreview() {
    SP.init(LocalContext.current)
    LeanbackTheme {
        LeanbackSettingsCategoryApp(
            modifier = Modifier.padding(20.dp),
            settingsViewModel = LeanbackSettingsViewModel(),
        )
    }
}
