package com.apkscode.neonplay.util

import com.apkscode.neonplay.data.MediaEntry

data class M3uEntry(val title: String, val location: String, val durationSec: Long)

object M3U {
    fun export(entries: List<MediaEntry>): String = buildString {
        append("#EXTM3U\n")
        entries.forEach { entry ->
            val seconds = entry.durationMs / 1000L
            val name = entry.title.ifBlank { entry.displayName }
            append("#EXTINF:$seconds,$name\n")
            append(entry.location())
            append('\n')
        }
    }

    fun parse(raw: String): List<M3uEntry> {
        val result = mutableListOf<M3uEntry>()
        var title = ""
        var duration = 0L
        raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
            when {
                line.startsWith("#EXTINF:") -> {
                    val body = line.substringAfter("#EXTINF:")
                    val separator = body.indexOf(',')
                    if (separator >= 0) {
                        duration = body.substring(0, separator).substringBefore('.').toLongOrNull() ?: 0L
                        title = body.substring(separator + 1).trim()
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    result.add(M3uEntry(title, line, duration))
                    title = ""
                    duration = 0L
                }
            }
        }
        return result
    }

    private fun MediaEntry.location(): String {
        val name = displayName.ifBlank { "$title.${mimeType.substringAfter('/', "mp3")}" }
        return if (relativePath.isBlank()) name else "${relativePath.trimEnd('/')}/$name"
    }
}
