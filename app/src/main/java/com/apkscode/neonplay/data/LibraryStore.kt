package com.apkscode.neonplay.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LibraryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet(),
    )
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _trash = MutableStateFlow(
        prefs.getStringSet(KEY_TRASH, emptySet())?.toSet() ?: emptySet(),
    )
    val trash: StateFlow<Set<String>> = _trash.asStateFlow()

    private val _playlists = MutableStateFlow(readPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    fun isFavorite(key: String): Boolean = key in _favorites.value

    fun toggleFavorite(key: String) {
        val next = _favorites.value.toMutableSet()
        if (!next.add(key)) next.remove(key)
        _favorites.value = next
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    }

    fun moveToTrash(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val next = _trash.value + keys.toSet()
        _trash.value = next
        prefs.edit().putStringSet(KEY_TRASH, next).apply()
    }

    fun removeFromTrash(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val next = _trash.value - keys.toSet()
        _trash.value = next
        prefs.edit().putStringSet(KEY_TRASH, next).apply()
    }

    fun clearTrash() {
        _trash.value = emptySet()
        prefs.edit().remove(KEY_TRASH).apply()
    }

    fun createPlaylist(name: String): Playlist {
        val clean = name.trim().ifBlank { "LISTA NEÓN" }
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = clean,
            keys = emptyList(),
            createdAt = System.currentTimeMillis(),
        )
        _playlists.value = _playlists.value + playlist
        persistPlaylists()
        return playlist
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        persistPlaylists()
    }

    fun renamePlaylist(id: String, name: String) {
        _playlists.value = _playlists.value.map {
            if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }) else it
        }
        persistPlaylists()
    }

    fun addToPlaylist(id: String, keys: Collection<String>) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id != id) playlist
            else playlist.copy(keys = (playlist.keys + keys).distinct())
        }
        persistPlaylists()
    }

    fun removeFromPlaylist(id: String, key: String) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id != id) playlist else playlist.copy(keys = playlist.keys - key)
        }
        persistPlaylists()
    }

    fun moveInPlaylist(id: String, from: Int, to: Int) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id != id) return@map playlist
            val list = playlist.keys.toMutableList()
            if (from !in list.indices || to !in list.indices) return@map playlist
            val item = list.removeAt(from)
            list.add(to, item)
            playlist.copy(keys = list)
        }
        persistPlaylists()
    }

    private fun persistPlaylists() {
        val array = JSONArray()
        _playlists.value.forEach { playlist ->
            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("createdAt", playlist.createdAt)
                    put("keys", JSONArray(playlist.keys))
                },
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, array.toString()).apply()
    }

    private fun readPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val keys = obj.optJSONArray("keys") ?: JSONArray()
                    add(
                        Playlist(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            name = obj.optString("name", "LISTA NEÓN"),
                            keys = buildList {
                                for (j in 0 until keys.length()) add(keys.getString(j))
                            },
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS = "neonplay_library"
        const val KEY_FAVORITES = "favorites"
        const val KEY_TRASH = "trash"
        const val KEY_PLAYLISTS = "playlists"
    }
}
