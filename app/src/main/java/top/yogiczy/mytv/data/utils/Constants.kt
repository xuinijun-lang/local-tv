package io.github.localtv.data.utils

/**
 * 常量
 */
object Constants {
    /**
     * 应用 标题
     */
    const val APP_TITLE = "我的U盘电视"

    /**
     * 应用 代码仓库
     */
    const val APP_REPO = "https://github.com/outmanwt/local-tv"

    /**
     * 播放器 userAgent
     */
    const val VIDEO_PLAYER_USER_AGENT = "ExoPlayer"

    /**
     * 日志历史最大保留条数
     */
    const val LOG_HISTORY_MAX_SIZE = 50

    /**
     * 播放器加载超时
     */
    const val VIDEO_PLAYER_LOAD_TIMEOUT = 1000L * 15

    /**
     * 界面 超时未操作自动关闭界面
     */
    const val UI_SCREEN_AUTO_CLOSE_DELAY = 1000L * 15

    /**
     * 界面 时间显示前后范围
     */
    const val UI_TIME_SHOW_RANGE = 1000L * 30

    /**
     * 界面 临时面板界面显示时间
     */
    const val UI_TEMP_PANEL_SCREEN_SHOW_DURATION = 1500L

    /**
     * USB 扫描重试间隔
     */
    const val USB_SCAN_RETRY_INTERVAL = 1000L * 5

    /**
     * USB 扫描重试最大时长
     */
    const val USB_SCAN_RETRY_MAX_DURATION = 1000L * 60

    /**
     * USB 已检测到但目录未就绪时的扫描重试最大时长
     */
    const val USB_SCAN_EMPTY_RETRY_MAX_DURATION = 1000L * 30
}
