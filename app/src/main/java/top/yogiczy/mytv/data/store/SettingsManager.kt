package io.github.localtv.data.store

import io.github.localtv.ui.utils.SP

object SettingsManager {
    private const val KEY_SCAN_PATHS = "scan_paths"
    private const val DEFAULT_SCAN_PATHS = ""
    private const val KEY_LAST_USB_SCAN_PATHS = "last_usb_scan_paths"
    private const val KEY_DEBUG_MAIN_UI_STATE = "debug_main_ui_state"

    var bootLaunch: Boolean
        get() = SP.appBootLaunch
        set(value) {
            SP.appBootLaunch = value
        }

    var flipChannel: Boolean
        get() = SP.iptvChannelChangeFlip
        set(value) {
            SP.iptvChannelChangeFlip = value
        }

    var numberSelectEnabled: Boolean
        get() = SP.iptvChannelNoSelectEnable
        set(value) {
            SP.iptvChannelNoSelectEnable = value
        }

    var favoriteEnabled: Boolean
        get() = SP.iptvChannelFavoriteEnable
        set(value) {
            SP.iptvChannelFavoriteEnable = value
        }

    var favoriteListVisible: Boolean
        get() = SP.iptvChannelFavoriteListVisible
        set(value) {
            SP.iptvChannelFavoriteListVisible = value
        }

    var favoriteChannelPaths: Set<String>
        get() = SP.iptvChannelFavoriteList
        set(value) {
            SP.iptvChannelFavoriteList = value
        }

    var uiDensityScaleRatio: Float
        get() = SP.uiDensityScaleRatio
        set(value) {
            SP.uiDensityScaleRatio = value
        }

    var uiFontScaleRatio: Float
        get() = SP.uiFontScaleRatio
        set(value) {
            SP.uiFontScaleRatio = value
        }

    var timeShowMode: SP.UiTimeShowMode
        get() = SP.uiTimeShowMode
        set(value) {
            SP.uiTimeShowMode = value
        }

    var pipMode: Boolean
        get() = SP.uiPipMode
        set(value) {
            SP.uiPipMode = value
        }

    var videoPlayerUserAgent: String
        get() = SP.videoPlayerUserAgent
        set(value) {
            SP.videoPlayerUserAgent = value
        }

    var videoPlayerLoadTimeout: Long
        get() = SP.videoPlayerLoadTimeout
        set(value) {
            SP.videoPlayerLoadTimeout = value
        }

    var videoPlayerAspectRatio: SP.VideoPlayerAspectRatio
        get() = SP.videoPlayerAspectRatio
        set(value) {
            SP.videoPlayerAspectRatio = value
        }

    var debugShowVideoPlayerMetadata: Boolean
        get() = SP.debugShowVideoPlayerMetadata
        set(value) {
            SP.debugShowVideoPlayerMetadata = value
        }

    var debugMainUiState: DebugMainUiState
        get() = DebugMainUiState.fromValue(SP.getInt(KEY_DEBUG_MAIN_UI_STATE, DebugMainUiState.NONE.value))
        set(value) {
            SP.putInt(KEY_DEBUG_MAIN_UI_STATE, value.value)
        }

    var scanPaths: List<String>
        get() = SP.getString(KEY_SCAN_PATHS, DEFAULT_SCAN_PATHS)
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        set(value) {
            SP.putString(KEY_SCAN_PATHS, value.joinToString(";"))
        }

    var lastUsbScanPaths: List<String>
        get() = SP.getString(KEY_LAST_USB_SCAN_PATHS, "")
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        set(value) {
            SP.putString(KEY_LAST_USB_SCAN_PATHS, value.joinToString(";"))
        }
}

enum class DebugMainUiState(
    val value: Int,
    val label: String,
    val supportingText: String,
) {
    NONE(
        value = 0,
        label = "跟随真实扫描",
        supportingText = "关闭强制状态，首页按真实扫描结果显示",
    ),
    LOADING(
        value = 1,
        label = "强制加载中",
        supportingText = "固定显示加载状态，便于验证扫描页文案",
    ),
    NO_USB(
        value = 2,
        label = "强制无 U 盘",
        supportingText = "固定显示未检测到存储设备页面",
    ),
    EMPTY(
        value = 3,
        label = "强制空目录",
        supportingText = "固定显示已检测到设备但没有视频文件",
    ),
    ERROR(
        value = 4,
        label = "强制错误",
        supportingText = "固定显示扫描失败页面",
    );

    companion object {
        fun fromValue(value: Int): DebugMainUiState =
            entries.firstOrNull { it.value == value } ?: NONE
    }
}
