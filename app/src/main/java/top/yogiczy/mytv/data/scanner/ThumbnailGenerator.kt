package io.github.localtv.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.github.localtv.utils.Loggable
import java.io.File
import java.security.MessageDigest

class ThumbnailGenerator(context: Context) : Loggable("ThumbnailGenerator") {
    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.cacheDir, "video_thumbnails").apply { mkdirs() }

    fun generate(videoPath: String): String? {
        val target = File(cacheDir, "${sha256(videoPath)}.jpg")
        if (target.exists() && target.length() > 0L) return target.absolutePath

        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(appContext, videoPath.toMediaUri())
                val bitmap = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return null

                target.outputStream().use { output ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
                }
                bitmap.recycle()
            } finally {
                retriever.release()
            }
            target.absolutePath
        }.onFailure {
            log.w("生成视频缩略图失败: $videoPath", it)
        }.getOrNull()
    }

    fun clearCache() {
        cacheDir.listFiles().orEmpty().forEach { file ->
            if (!file.delete()) {
                log.w("删除缩略图缓存失败: ${file.absolutePath}")
            }
        }
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun String.toMediaUri(): Uri =
        Uri.parse(this).takeIf { it.scheme != null } ?: Uri.fromFile(File(this))
}
