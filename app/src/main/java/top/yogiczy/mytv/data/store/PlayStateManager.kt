package io.github.localtv.data.store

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

    fun loadLastPosition(episode: Episode): Long =
        SP.getLong(positionKey(episode.playbackKey), 0L)

    fun saveLastPosition(episode: Episode, positionMs: Long) {
        SP.putLong(positionKey(episode.playbackKey), positionMs)
    }

    fun clearPlaybackState() {
        SP.remove(KEY_LAST_CHANNEL_IDX)
        SP.remove(KEY_LAST_EPISODE_IDX)
        SP.keys()
            .filter { it.startsWith(POSITION_KEY_PREFIX) }
            .forEach(SP::remove)
    }

    private fun positionKey(filePath: String): String = "$POSITION_KEY_PREFIX${sha256(filePath)}"

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_LAST_CHANNEL_IDX = "last_channel_idx"
        private const val KEY_LAST_EPISODE_IDX = "last_episode_idx"
        private const val POSITION_KEY_PREFIX = "pos_"
    }
}
