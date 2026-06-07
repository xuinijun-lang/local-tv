package io.github.localtv.data.entities

import androidx.compose.runtime.Immutable

@Immutable
data class Channel(
    val name: String = "",
    val folderPath: String = "",
    val posterPath: String? = null,
    val episodes: List<Episode> = emptyList(),
) {
    companion object {
        val EMPTY = Channel()

        val EXAMPLE = Channel(
            name = "示例剧",
            folderPath = "/storage/emulated/0/LocalTV/示例剧",
            episodes = List(10) { index ->
                Episode(
                    filePath = "/storage/emulated/0/LocalTV/示例剧/S01E${(index + 1).toString().padStart(2, '0')}.mp4",
                    fileName = "S01E${(index + 1).toString().padStart(2, '0')}.mp4",
                    displayName = "第${index + 1}集",
                    seasonNumber = 1,
                    episodeNumber = index + 1,
                )
            },
        )
    }
}

@Immutable
data class Episode(
    val filePath: String = "",
    val playbackKey: String = filePath,
    val fileName: String = "",
    val displayName: String = "",
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val fileSize: Long = 0L,
    val duration: Long = 0L,
    val lastPosition: Long = 0L,
) {
    companion object {
        val EMPTY = Episode()
    }
}

val Channel.episodeCount: Int
    get() = episodes.size

fun List<Channel>.channelIdx(channel: Channel): Int =
    indexOfFirst { it.folderPath == channel.folderPath }

fun List<Channel>.channelByNumber(channelNo: Int): Channel? =
    getOrNull(channelNo - 1)
