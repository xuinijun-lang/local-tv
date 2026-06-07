package io.github.localtv

import android.content.Context
import java.io.File

/**
 * 应用全局变量
 */
object AppGlobal {
    lateinit var context: Context

    /**
     * 缓存目录
     */
    lateinit var cacheDir: File
}
