package io.github.localtv.ui.screens.leanback.main.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.localtv.data.entities.Channel
import io.github.localtv.data.entities.Episode
import io.github.localtv.data.entities.channelIdx
import io.github.localtv.data.store.PlayStateManager
import io.github.localtv.data.utils.Constants
import io.github.localtv.ui.screens.leanback.video.LeanbackVideoPlayerState
import io.github.localtv.ui.screens.leanback.video.rememberLeanbackVideoPlayerState
import io.github.localtv.utils.Loggable

@Stable
class LeanbackMainContentState(
    private val coroutineScope: CoroutineScope,
    private val videoPlayerState: LeanbackVideoPlayerState,
    initialChannelList: List<Channel>,
) : Loggable() {
    private var _currentChannel by mutableStateOf(Channel.EMPTY)
    val currentChannel get() = _currentChannel

    private var _currentEpisodeIdx by mutableIntStateOf(0)
    val currentEpisodeIdx get() = _currentEpisodeIdx

    private var channelList: List<Channel> = emptyList()
    var isPlaying by mutableStateOf(true)
        private set
    private var hasInitializedPlayback = false
    private var lastPersistedEpisodeKey: String? = null
    private var lastPersistedPositionMs = Long.MIN_VALUE

    private val playStateManager = PlayStateManager()
    private val failedEpisodePaths = mutableSetOf<String>()

    private var _isPanelVisible by mutableStateOf(false)
    var isPanelVisible
        get() = _isPanelVisible
        set(value) {
            _isPanelVisible = value
        }

    private var _isSettingsVisible by mutableStateOf(false)
    var isSettingsVisible
        get() = _isSettingsVisible
        set(value) {
            _isSettingsVisible = value
        }

    private var _isTempPanelVisible by mutableStateOf(false)
    var isTempPanelVisible
        get() = _isTempPanelVisible
        set(value) {
            _isTempPanelVisible = value
        }

    init {
        videoPlayerState.onReady {
            failedEpisodePaths.clear()
            coroutineScope.launch {
                val folderPath = _currentChannel.folderPath
                val episodeIdx = _currentEpisodeIdx
                delay(Constants.UI_TEMP_PANEL_SCREEN_SHOW_DURATION)
                if (folderPath == _currentChannel.folderPath && episodeIdx == _currentEpisodeIdx) {
                    _isTempPanelVisible = false
                }
            }
        }

        videoPlayerState.onError {
            skipFailedEpisode()
        }

        videoPlayerState.onCutoff {
            currentEpisodeOrNull()?.let { playEpisode(it, restorePosition = false) }
        }

        videoPlayerState.onEnded {
            playNextAfterEpisodeEnded()
        }

        coroutineScope.launch {
            while (true) {
                delay(POSITION_AUTO_SAVE_INTERVAL_MS)
                saveCurrentPosition()
            }
        }

        updateChannelList(initialChannelList)
    }

    fun changeCurrentChannel(
        channel: Channel,
        episodeIdx: Int? = null,
        restorePosition: Boolean = true,
    ) {
        if (channel.episodes.isEmpty()) return

        saveCurrentPosition(force = true)
        failedEpisodePaths.clear()

        val key = channelKey(channel)
        val resolvedIdx = episodeIdx
            ?.let { ((it % channel.episodes.size) + channel.episodes.size) % channel.episodes.size }
            ?: playStateManager.loadChannelEpisodeIndex(key, channel.episodes.size)

        _isPanelVisible = false
        _isTempPanelVisible = true
        _currentChannel = channel
        _currentEpisodeIdx = resolvedIdx

        playStateManager.saveLastChannelIndex(channelList.channelIdx(channel).coerceAtLeast(0))
        playStateManager.saveChannelEpisodeIndex(key, _currentEpisodeIdx)

        val episode = channel.episodes[_currentEpisodeIdx]
        playEpisode(episode, restorePosition)
    }

    fun updateChannelList(newChannelList: List<Channel>) {
        channelList = newChannelList
        if (channelList.isEmpty()) return

        if (!hasInitializedPlayback || _currentChannel.episodes.isEmpty()) {
            hasInitializedPlayback = true
            val lastChannelIdx = playStateManager.loadLastChannelIndex()
            val initialChannel = channelList.getOrElse(lastChannelIdx) { channelList.first() }
            val savedEpisodeIdx = playStateManager.loadChannelEpisodeIndex(
                channelKey = channelKey(initialChannel),
                episodeCount = initialChannel.episodes.size,
            )
            changeCurrentChannel(
                channel = initialChannel,
                episodeIdx = savedEpisodeIdx,
                restorePosition = true,
            )
            return
        }

        val currentEpisodeKey = currentEpisodeOrNull()?.playbackKey
        val updatedChannel = channelList.firstOrNull { it.folderPath == _currentChannel.folderPath } ?: return
        if (updatedChannel.episodes.isEmpty()) return

        _currentChannel = updatedChannel
        _currentEpisodeIdx = currentEpisodeKey
            ?.let { key -> updatedChannel.episodes.indexOfFirst { it.playbackKey == key } }
            ?.takeIf { it >= 0 }
            ?: playStateManager.loadChannelEpisodeIndex(
                channelKey = channelKey(updatedChannel),
                episodeCount = updatedChannel.episodes.size,
            )
    }

    fun nextChannel(
        episodeIdx: Int? = null,
        restorePosition: Boolean = true,
    ) {
        if (channelList.isEmpty()) return
        val currentIndex = channelList.channelIdx(_currentChannel).coerceAtLeast(0)
        val nextIdx = (currentIndex + 1) % channelList.size
        changeCurrentChannel(channelList[nextIdx], episodeIdx, restorePosition)
    }

    fun prevChannel(
        episodeIdx: Int? = null,
        restorePosition: Boolean = true,
    ) {
        if (channelList.isEmpty()) return
        val currentIndex = channelList.channelIdx(_currentChannel).coerceAtLeast(0)
        val prevIdx = (currentIndex - 1 + channelList.size) % channelList.size
        changeCurrentChannel(channelList[prevIdx], episodeIdx, restorePosition)
    }

    fun nextEpisode() {
        val lastEpisodeIdx = _currentChannel.episodes.lastIndex
        if (lastEpisodeIdx < 0) return

        if (_currentEpisodeIdx >= lastEpisodeIdx) {
            changeCurrentChannel(_currentChannel, episodeIdx = 0, restorePosition = false)
        } else {
            changeCurrentChannel(_currentChannel, episodeIdx = _currentEpisodeIdx + 1)
        }
    }

    fun prevEpisode() {
        if (_currentChannel.episodes.isEmpty()) return

        if (_currentEpisodeIdx <= 0) {
            changeCurrentChannel(_currentChannel, episodeIdx = 0, restorePosition = false)
        } else {
            changeCurrentChannel(_currentChannel, episodeIdx = _currentEpisodeIdx - 1)
        }
    }

    fun changeEpisodeByIdx(episodeIdx: Int) {
        if (_currentChannel.episodes.isEmpty()) return
        changeCurrentChannel(_currentChannel, episodeIdx)
    }

    fun playChannelEpisode(
        channelIndex: Int,
        episodeIndex: Int,
    ) {
        val channel = channelList.getOrNull(channelIndex) ?: return
        if (channel.episodes.isEmpty()) return
        changeCurrentChannel(
            channel = channel,
            episodeIdx = episodeIndex.coerceIn(0, channel.episodes.lastIndex),
            restorePosition = false,
        )
    }

    fun seekTo(positionMs: Long) {
        videoPlayerState.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun pause() {
        videoPlayerState.pause()
        isPlaying = false
    }

    fun play() {
        videoPlayerState.play()
        isPlaying = true
    }

    fun persistPlaybackState() {
        saveCurrentPosition(force = true)
    }

    private fun playEpisode(
        episode: Episode,
        restorePosition: Boolean,
    ) {
        videoPlayerState.prepare(
            Uri.parse(episode.filePath).takeIf { it.scheme != null }?.toString()
                ?: Uri.fromFile(java.io.File(episode.filePath)).toString(),
        )
        isPlaying = true

        if (restorePosition) {
            val position = playStateManager.loadLastPosition(episode)
            if (position > 5_000) {
                log.d("恢复播放进度 ${position}ms: ${episode.playbackKey}")
                videoPlayerState.seekTo(position)
            }
        }

        log.d("播放 ${_currentChannel.name} - ${episode.displayName}: ${episode.filePath}")
    }

    private fun skipFailedEpisode() {
        val failedEpisode = currentEpisodeOrNull() ?: return
        failedEpisodePaths += failedEpisode.filePath

        val episodes = _currentChannel.episodes
        val nextEpisodeIdx = (1 until episodes.size)
            .map { offset -> (_currentEpisodeIdx + offset) % episodes.size }
            .firstOrNull { idx -> episodes[idx].filePath !in failedEpisodePaths }

        if (nextEpisodeIdx == null) {
            log.e("频道 ${_currentChannel.name} 的所有剧集播放失败，停止自动跳集")
            return
        }

        changeEpisodeByIdxAfterError(nextEpisodeIdx)
    }

    private fun playNextAfterEpisodeEnded() {
        val lastEpisodeIdx = _currentChannel.episodes.lastIndex
        if (lastEpisodeIdx < 0) return

        if (_currentEpisodeIdx < lastEpisodeIdx) {
            changeCurrentChannel(
                channel = _currentChannel,
                episodeIdx = _currentEpisodeIdx + 1,
                restorePosition = false,
            )
        } else {
            nextChannel(episodeIdx = 0, restorePosition = false)
        }
    }

    private fun changeEpisodeByIdxAfterError(episodeIdx: Int) {
        if (_currentChannel.episodes.isEmpty()) return

        saveCurrentPosition(force = true)

        _isPanelVisible = false
        _isTempPanelVisible = true
        _currentEpisodeIdx = (episodeIdx + _currentChannel.episodes.size) % _currentChannel.episodes.size

        playStateManager.saveLastChannelIndex(channelList.channelIdx(_currentChannel).coerceAtLeast(0))
        playStateManager.saveChannelEpisodeIndex(channelKey(_currentChannel), _currentEpisodeIdx)

        val episode = _currentChannel.episodes[_currentEpisodeIdx]
        playEpisode(episode, restorePosition = true)
    }

    private fun saveCurrentPosition(force: Boolean = false) {
        val episode = currentEpisodeOrNull() ?: return
        val position = videoPlayerState.currentPosition
        if (position <= 5_000) return

        val episodeKey = episode.playbackKey
        val shouldSkip =
            !force &&
                episodeKey == lastPersistedEpisodeKey &&
                kotlin.math.abs(position - lastPersistedPositionMs) < POSITION_AUTO_SAVE_INTERVAL_MS
        if (shouldSkip) return

        playStateManager.saveLastPosition(episode, position)
        lastPersistedEpisodeKey = episodeKey
        lastPersistedPositionMs = position
    }

    private fun channelKey(channel: Channel): String =
        channel.folderPath.ifBlank { channel.name }

    private fun currentEpisodeOrNull(): Episode? =
        _currentChannel.episodes.getOrNull(_currentEpisodeIdx)

    companion object {
        private const val POSITION_AUTO_SAVE_INTERVAL_MS = 10_000L
    }
}

@Composable
fun rememberLeanbackMainContentState(
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    videoPlayerState: LeanbackVideoPlayerState = rememberLeanbackVideoPlayerState(),
    channelList: List<Channel> = emptyList(),
): LeanbackMainContentState {
    val state = remember(coroutineScope, videoPlayerState) {
        LeanbackMainContentState(
            coroutineScope = coroutineScope,
            videoPlayerState = videoPlayerState,
            initialChannelList = channelList,
        )
    }

    LaunchedEffect(state, channelList) {
        state.updateChannelList(channelList)
    }

    return state
}
