package io.github.localtv.ui.screens.leanback.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.foundation.lazy.list.TvLazyColumn
import io.github.localtv.ui.screens.leanback.main.LeanbackMainViewModel
import io.github.localtv.ui.screens.leanback.toast.LeanbackToastState
import io.github.localtv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import io.github.localtv.ui.theme.LeanbackTheme

@Composable
fun LeanbackSettingsCategoryDebug(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
    mainViewModel: LeanbackMainViewModel = viewModel(),
) {
    TvLazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
    ) {
        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "显示播放器信息",
                supportingContent = "显示播放器详细信息（编码、解码器、采样率等）",
                trailingContent = {
                    Switch(
                        checked = settingsViewModel.debugShowVideoPlayerMetadata,
                        onCheckedChange = null
                    )
                },
                onSelected = {
                    settingsViewModel.debugShowVideoPlayerMetadata =
                        !settingsViewModel.debugShowVideoPlayerMetadata
                },
            )
        }

        item {
            LeanbackSettingsCategoryListItem(
                headlineContent = "首页强制状态",
                supportingContent = settingsViewModel.debugMainUiState.supportingText,
                trailingContent = settingsViewModel.debugMainUiState.label,
                onSelected = {
                    settingsViewModel.cycleDebugMainUiState()
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("首页状态已切换为 ${settingsViewModel.debugMainUiState.label}")
                },
                onLongSelected = {
                    settingsViewModel.resetDebugMainUiState()
                    mainViewModel.refreshChannels()
                    LeanbackToastState.I.showToast("首页状态已恢复真实扫描")
                },
            )
        }
    }
}

@Preview
@Composable
private fun LeanbackSettingsCategoryDebugPreview() {
    LeanbackTheme {
        LeanbackSettingsCategoryDebug(
            modifier = Modifier.padding(20.dp)
        )
    }
}
