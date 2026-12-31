package io.github.localtv.data.store

import android.util.Log
import java.security.MessageDigest
import io.github.localtv.data.entities.Episode
import io.github.localtv.ui.utils.SP

class PlayStateManager {
    fun loadLastChannelIndex(): Int = SP.getInt(KEY_LAST_CHANNEL_IDX, 0)

    fun saveLastChannelIndex(index: Int) {
        SP.putInt(KEY_LAST_CHANNEL_IDX, index)
    }

    fun loadLastEpisodeIndex(): Int = SP.getInt(KEY_LAST_EPISODE_IDX, 0)

    fun saveLastEpisodeIndex(index: Int) {
        SP.putInt(KEY_LAST_EPISODE_IDX, index)
    }

    /** 按频道（建议传 channel.folderPath，为空时退回 channel.name）读取上次观看的集数下标 */
    fun loadChannelEpisodeIndex(channelKey: String, episodeCount: Int = Int.MAX_VALUE): Int {
        if (channelKey.isBlank() || episodeCount <= 0) return 0
        val key = channelEpisodeKey(channelKey)
        val saved = SP.getInt(key, -1)
        Log.d(TAG, "LOAD chKey=$channelKey spKey=$key count=$episodeCount saved=$saved")
        if (saved < 0) return 0
        return saved.coerceIn(0, episodeCount - 1)
    }

    /** 按频道保存上次观看的集数下标，并同步一份全局兜底 */
    fun saveChannelEpisodeIndex(channelKey: String, index: Int) {
        val safeIndex = index.coerceAtLeast(0)
        saveLastEpisodeIndex(safeIndex)
        if (channelKey.isNotBlank()) {
            val key = channelEpisodeKey(channelKey)
            Log.d(TAG, "SAVE chKey=$channelKey spKey=$key idx=$safeIndex")
            SP.putInt(key, safeIndex)
        }
    }

    fun loadLastPosition(episode: Episode): Long =
        SP.getLong(positionKey(episode.playbackKey), 0L)

    fun saveLastPosition(episode: Episode, positionMs: Long) {
        SP.putLong(positionKey(episode.playbackKey), positionMs)
    }

    fun clearPlaybackState() {
        SP.remove(KEY_LAST_CHANNEL_IDX)
        SP.remove(KEY_LAST_EPISODE_IDX)
        SP.keys()
            .filter { it.startsWith(POSITION_KEY_PREFIX) || it.startsWith(CHANNEL_EP_KEY_PREFIX) }
            .forEach(SP::remove)
    }

    private fun channelEpisodeKey(channelKey: String): String =
        "$CHANNEL_EP_KEY_PREFIX${sha256(channelKey)}"

    private fun positionKey(filePath: String): String = "$POSITION_KEY_PREFIX${sha256(filePath)}"

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "PlayStateManager"
        private const val KEY_LAST_CHANNEL_IDX = "last_channel_idx"
        private const val KEY_LAST_EPISODE_IDX = "last_episode_idx"
        private const val CHANNEL_EP_KEY_PREFIX = "ch_ep_"
        private const val POSITION_KEY_PREFIX = "pos_"
    }
}
