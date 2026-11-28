package com.apkscode.neonplay.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apkscode.neonplay.data.LibraryStore
import com.apkscode.neonplay.data.LibraryTab
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.data.MediaRepository
import com.apkscode.neonplay.data.Playlist
import com.apkscode.neonplay.data.SmartRule
import com.apkscode.neonplay.data.SortMode
import com.apkscode.neonplay.playback.PlayerEngine
import com.apkscode.neonplay.ui.theme.CyberPalette
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.util.M3U
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Library : Screen
    data object Player : Screen
    data object Editor : Screen
    data object Settings : Screen
}

data class AccentOption(val name: String, val accent: android.graphics.Color, val accent2: android.graphics.Color)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    val store = LibraryStore(application)
    private val prefs = application.getSharedPreferences("neonplay_ui", Context.MODE_PRIVATE)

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

    var accentIndex by mutableIntStateOf(prefs.getInt(KEY_ACCENT, 0))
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

    private val accentValues = listOf(
        Triple("CIAN", Neon.Cyan, Neon.Magenta),
        Triple("MAGENTA", Neon.Magenta, Neon.Cyan),
        Triple("ÁCIDO", Neon.Lime, Neon.Cyan),
        Triple("SOLAR", Neon.Yellow, Neon.Magenta),
        Triple("ULTRA", Neon.Purple, Neon.Cyan),
        Triple("ÁMBAR", Neon.Orange, Neon.Magenta),
    )

    val palette: CyberPalette
        get() = accentValues[accentIndex.coerceIn(accentValues.indices)].let { (_, a, b) ->
            CyberPalette(
                accent = a,
                accent2 = b,
                scanlines = scanlines,
                grid = showGrid,
                hud = _hud.value,
                glow = _glow.value,
            )
        }

    val accentNames: List<String> get() = accentValues.map { it.first }

    fun setAccent(index: Int) {
        accentIndex = index.coerceIn(accentValues.indices)
        prefs.edit().putInt(KEY_ACCENT, accentIndex).apply()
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

    private companion object {
        const val KEY_ACCENT = "accent"
        const val KEY_SCANLINES = "scanlines"
        const val KEY_GRID = "grid"
        const val KEY_HUD = "hud"
        const val KEY_GESTURES = "gestures"
        const val KEY_GLOW = "glow"
    }
}
