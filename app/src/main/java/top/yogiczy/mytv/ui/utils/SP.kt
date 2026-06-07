package io.github.localtv.ui.utils

import android.content.Context
import android.content.SharedPreferences
import io.github.localtv.data.utils.Constants

/**
 * 应用配置存储
 */
object SP {
    private const val SP_NAME = "localtv"
    private const val SP_MODE = Context.MODE_PRIVATE
    private lateinit var sp: SharedPreferences

    fun getInstance(context: Context): SharedPreferences =
        context.getSharedPreferences(SP_NAME, SP_MODE)

    fun init(context: Context) {
        sp = getInstance(context)
    }

    fun getString(key: String, defaultValue: String = ""): String =
        sp.getString(key, defaultValue) ?: defaultValue

    fun putString(key: String, value: String) {
        sp.edit().putString(key, value).apply()
    }

    fun getInt(key: String, defaultValue: Int = 0): Int =
        sp.getInt(key, defaultValue)

    fun putInt(key: String, value: Int) {
        sp.edit().putInt(key, value).apply()
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long =
        sp.getLong(key, defaultValue)

    fun putLong(key: String, value: Long) {
        sp.edit().putLong(key, value).apply()
    }

    fun remove(key: String) {
        sp.edit().remove(key).apply()
    }

    fun keys(): Set<String> = sp.all.keys

    enum class KEY {
        /** ==================== 应用 ==================== */
        APP_BOOT_LAUNCH,
        APP_DEVICE_DISPLAY_TYPE,

        /** ==================== 调试 ==================== */
        DEBUG_SHOW_FPS,
        DEBUG_SHOW_VIDEO_PLAYER_METADATA,

        /** ==================== 频道 ==================== */
        IPTV_LAST_IPTV_IDX,
        IPTV_CHANNEL_CHANGE_FLIP,
        IPTV_PLAYABLE_HOST_LIST,
        IPTV_CHANNEL_NO_SELECT_ENABLE,
        IPTV_CHANNEL_FAVORITE_ENABLE,
        IPTV_CHANNEL_FAVORITE_LIST_VISIBLE,
        IPTV_CHANNEL_FAVORITE_LIST,

        /** ==================== 界面 ==================== */
        UI_DENSITY_SCALE_RATIO,
        UI_FONT_SCALE_RATIO,
        UI_TIME_SHOW_MODE,
        UI_PIP_MODE,

        /** ==================== 播放器 ==================== */
        VIDEO_PLAYER_USER_AGENT,
        VIDEO_PLAYER_LOAD_TIMEOUT,
        VIDEO_PLAYER_ASPECT_RATIO,
    }

    /** ==================== 应用 ==================== */
    var appBootLaunch: Boolean
        get() = sp.getBoolean(KEY.APP_BOOT_LAUNCH.name, true)
        set(value) = sp.edit().putBoolean(KEY.APP_BOOT_LAUNCH.name, value).apply()

    var appDeviceDisplayType: AppDeviceDisplayType
        get() = AppDeviceDisplayType.fromValue(sp.getInt(KEY.APP_DEVICE_DISPLAY_TYPE.name, 0))
        set(value) = sp.edit().putInt(KEY.APP_DEVICE_DISPLAY_TYPE.name, value.value).apply()

    /** ==================== 调试 ==================== */
    var debugShowFps: Boolean
        get() = sp.getBoolean(KEY.DEBUG_SHOW_FPS.name, false)
        set(value) = sp.edit().putBoolean(KEY.DEBUG_SHOW_FPS.name, value).apply()

    var debugShowVideoPlayerMetadata: Boolean
        get() = sp.getBoolean(KEY.DEBUG_SHOW_VIDEO_PLAYER_METADATA.name, false)
        set(value) = sp.edit().putBoolean(KEY.DEBUG_SHOW_VIDEO_PLAYER_METADATA.name, value)
            .apply()

    /** ==================== 频道 ==================== */
    var iptvLastIptvIdx: Int
        get() = sp.getInt(KEY.IPTV_LAST_IPTV_IDX.name, 0)
        set(value) = sp.edit().putInt(KEY.IPTV_LAST_IPTV_IDX.name, value).apply()

    var iptvChannelChangeFlip: Boolean
        get() = sp.getBoolean(KEY.IPTV_CHANNEL_CHANGE_FLIP.name, false)
        set(value) = sp.edit().putBoolean(KEY.IPTV_CHANNEL_CHANGE_FLIP.name, value).apply()

    var iptvPlayableHostList: Set<String>
        get() = sp.getStringSet(KEY.IPTV_PLAYABLE_HOST_LIST.name, emptySet()) ?: emptySet()
        set(value) = sp.edit().putStringSet(KEY.IPTV_PLAYABLE_HOST_LIST.name, value).apply()

    var iptvChannelNoSelectEnable: Boolean
        get() = sp.getBoolean(KEY.IPTV_CHANNEL_NO_SELECT_ENABLE.name, true)
        set(value) = sp.edit().putBoolean(KEY.IPTV_CHANNEL_NO_SELECT_ENABLE.name, value).apply()

    var iptvChannelFavoriteEnable: Boolean
        get() = sp.getBoolean(KEY.IPTV_CHANNEL_FAVORITE_ENABLE.name, true)
        set(value) = sp.edit().putBoolean(KEY.IPTV_CHANNEL_FAVORITE_ENABLE.name, value).apply()

    var iptvChannelFavoriteListVisible: Boolean
        get() = sp.getBoolean(KEY.IPTV_CHANNEL_FAVORITE_LIST_VISIBLE.name, false)
        set(value) = sp.edit().putBoolean(KEY.IPTV_CHANNEL_FAVORITE_LIST_VISIBLE.name, value)
            .apply()

    var iptvChannelFavoriteList: Set<String>
        get() = sp.getStringSet(KEY.IPTV_CHANNEL_FAVORITE_LIST.name, emptySet()) ?: emptySet()
        set(value) = sp.edit().putStringSet(KEY.IPTV_CHANNEL_FAVORITE_LIST.name, value).apply()

    /** ==================== 界面 ==================== */
    var uiDensityScaleRatio: Float
        get() = sp.getFloat(KEY.UI_DENSITY_SCALE_RATIO.name, 1f)
        set(value) = sp.edit().putFloat(KEY.UI_DENSITY_SCALE_RATIO.name, value).apply()

    var uiFontScaleRatio: Float
        get() = sp.getFloat(KEY.UI_FONT_SCALE_RATIO.name, 1f)
        set(value) = sp.edit().putFloat(KEY.UI_FONT_SCALE_RATIO.name, value).apply()

    var uiTimeShowMode: UiTimeShowMode
        get() = UiTimeShowMode.fromValue(sp.getInt(KEY.UI_TIME_SHOW_MODE.name, 0))
        set(value) = sp.edit().putInt(KEY.UI_TIME_SHOW_MODE.name, value.value).apply()

    var uiPipMode: Boolean
        get() = sp.getBoolean(KEY.UI_PIP_MODE.name, false)
        set(value) = sp.edit().putBoolean(KEY.UI_PIP_MODE.name, value).apply()

    /** ==================== 播放器 ==================== */
    var videoPlayerUserAgent: String
        get() = (sp.getString(KEY.VIDEO_PLAYER_USER_AGENT.name, "") ?: "").ifBlank {
            Constants.VIDEO_PLAYER_USER_AGENT
        }
        set(value) = sp.edit().putString(KEY.VIDEO_PLAYER_USER_AGENT.name, value).apply()

    var videoPlayerLoadTimeout: Long
        get() = sp.getLong(KEY.VIDEO_PLAYER_LOAD_TIMEOUT.name, Constants.VIDEO_PLAYER_LOAD_TIMEOUT)
        set(value) = sp.edit().putLong(KEY.VIDEO_PLAYER_LOAD_TIMEOUT.name, value).apply()

    var videoPlayerAspectRatio: VideoPlayerAspectRatio
        get() = VideoPlayerAspectRatio.fromValue(
            sp.getInt(KEY.VIDEO_PLAYER_ASPECT_RATIO.name, VideoPlayerAspectRatio.ORIGINAL.value)
        )
        set(value) = sp.edit().putInt(KEY.VIDEO_PLAYER_ASPECT_RATIO.name, value.value).apply()

    enum class UiTimeShowMode(val value: Int) {
        HIDDEN(0),
        ALWAYS(1),
        EVERY_HOUR(2),
        HALF_HOUR(3);

        companion object {
            fun fromValue(value: Int): UiTimeShowMode {
                return entries.firstOrNull { it.value == value } ?: ALWAYS
            }
        }
    }

    enum class AppDeviceDisplayType(val value: Int) {
        LEANBACK(0),
        MOBILE(1),
        PAD(2);

        companion object {
            fun fromValue(value: Int): AppDeviceDisplayType {
                return entries.firstOrNull { it.value == value } ?: LEANBACK
            }
        }
    }

    enum class VideoPlayerAspectRatio(val value: Int) {
        ORIGINAL(0),
        SIXTEEN_NINE(1),
        FOUR_THREE(2),
        AUTO(3);

        companion object {
            fun fromValue(value: Int): VideoPlayerAspectRatio {
                return entries.firstOrNull { it.value == value } ?: ORIGINAL
            }
        }
    }
}
