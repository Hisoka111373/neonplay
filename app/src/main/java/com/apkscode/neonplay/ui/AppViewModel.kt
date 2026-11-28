package com.apkscode.neonplay.ui

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.Color
import com.apkscode.neonplay.data.LibraryStore
import com.apkscode.neonplay.data.LibraryTab
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.data.MediaRepository
import com.apkscode.neonplay.data.Playlist
import com.apkscode.neonplay.data.SmartRule
import com.apkscode.neonplay.data.SortMode
import com.apkscode.neonplay.data.VideoFolder
import com.apkscode.neonplay.playback.PlayerEngine
import com.apkscode.neonplay.ui.theme.CyberPalette
import com.apkscode.neonplay.ui.theme.DarkNeon
import com.apkscode.neonplay.ui.theme.UiAnimation
import com.apkscode.neonplay.util.M3U
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Library : Screen
    data object Player : Screen
    data object Editor : Screen
    data object Settings : Screen
}

data class AccentOption(val name: String, val accent: android.graphics.Color, val accent2: android.graphics.Color)

data class LibraryScrollSnapshot(val anchorKey: String?, val index: Int, val offset: Int)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    val store = LibraryStore(application)
    private val prefs = application.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)

    private val _allVideos = MutableStateFlow<List<MediaEntry>>(emptyList())
    private val _allAudio = MutableStateFlow<List<MediaEntry>>(emptyList())

    private val _videos = MutableStateFlow<List<MediaEntry>>(emptyList())
    val videos: StateFlow<List<MediaEntry>> = _videos.asStateFlow()

    private val _audio = MutableStateFlow<List<MediaEntry>>(emptyList())
    val audio: StateFlow<List<MediaEntry>> = _audio.asStateFlow()

    private val _trashItems = MutableStateFlow<List<MediaEntry>>(emptyList())
    val trashItems: StateFlow<List<MediaEntry>> = _trashItems.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    var screen by mutableStateOf<Screen>(Screen.Library)
        private set
    var tab by mutableStateOf(LibraryTab.VIDEOS)
    var searchQuery by mutableStateOf("")
    var sortMode by mutableStateOf(SortMode.DATE)
    var gridMode by mutableStateOf(true)
    var editorSeed by mutableStateOf<MediaEntry?>(null)
        private set

    private val libraryScroll = mutableMapOf<String, LibraryScrollSnapshot>()

    private val accentValues = listOf(
        Triple("CIAN", DarkNeon.Cyan, DarkNeon.Magenta),
        Triple("MAGENTA", DarkNeon.Magenta, DarkNeon.Cyan),
        Triple("ÁCIDO", DarkNeon.Lime, DarkNeon.Cyan),
        Triple("SOLAR", DarkNeon.Yellow, DarkNeon.Magenta),
        Triple("ULTRA", DarkNeon.Purple, DarkNeon.Cyan),
        Triple("ÁMBAR", DarkNeon.Orange, DarkNeon.Magenta),
        Triple("VERDE", DarkNeon.Verde, DarkNeon.Plata),
        Triple("ROSA", DarkNeon.Rosa, DarkNeon.Nocturno),
    )

    private val accent2Values = listOf(
        "CIAN" to DarkNeon.Magenta,
        "MAGENTA" to DarkNeon.Cyan,
        "ÁCIDO" to DarkNeon.Cyan,
        "SOLAR" to DarkNeon.Magenta,
        "ULTRA" to DarkNeon.Cyan,
        "ÁMBAR" to DarkNeon.Magenta,
        "VERDE" to DarkNeon.Plata,
        "ROSA" to DarkNeon.Nocturno,
    )

    var accentIndex by mutableIntStateOf(prefs.getInt(KEY_ACCENT, 0).coerceIn(accentValues.indices))
        private set
    var accent2Index by mutableIntStateOf(prefs.getInt(KEY_ACCENT2, 0).coerceIn(accent2Values.indices))
        private set
    var uiAnimation by mutableStateOf(readUiAnimation())
        private set
    var animDurationMs by mutableIntStateOf(
        prefs.getInt(KEY_ANIM_DURATION, 200).coerceIn(MIN_ANIM_DURATION_MS, MAX_ANIM_DURATION_MS),
    )
        private set
    var scanlines by mutableStateOf(prefs.getBoolean(KEY_SCANLINES, true))
        private set
    var showGrid by mutableStateOf(prefs.getBoolean(KEY_GRID, true))
        private set

    private val _hud = MutableStateFlow(prefs.getBoolean(KEY_HUD, true))
    val hud: StateFlow<Boolean> = _hud.asStateFlow()

    private val _gestures = MutableStateFlow(prefs.getBoolean(KEY_GESTURES, true))
    val gestures: StateFlow<Boolean> = _gestures.asStateFlow()

    private val _glow = MutableStateFlow(prefs.getBoolean(KEY_GLOW, true))
    val glow: StateFlow<Boolean> = _glow.asStateFlow()

    var themeMode by mutableIntStateOf(prefs.getInt(KEY_THEME_MODE, 0).coerceIn(0, 2))
        private set

    val videoFolders: StateFlow<List<VideoFolder>> = _videos.map { items ->
        items.groupBy { it.bucketId.ifBlank { it.bucketDisplayName.ifBlank { "ROOT" } } }
            .map { (id, entries) ->
                val name = entries.firstOrNull()?.bucketDisplayName?.takeIf { it.isNotBlank() } ?: "VIDEOS"
                VideoFolder(id, name, entries)
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var videoFoldersShown by mutableStateOf(false)
    var videoFolderId by mutableStateOf<String?>(null)

    val palette: CyberPalette
        get() {
            val primary = accentValues[accentIndex.coerceIn(accentValues.indices)]
            val secondary = accent2Values[accent2Index.coerceIn(accent2Values.indices)].second
            return CyberPalette(
                accent = primary.second,
                accent2 = secondary,
                scanlines = scanlines,
                grid = showGrid,
                hud = _hud.value,
                glow = _glow.value,
                animation = uiAnimation,
                animDurationMs = animDurationMs,
            )
        }

    val accentNames: List<String> get() = accentValues.map { it.first }
    val accent2Names: List<String> get() = accent2Values.map { it.first }
    val accentColorPairs: List<Pair<Color, Color>> get() = accentValues.map { it.second to it.third }
    val accent2Colors: List<Color> get() = accent2Values.map { it.second }

    fun selectThemeMode(mode: Int) {
        themeMode = mode.coerceIn(0, 2)
        prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply()
    }

    fun selectTab(value: LibraryTab) {
        tab = value
        videoFoldersShown = false
        videoFolderId = null
    }

    fun showVideoFolders(show: Boolean) {
        videoFoldersShown = show
        videoFolderId = null
    }

    fun openVideoFolder(id: String) {
        videoFolderId = id
    }

    fun closeVideoFolder() {
        videoFolderId = null
    }

    fun currentVideoFolder(): VideoFolder? = videoFolderId?.let { id ->
        videoFolders.value.firstOrNull { it.id == id }
    }

    fun setAccent(index: Int) {
        accentIndex = index.coerceIn(accentValues.indices)
        prefs.edit().putInt(KEY_ACCENT, accentIndex).apply()
    }

    fun setAccent2(index: Int) {
        accent2Index = index.coerceIn(accent2Values.indices)
        prefs.edit().putInt(KEY_ACCENT2, accent2Index).apply()
    }

    fun updateUiAnimation(value: UiAnimation) {
        uiAnimation = value
        prefs.edit().putString(KEY_UI_ANIMATION, value.name).apply()
    }

    fun updateAnimDurationMs(value: Int) {
        animDurationMs = value.coerceIn(MIN_ANIM_DURATION_MS, MAX_ANIM_DURATION_MS)
        prefs.edit().putInt(KEY_ANIM_DURATION, animDurationMs).apply()
    }

    private fun readUiAnimation(): UiAnimation {
        val stored = prefs.getString(KEY_UI_ANIMATION, UiAnimation.FADE.name) ?: UiAnimation.FADE.name
        return runCatching { UiAnimation.valueOf(stored) }.getOrDefault(UiAnimation.FADE)
    }

    fun updateScanlines(enabled: Boolean) {
        scanlines = enabled
        prefs.edit().putBoolean(KEY_SCANLINES, enabled).apply()
    }

    fun updateGrid(enabled: Boolean) {
        showGrid = enabled
        prefs.edit().putBoolean(KEY_GRID, enabled).apply()
    }

    fun updateHud(enabled: Boolean) {
        _hud.value = enabled
        prefs.edit().putBoolean(KEY_HUD, enabled).apply()
    }

    fun updateGestures(enabled: Boolean) {
        _gestures.value = enabled
        prefs.edit().putBoolean(KEY_GESTURES, enabled).apply()
    }

    fun updateGlow(enabled: Boolean) {
        _glow.value = enabled
        prefs.edit().putBoolean(KEY_GLOW, enabled).apply()
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val (videosList, audioList) = MediaRepository.loadAll(getApplication())
                _allVideos.value = videosList
                _allAudio.value = audioList
                applyTrashFilter()
                _error.value = null
            } catch (e: Exception) {
                _error.value = "ERROR AL LEER LA BIBLIOTECA: ${e.message ?: "DESCONOCIDO"}"
            } finally {
                _loading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    private fun applyTrashFilter() {
        val trash = store.trash.value
        _videos.value = _allVideos.value.filterNot { it.key in trash }
        _audio.value = _allAudio.value.filterNot { it.key in trash }
        _trashItems.value = (_allVideos.value + _allAudio.value).filter { it.key in trash }
    }

    fun moveToTrash(entries: Collection<MediaEntry>) {
        store.moveToTrash(entries.map { it.key })
        applyTrashFilter()
    }

    fun restoreFromTrash(entries: Collection<MediaEntry>) {
        store.removeFromTrash(entries.map { it.key })
        applyTrashFilter()
    }

    fun emptyTrash() {
        val keys = _trashItems.value.map { it.key }
        store.removeFromTrash(keys)
        applyTrashFilter()
    }

    fun onDeleteApproved(uris: Collection<Uri>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            uris.forEach { uri ->
                runCatching {
                    getApplication<Application>().contentResolver.delete(uri, null, null)
                }
            }
        }
        store.removeFromTrash(uris.map { it.toString() })
        refresh()
    }

    fun libraryScrollKey(): String =
        "${tab.name}|${gridMode}|${searchQuery.trim().lowercase()}|${sortMode.name}|" +
            "${videoFoldersShown}|${videoFolderId ?: "-"}"

    fun saveLibraryScroll(key: String, snapshot: LibraryScrollSnapshot) {
        libraryScroll[key] = snapshot
    }

    fun consumeLibraryScroll(key: String): LibraryScrollSnapshot? = libraryScroll.remove(key)

    fun hasLibraryScroll(key: String): Boolean = libraryScroll.containsKey(key)

    fun play(entries: List<MediaEntry>, index: Int) {
        if (entries.isEmpty()) return
        val safeIndex = index.coerceIn(entries.indices)
        store.registerPlay(listOf(entries[safeIndex].key))
        PlayerEngine.play(getApplication(), entries, safeIndex)
        screen = Screen.Player
    }

    fun playEntry(entry: MediaEntry) {
        play(listOf(entry), 0)
    }

    fun playPlaylist(entries: List<MediaEntry>, shuffle: Boolean = false) {
        if (entries.isEmpty()) return
        store.registerPlay(listOf(entries.first().key))
        PlayerEngine.play(getApplication(), entries, 0)
        if (shuffle) PlayerEngine.toggleShuffle()
        screen = Screen.Player
    }

    fun openPlayer() {
        if (PlayerEngine.state.value.mediaKey != null) screen = Screen.Player
    }

    fun openEditor(entry: MediaEntry? = null) {
        PlayerEngine.pause()
        editorSeed = entry
        screen = Screen.Editor
    }

    fun consumeEditorSeed(): MediaEntry? {
        val seed = editorSeed
        editorSeed = null
        return seed
    }

    fun openSettings() {
        screen = Screen.Settings
    }

    fun navigateBack() {
        when (screen) {
            Screen.Player -> {
                if (PlayerEngine.currentEntry()?.isVideo == true) PlayerEngine.pause()
                screen = Screen.Library
            }
            Screen.Editor -> {
                screen = Screen.Library
                refresh()
            }
            Screen.Settings -> screen = Screen.Library
            Screen.Library -> Unit
        }
    }

    fun allMedia(): List<MediaEntry> = _videos.value + _audio.value

    fun findEntries(keys: Collection<String>): List<MediaEntry> {
        if (keys.isEmpty()) return emptyList()
        val map = allMedia().associateBy { it.key }
        return keys.mapNotNull { map[it] }
    }

    fun findEntry(key: String?): MediaEntry? {
        if (key == null) return null
        return _videos.value.firstOrNull { it.key == key }
            ?: _audio.value.firstOrNull { it.key == key }
    }

    fun resolvePlaylist(playlist: Playlist): List<MediaEntry> = when (playlist.rule) {
        SmartRule.NONE -> findEntries(playlist.keys)
        SmartRule.RECENT -> allMedia().sortedByDescending { it.dateAdded }.take(50)
        SmartRule.MOST_PLAYED -> allMedia().sortedByDescending {
            store.stats.value[it.key]?.count ?: 0
        }.take(50)
        SmartRule.FAVORITES -> allMedia().filter { it.key in store.favorites.value }
        SmartRule.VIDEOS -> _videos.value
        SmartRule.MUSIC -> _audio.value
    }

    fun exportM3U(playlist: Playlist): String = M3U.export(resolvePlaylist(playlist))

    fun importM3U(raw: String): Int {
        val parsed = M3U.parse(raw)
        if (parsed.isEmpty()) return 0
        val media = allMedia()
        val byPath = media.associateBy { "${it.relativePath.trimEnd('/')}/${it.displayName}".lowercase() }
        val byName = media.associateBy { it.displayName.lowercase() }
        val keys = parsed.mapNotNull { item ->
            val location = item.location.lowercase()
            byPath[location] ?: byName[location.substringAfterLast('/')]
        }.map { it.key }.distinct()
        if (keys.isEmpty()) return 0
        val playlist = store.createPlaylist("M3U ${parsed.size}")
        store.addToPlaylist(playlist.id, keys)
        return keys.size
    }

    companion object {
        const val PREFS_UI = "neonplay_ui"
        const val KEY_THEME_MODE = "theme_mode"

        fun preferredDark(context: Context): Boolean {
            val mode = context.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
                .getInt(KEY_THEME_MODE, 0).coerceIn(0, 2)
            return when (mode) {
                1 -> true
                2 -> false
                else -> context.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            }
        }

        const val KEY_ACCENT = "accent"
        const val KEY_ACCENT2 = "accent2"
        const val KEY_UI_ANIMATION = "ui_animation"
        const val KEY_ANIM_DURATION = "anim_duration_ms"
        const val KEY_SCANLINES = "scanlines"
        const val KEY_GRID = "grid"
        const val KEY_HUD = "hud"
        const val KEY_GESTURES = "gestures"
        const val KEY_GLOW = "glow"
        const val MIN_ANIM_DURATION_MS = 80
        const val MAX_ANIM_DURATION_MS = 250
    }
}
