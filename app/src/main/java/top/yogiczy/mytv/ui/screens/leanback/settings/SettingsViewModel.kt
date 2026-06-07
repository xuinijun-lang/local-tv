package io.github.localtv.ui.screens.leanback.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.localtv.data.store.DebugMainUiState
import io.github.localtv.data.store.SettingsManager
import io.github.localtv.ui.utils.SP

class LeanbackSettingsViewModel : ViewModel() {
    private val scanPathPresets = listOf(
        ScanPathPreset(
            label = "自动",
            supporting = "自动探测已挂载的 U 盘目录",
            paths = emptyList(),
        ),
        ScanPathPreset(
            label = "/storage",
            supporting = "优先扫描 /storage 下的可读目录",
            paths = listOf("/storage/"),
        ),
        ScanPathPreset(
            label = "/mnt/media_rw",
            supporting = "优先扫描 /mnt/media_rw 下的可读目录",
            paths = listOf("/mnt/media_rw/"),
        ),
        ScanPathPreset(
            label = "双目录",
            supporting = "同时扫描 /storage 与 /mnt/media_rw",
            paths = listOf("/mnt/media_rw/", "/storage/"),
        ),
    )

    private var _appBootLaunch by mutableStateOf(SettingsManager.bootLaunch)
    var appBootLaunch: Boolean
        get() = _appBootLaunch
        set(value) {
            _appBootLaunch = value
            SettingsManager.bootLaunch = value
        }

    private var _scanPaths by mutableStateOf(SettingsManager.scanPaths.normalizedScanPaths())
    var scanPaths: List<String>
        get() = _scanPaths
        set(value) {
            val normalized = value.normalizedScanPaths()
            _scanPaths = normalized
            SettingsManager.scanPaths = normalized
        }

    val scanPathLabel: String
        get() = currentScanPathPreset?.label ?: "自定义"

    val scanPathSupportingText: String
        get() = currentScanPathPreset?.supporting ?: scanPaths.joinToString("；").ifBlank { "自动探测已挂载的 U 盘目录" }

    private var _appDeviceDisplayType by mutableStateOf(SP.appDeviceDisplayType)
    var appDeviceDisplayType: SP.AppDeviceDisplayType
        get() = _appDeviceDisplayType
        set(value) {
            _appDeviceDisplayType = value
            SP.appDeviceDisplayType = value
        }

    private var _debugShowVideoPlayerMetadata by mutableStateOf(SettingsManager.debugShowVideoPlayerMetadata)
    var debugShowVideoPlayerMetadata: Boolean
        get() = _debugShowVideoPlayerMetadata
        set(value) {
            _debugShowVideoPlayerMetadata = value
            SettingsManager.debugShowVideoPlayerMetadata = value
        }

    private var _debugMainUiState by mutableStateOf(SettingsManager.debugMainUiState)
    var debugMainUiState: DebugMainUiState
        get() = _debugMainUiState
        set(value) {
            _debugMainUiState = value
            SettingsManager.debugMainUiState = value
        }

    private var _channelChangeFlip by mutableStateOf(SettingsManager.flipChannel)
    var channelChangeFlip: Boolean
        get() = _channelChangeFlip
        set(value) {
            _channelChangeFlip = value
            SettingsManager.flipChannel = value
        }

    private var _channelNoSelectEnable by mutableStateOf(SettingsManager.numberSelectEnabled)
    var channelNoSelectEnable: Boolean
        get() = _channelNoSelectEnable
        set(value) {
            _channelNoSelectEnable = value
            SettingsManager.numberSelectEnabled = value
        }

    private var _channelFavoriteEnable by mutableStateOf(SettingsManager.favoriteEnabled)
    var channelFavoriteEnable: Boolean
        get() = _channelFavoriteEnable
        set(value) {
            _channelFavoriteEnable = value
            SettingsManager.favoriteEnabled = value
        }

