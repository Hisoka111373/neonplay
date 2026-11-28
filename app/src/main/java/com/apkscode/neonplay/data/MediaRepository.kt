package com.apkscode.neonplay.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaRepository {

    private val thumbCache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadAll(context: Context): Pair<List<MediaEntry>, List<MediaEntry>> =
        withContext(Dispatchers.IO) {
            loadVideos(context) to loadAudio(context)
        }

    suspend fun loadVideos(context: Context): List<MediaEntry> = withContext(Dispatchers.IO) {
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )
        if (Build.VERSION.SDK_INT >= 29) {
            projection += MediaStore.Video.Media.RELATIVE_PATH
        }
        val result = ArrayList<MediaEntry>()
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection.toTypedArray(),
                "${MediaStore.Video.Media.DURATION} > 0",
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val pathCol = if (Build.VERSION.SDK_INT >= 29) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "video_$id"
                    val relativePath = if (pathCol >= 0) cursor.getString(pathCol) ?: "" else ""
                    val folderName = if (bucketNameCol >= 0) cursor.getString(bucketNameCol).orEmpty() else ""
                    val folderDisplayName = folderName.ifBlank {
                        relativePath.trimEnd('/').substringAfterLast('/').ifBlank { "VIDEOS" }
                    }
                    val folderId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else ""
                    result += MediaEntry(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                            ?: name.substringBeforeLast('.'),
                        artist = "",
                        album = "",
                        durationMs = cursor.getLong(durCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAdded = cursor.getLong(dateCol) * 1000L,
                        mimeType = cursor.getString(mimeCol) ?: "video/mp4",
                        isVideo = true,
                        width = cursor.getInt(wCol),
                        height = cursor.getInt(hCol),
                        relativePath = relativePath,
                        displayName = name,
                        bucketId = folderId.ifBlank { folderDisplayName },
                        bucketDisplayName = folderDisplayName,
                    )
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        result
    }

    suspend fun loadAudio(context: Context): List<MediaEntry> = withContext(Dispatchers.IO) {
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
        )
        if (Build.VERSION.SDK_INT >= 29) {
            projection += MediaStore.Audio.Media.RELATIVE_PATH
        }
        val result = ArrayList<MediaEntry>()
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection.toTypedArray(),
                "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} = 'audio/mpeg') " +
                    "AND ${MediaStore.Audio.Media.DURATION} > 5000",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val pathCol = if (Build.VERSION.SDK_INT >= 29) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "audio_$id"
                    val artist = cursor.getString(artistCol)
                        ?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "ARTISTA DESCONOCIDO"
                    result += MediaEntry(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                        title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                            ?: name.substringBeforeLast('.'),
                        artist = artist,
                        album = cursor.getString(albumCol)?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "",
                        durationMs = cursor.getLong(durCol),
                        sizeBytes = cursor.getLong(sizeCol),
                        dateAdded = cursor.getLong(dateCol) * 1000L,
                        mimeType = cursor.getString(mimeCol) ?: "audio/mpeg",
                        isVideo = false,
                        relativePath = if (pathCol >= 0) cursor.getString(pathCol) ?: "" else "",
                        displayName = name,
                    )
                }
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        result
    }

    suspend fun findSubtitle(context: Context, entry: MediaEntry): Pair<Uri, String>? =
        withContext(Dispatchers.IO) {
            if (!entry.isVideo || Build.VERSION.SDK_INT < 29) return@withContext null
            val base = entry.displayName.substringBeforeLast('.', entry.displayName)
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.RELATIVE_PATH,
            )
            try {
                context.contentResolver.query(
                    collection,
                    projection,
                    "${MediaStore.Files.FileColumns.RELATIVE_PATH} LIKE ? AND " +
                        "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                    arrayOf("%${entry.relativePath}%", "$base%"),
                    null,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameCol) ?: continue
                        val lower = name.lowercase()
                        val mime = when {
                            lower.endsWith(".srt") -> "application/x-subrip"
                            lower.endsWith(".vtt") -> "text/vtt"
                            lower.endsWith(".ssa") || lower.endsWith(".ass") -> "text/x-ssa"
                            else -> continue
                        }
                        val id = cursor.getLong(idCol)
                        return@withContext ContentUris.withAppendedId(collection, id) to mime
                    }
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun findLyrics(context: Context, entry: MediaEntry): Pair<Uri, String>? =
        withContext(Dispatchers.IO) {
            if (entry.isVideo || Build.VERSION.SDK_INT < 29) return@withContext null
            val base = entry.displayName.substringBeforeLast('.', entry.displayName)
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
            )
            try {
                context.contentResolver.query(
                    collection,
                    projection,
                    "${MediaStore.Files.FileColumns.RELATIVE_PATH} LIKE ? AND " +
                        "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                    arrayOf("%${entry.relativePath}%", "$base%"),
                    null,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(nameCol) ?: continue
                        if (!name.lowercase().endsWith(".lrc")) continue
                        val id = cursor.getLong(idCol)
                        return@withContext ContentUris.withAppendedId(collection, id) to "text/plain"
                    }
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

    fun loadThumbnail(context: Context, entry: MediaEntry, sizePx: Int = 512): Bitmap? {
        val cacheKey = "${entry.key}@$sizePx"
        thumbCache.get(cacheKey)?.let { return it }
        val bitmap: Bitmap? = try {
            if (entry.isVideo) videoThumbnail(context, entry, sizePx)
            else audioArtwork(context, entry, sizePx)
        } catch (_: Exception) {
            null
        }
        if (bitmap != null) thumbCache.put(cacheKey, bitmap)
        return bitmap
    }

    private fun videoThumbnail(context: Context, entry: MediaEntry, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return context.contentResolver.loadThumbnail(
                    entry.uri,
                    Size(sizePx, sizePx),
                    null,
                )
            } catch (_: Exception) {
            }
        }
        return scaleDown(extractVideoFrame(context, entry), sizePx)
    }

    private fun audioArtwork(context: Context, entry: MediaEntry, sizePx: Int): Bitmap? {
        val embedded = retriever(context, entry) { retriever ->
            retriever.embeddedPicture?.let { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
        if (embedded != null) return scaleDown(embedded, sizePx)
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return context.contentResolver.loadThumbnail(
                    entry.uri,
                    Size(sizePx, sizePx),
                    null,
                )
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun extractVideoFrame(context: Context, entry: MediaEntry): Bitmap? =
        retriever(context, entry) { retriever ->
            val duration = entry.durationMs
            val timeUs = when {
                duration <= 0L -> 1_000_000L
                else -> (duration / 10L * 1_000L).coerceIn(500_000L, 3_000_000L)
            }
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }

    private fun <T> retriever(
        context: Context,
        entry: MediaEntry,
        block: (MediaMetadataRetriever) -> T?,
    ): T? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, entry.uri)
            block(retriever)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun scaleDown(bitmap: Bitmap?, maxSize: Int): Bitmap? {
        if (bitmap == null) return null
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSize) return bitmap
        val ratio = maxSize.toFloat() / longest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    fun cacheSizeHint(): Int = thumbCache.size()

    fun clearCache() = thumbCache.evictAll()

    fun externalNeonDir(isVideo: Boolean): File {
        val public = android.os.Environment.getExternalStoragePublicDirectory(
            if (isVideo) android.os.Environment.DIRECTORY_MOVIES
            else android.os.Environment.DIRECTORY_MUSIC,
        )
        return File(public, "NEONPLAY")
    }
}
