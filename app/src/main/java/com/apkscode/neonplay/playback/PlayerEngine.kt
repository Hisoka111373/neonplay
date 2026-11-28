package com.apkscode.neonplay.playback

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.exoplayer.ExoPlayer
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.data.MediaRepository
import com.apkscode.neonplay.util.LrcParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val speed: Float = 1f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val volume: Float = 1f,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val audioSessionId: Int = 0,
    val cues: List<String> = emptyList(),
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isVideo: Boolean = false,
    val mediaKey: String? = null,
    val error: String? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val sleepTimerEndMs: Long? = null,
    val sleepTimerRemainingMs: Long = 0L,
    val lyrics: List<String> = emptyList(),
    val lyricTimes: List<Long> = emptyList(),
    val lyricIndex: Int = -1,
)

object PlayerEngine {

    private var appContext: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private var sleepJob: Job? = null
    private var lyricJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    lateinit var player: ExoPlayer
        private set

    var queue: List<MediaEntry> = emptyList()
        private set
    var currentIndex: Int = 0
        private set

    val isInitialized: Boolean get() = ::player.isInitialized

    fun init(context: Context) {
        if (::player.isInitialized) return
        appContext = context.applicationContext
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        player = ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()
        player.addListener(listener)
        startTicker()
    }

    fun currentEntry(): MediaEntry? {
        val key = _state.value.mediaKey ?: return null
        return queue.firstOrNull { it.key == key }
    }

