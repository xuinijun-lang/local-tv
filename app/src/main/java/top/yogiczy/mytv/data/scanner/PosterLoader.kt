package io.github.localtv.data.scanner

import android.content.Context
import io.github.localtv.data.entities.Channel
import java.io.File

class PosterLoader(context: Context) {
    private val thumbnailGenerator = ThumbnailGenerator(context)

    fun loadPoster(channel: Channel): ImageSource {
        findLocalPoster(channel.folderPath)?.let {
            return ImageSource.File(it)
        }

        val firstEpisode = channel.episodes.firstOrNull()
        if (firstEpisode != null) {
            val thumbnailPath = thumbnailGenerator.generate(firstEpisode.filePath)
            if (thumbnailPath != null) return ImageSource.VideoFrame(thumbnailPath)
        }

        return ImageSource.Placeholder
    }

    fun loadPosterPath(channel: Channel): String? =
        when (val source = loadPoster(channel)) {
            is ImageSource.File -> source.path
            is ImageSource.VideoFrame -> source.path
            ImageSource.Placeholder -> null
        }

    private fun findLocalPoster(folderPath: String): String? {
        val folder = File(folderPath)
        return posterNames
            .map { File(folder, it) }
            .firstOrNull { it.exists() && it.isFile && it.canRead() }
            ?.absolutePath
    }

    companion object {
        private val posterNames = listOf(
            "poster.jpg",
            "poster.png",
            "folder.jpg",
            "folder.png",
            "cover.jpg",
            "cover.png",
            "海报.jpg",
            "海报.png",
            "封面.jpg",
            "封面.png",
        )
    }
}

sealed interface ImageSource {
    data class File(val path: String) : ImageSource
    data class VideoFrame(val path: String) : ImageSource
    data object Placeholder : ImageSource
}