    private var _channelFavoriteListVisible by mutableStateOf(SettingsManager.favoriteListVisible)
    var channelFavoriteListVisible: Boolean
        get() = _channelFavoriteListVisible
        set(value) {
            _channelFavoriteListVisible = value
            SettingsManager.favoriteListVisible = value
        }

    private var _channelFavoritePaths by mutableStateOf(SettingsManager.favoriteChannelPaths)
    var channelFavoritePaths: Set<String>
        get() = _channelFavoritePaths
        set(value) {
            _channelFavoritePaths = value
            SettingsManager.favoriteChannelPaths = value
        }

    private var _uiDensityScaleRatio by mutableFloatStateOf(SettingsManager.uiDensityScaleRatio)
    var uiDensityScaleRatio: Float
        get() = _uiDensityScaleRatio
        set(value) {
            _uiDensityScaleRatio = value
            SettingsManager.uiDensityScaleRatio = value
        }

    private var _uiFontScaleRatio by mutableFloatStateOf(SettingsManager.uiFontScaleRatio)
    var uiFontScaleRatio: Float
        get() = _uiFontScaleRatio
        set(value) {
            _uiFontScaleRatio = value
            SettingsManager.uiFontScaleRatio = value
        }

    private var _uiTimeShowMode by mutableStateOf(SettingsManager.timeShowMode)
    var uiTimeShowMode: SP.UiTimeShowMode
        get() = _uiTimeShowMode
        set(value) {
            _uiTimeShowMode = value
            SettingsManager.timeShowMode = value
        }

    private var _uiPipMode by mutableStateOf(SettingsManager.pipMode)
    var uiPipMode: Boolean
        get() = _uiPipMode
        set(value) {
            _uiPipMode = value
            SettingsManager.pipMode = value
        }

    private var _videoPlayerUserAgent by mutableStateOf(SettingsManager.videoPlayerUserAgent)
    var videoPlayerUserAgent: String
        get() = _videoPlayerUserAgent
        set(value) {
            _videoPlayerUserAgent = value
            SettingsManager.videoPlayerUserAgent = value
        }

    private var _videoPlayerLoadTimeout by mutableLongStateOf(SettingsManager.videoPlayerLoadTimeout)
    var videoPlayerLoadTimeout: Long
        get() = _videoPlayerLoadTimeout
        set(value) {
            _videoPlayerLoadTimeout = value
            SettingsManager.videoPlayerLoadTimeout = value
        }

    private var _videoPlayerAspectRatio by mutableStateOf(SettingsManager.videoPlayerAspectRatio)
    var videoPlayerAspectRatio: SP.VideoPlayerAspectRatio
        get() = _videoPlayerAspectRatio
        set(value) {
            _videoPlayerAspectRatio = value
            SettingsManager.videoPlayerAspectRatio = value
        }

    fun cycleScanPaths() {
        val currentIndex = scanPathPresets.indexOfFirst { it.paths == scanPaths }.coerceAtLeast(0)
        scanPaths = scanPathPresets[(currentIndex + 1) % scanPathPresets.size].paths
    }

    fun resetScanPathsToAuto() {
        scanPaths = emptyList()
    }

    fun cycleDebugMainUiState() {
        debugMainUiState = DebugMainUiState.entries[
            (DebugMainUiState.entries.indexOf(debugMainUiState) + 1) % DebugMainUiState.entries.size
        ]
    }

    fun resetDebugMainUiState() {
        debugMainUiState = DebugMainUiState.NONE
    }

    private val currentScanPathPreset: ScanPathPreset?
        get() = scanPathPresets.firstOrNull { it.paths == scanPaths }

    private fun List<String>.normalizedScanPaths(): List<String> =
        map { it.trim().trimEnd('/') + "/" }
            .filter { it != "/" }
            .distinct()

    private data class ScanPathPreset(
        val label: String,
        val supporting: String,
        val paths: List<String>,
    )
}