    private fun loadLyrics(context: Context, entry: MediaEntry) {
        lyricJob?.cancel()
        _state.update { it.copy(lyrics = emptyList(), lyricTimes = emptyList(), lyricIndex = -1) }
        if (entry.isVideo) return
        lyricJob = scope.launch {
            val found = withContext(Dispatchers.IO) {
                MediaRepository.findLyrics(context, entry)
            } ?: return@launch
            val raw = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(found.first)?.bufferedReader()?.use { it.readText() }
            } ?: return@launch
            val parsed = LrcParser.parse(raw)
            if (_state.value.mediaKey == entry.key) {
                _state.update {
                    it.copy(
                        lyrics = parsed.map { line -> line.text },
                        lyricTimes = parsed.map { line -> line.timeMs },
                    )
                }
            }
        }
    }

    fun play(context: Context, items: List<MediaEntry>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        init(context)
        queue = items
        currentIndex = startIndex.coerceIn(items.indices)
        val current = items[currentIndex]
        _state.update {
            it.copy(
                isBuffering = true,
                error = null,
                cues = emptyList(),
                mediaKey = current.key,
                title = current.title,
                artist = current.artist,
                album = current.album,
                isVideo = current.isVideo,
                videoWidth = if (current.isVideo) current.width else 0,
                videoHeight = if (current.isVideo) current.height else 0,
            )
        }
        loadLyrics(context, current)
        scope.launch {
            val mediaItems = buildMediaItems(context, items)
            player.setMediaItems(mediaItems, currentIndex, 0L)
            player.prepare()
            player.playWhenReady = true
            _state.update { it.copy(isBuffering = true) }
        }
    }

    fun playEntry(context: Context, entry: MediaEntry) {
        play(context, listOf(entry), 0)
    }

    fun enqueueNext(context: Context, entry: MediaEntry) {
        if (!::player.isInitialized) {
            playEntry(context, entry)
            return
        }
        val insertion = (player.currentMediaItemIndex + 1).coerceAtLeast(0)
        player.addMediaItem(insertion, simpleMediaItem(entry))
        val mutable = queue.toMutableList()
        val queueIndex = (mutable.indexOfFirst { it.key == _state.value.mediaKey } + 1)
            .coerceIn(0, mutable.size)
        mutable.add(queueIndex, entry)
        queue = mutable
        _state.update { it.copy(hasNext = player.hasNextMediaItem()) }
    }

    fun toggle() {
        if (!::player.isInitialized) return
        when (player.playbackState) {
            Player.STATE_ENDED -> {
                player.seekTo(0, 0L)
                player.play()
            }
            Player.STATE_IDLE -> {
                player.prepare()
                player.play()
            }
            else -> if (player.isPlaying) player.pause() else player.play()
        }
    }

    fun playIfPaused() {
        if (::player.isInitialized && !player.isPlaying) player.play()
    }

    fun pause() {
        if (::player.isInitialized) player.pause()
    }

    fun seekTo(ms: Long) {
        if (!::player.isInitialized) return
        player.seekTo(ms.coerceIn(0L, player.duration.coerceAtLeast(0L)))
        updatePosition()
    }

    fun seekBy(deltaMs: Long) {
        if (!::player.isInitialized) return
        seekTo(player.currentPosition + deltaMs)
    }

    fun next() {
        if (!::player.isInitialized) return
        if (player.hasNextMediaItem()) player.seekToNextMediaItem() else player.seekTo(0, 0L)
    }

    fun previous() {
        if (!::player.isInitialized) return
        if (player.currentPosition > 3_000L) player.seekTo(0L) else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
        }
    }

    fun playQueueIndex(index: Int) {
        if (!::player.isInitialized) return
        if (index in 0 until player.mediaItemCount) {
            player.seekTo(index, 0L)
            player.play()
        }
    }

    fun removeQueueIndex(index: Int) {
        if (!::player.isInitialized) return
        if (index !in 0 until player.mediaItemCount) return
        if (player.mediaItemCount <= 1 || index == player.currentMediaItemIndex) return
        val key = queue.getOrNull(index)?.key
        player.removeMediaItem(index)
        if (key != null) queue = queue.filterNot { it.key == key }
        currentIndex = player.currentMediaItemIndex
        _state.update {
            it.copy(
                hasPrevious = player.hasPreviousMediaItem(),
                hasNext = player.hasNextMediaItem(),
            )
        }
    }

    fun moveQueueIndex(from: Int, to: Int) {
        if (!::player.isInitialized) return
        if (from !in 0 until player.mediaItemCount || to !in 0 until player.mediaItemCount) return
        if (from == to) return
        player.moveMediaItem(from, to)
        val mutable = queue.toMutableList()
        if (from in mutable.indices && to in mutable.indices) {
            val item = mutable.removeAt(from)
            mutable.add(to, item)
            queue = mutable
        }
        currentIndex = player.currentMediaItemIndex
        _state.update {
            it.copy(
                hasPrevious = player.hasPreviousMediaItem(),
                hasNext = player.hasNextMediaItem(),
            )
        }
    }

    fun clearUpcoming() {
        if (!::player.isInitialized) return
        for (index in player.mediaItemCount - 1 downTo player.currentMediaItemIndex + 1) {
            player.removeMediaItem(index)
        }
        currentIndex = player.currentMediaItemIndex
        val keep = currentIndex.coerceIn(0, queue.lastIndex)
        queue = queue.take(keep + 1)
        _state.update { it.copy(hasNext = false) }
    }

    fun setSpeed(speed: Float) {
        if (!::player.isInitialized) return
        player.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 4f))
    }

    fun setVolume(volume: Float) {
        if (!::player.isInitialized) return
        player.volume = volume.coerceIn(0f, 1f)
    }

    fun cycleRepeatMode() {
        if (!::player.isInitialized) return
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
    }

    fun toggleShuffle() {
        if (!::player.isInitialized) return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerEndMs = null, sleepTimerRemainingMs = 0L) }
            return
        }
        val end = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndMs = end, sleepTimerRemainingMs = minutes * 60_000L) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            pause()
            _state.update { it.copy(sleepTimerEndMs = null, sleepTimerRemainingMs = 0L) }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun release() {
        sleepJob?.cancel()
        lyricJob?.cancel()
        ticker?.cancel()
        if (::player.isInitialized) player.release()
    }

    private fun startTicker() {
        ticker = scope.launch {
            while (isActive) {
                if (::player.isInitialized && (player.isPlaying || player.playbackState == Player.STATE_READY)) {
                    updatePosition()
                }
                delay(400L)
            }
        }
    }

    private fun updatePosition() {
        if (!::player.isInitialized) return
        val duration = player.duration.takeIf { it > 0 } ?: 0L
        val sleepEnd = _state.value.sleepTimerEndMs
        val position = player.currentPosition.coerceAtLeast(0L)
        val times = _state.value.lyricTimes
        var lyricIndex = -1
        for (i in times.indices) {
            if (times[i] <= position) lyricIndex = i else break
        }
        _state.update {
            it.copy(
                positionMs = position,
                durationMs = duration,
                bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
                sleepTimerRemainingMs = sleepEnd?.let { end ->
                    (end - System.currentTimeMillis()).coerceAtLeast(0L)
                } ?: 0L,
                lyricIndex = lyricIndex,
            )
        }
    }

    private suspend fun buildMediaItems(
        context: Context,
        items: List<MediaEntry>,
    ): List<MediaItem> {
        val subtitles = if (items.size <= 60) {
            withContext(Dispatchers.IO) {
                items.associate { entry ->
                    entry.key to try {
                        MediaRepository.findSubtitle(context, entry)
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        } else {
            emptyMap()
        }
        return items.map { entry ->
            val builder = MediaItem.Builder()
                .setUri(entry.uri)
                .setMediaId(entry.key)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.title)
                        .setArtist(if (entry.isVideo) "NEONPLAY • VIDEO" else entry.artist)
                        .setAlbumTitle(entry.album)
                        .build(),
                )
            subtitles[entry.key]?.let { (uri, mime) ->
                builder.setSubtitleConfigurations(
                    listOf(
                        MediaItem.SubtitleConfiguration.Builder(uri)
                            .setMimeType(mime)
                            .setLanguage("und")
                            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                            .build(),
                    ),
                )
            }
            builder.build()
        }
    }

    private fun simpleMediaItem(entry: MediaEntry): MediaItem =
        MediaItem.Builder()
            .setUri(entry.uri)
            .setMediaId(entry.key)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(entry.title)
                    .setArtist(if (entry.isVideo) "NEONPLAY • VIDEO" else entry.artist)
                    .setAlbumTitle(entry.album)
                    .build(),
            )
            .build()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            syncService()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    hasPrevious = ::player.isInitialized && player.hasPreviousMediaItem(),
                    hasNext = ::player.isInitialized && player.hasNextMediaItem(),
                )
            }
            if (playbackState == Player.STATE_READY) updatePosition()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            currentIndex = player.currentMediaItemIndex
            val entry = queue.firstOrNull { it.key == mediaItem?.mediaId }
            _state.update {
                it.copy(
                    mediaKey = mediaItem?.mediaId,
                    title = entry?.title ?: mediaItem?.mediaMetadata?.title?.toString().orEmpty(),
                    artist = entry?.artist ?: mediaItem?.mediaMetadata?.artist?.toString().orEmpty(),
                    album = entry?.album ?: mediaItem?.mediaMetadata?.albumTitle?.toString().orEmpty(),
                    isVideo = entry?.isVideo == true,
                    videoWidth = if (entry?.isVideo == true) entry.width else 0,
                    videoHeight = if (entry?.isVideo == true) entry.height else 0,
                    cues = emptyList(),
                    hasPrevious = player.hasPreviousMediaItem(),
                    hasNext = player.hasNextMediaItem(),
                    error = null,
                )
            }
            val context = appContext
            if (entry != null && context != null) {
                loadLyrics(context, entry)
            } else {
                _state.update { it.copy(lyrics = emptyList(), lyricTimes = emptyList(), lyricIndex = -1) }
            }
            updatePosition()
            syncService()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                _state.update {
                    it.copy(
                        videoWidth = (videoSize.width * videoSize.pixelWidthHeightRatio)
                            .toInt().coerceAtLeast(1),
                        videoHeight = videoSize.height.coerceAtLeast(1),
                    )
                }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            _state.update { it.copy(audioSessionId = audioSessionId) }
        }

        override fun onCues(cueGroup: CueGroup) {
            val texts = cueGroup.cues.mapNotNull { cue ->
                cue.text?.toString()?.takeIf { it.isNotBlank() }
            }
            _state.update { it.copy(cues = texts) }
        }

        override fun onVolumeChanged(volume: Float) {
            _state.update { it.copy(volume = volume) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _state.update { it.copy(speed = playbackParameters.speed) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffle = shuffleModeEnabled) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    error = "NO SE PUDO REPRODUCIR: ${error.errorCodeName}",
                    isBuffering = false,
                    isPlaying = false,
                )
            }
        }
    }

    private fun syncService() {
        val context = appContext ?: return
        if (!::player.isInitialized) return
        val entry = queue.firstOrNull { it.key == _state.value.mediaKey } ?: return
        if (entry.isVideo) {
            PlaybackService.stop(context)
        } else {
            PlaybackService.ensureRunning(context)
        }
    }

}
