package com.apkscode.neonplay.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAdded: Long,
    val mimeType: String,
    val isVideo: Boolean,
    val width: Int = 0,
    val height: Int = 0,
    val relativePath: String = "",
    val displayName: String = "",
) {
    val key: String get() = uri.toString()
    val aspect: Float
        get() = if (width > 0 && height > 0) width.toFloat() / height.toFloat() else 16f / 9f
    val subtitle: String
        get() = when {
            isVideo && width > 0 && height > 0 -> "${width}x${height}"
            !isVideo && artist.isNotBlank() -> artist
            else -> displayName.substringAfterLast('.', "").uppercase()
        }
}

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val keys: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
)

enum class LibraryTab { VIDEOS, MUSIC, FAVORITES, LISTS, TRASH }

enum class SortMode(val label: String) {
    DATE("RECIENTES"),
    NAME("NOMBRE"),
    DURATION("DURACIÓN"),
    SIZE("TAMAÑO"),
}

enum class AspectMode(val label: String) {
    FIT("AJUSTAR"),
    FILL("RELLENAR"),
    ZOOM("ZOOM"),
    STRETCH("ESTIRAR"),
}
