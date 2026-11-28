package com.apkscode.neonplay.util

data class LyricLine(val timeMs: Long, val text: String)

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\](.*)""")

    fun parse(raw: String): List<LyricLine> {
        val lines = buildList {
            raw.lineSequence().forEach { source ->
                lineRegex.findAll(source).forEach { match ->
                    val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                    val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                    val fraction = match.groupValues[3]
                    val millis = when {
                        fraction.isEmpty() -> 0L
                        fraction.length == 1 -> fraction.toLongOrNull()?.times(100L) ?: 0L
                        fraction.length == 2 -> fraction.toLongOrNull()?.times(10L) ?: 0L
                        else -> fraction.toLongOrNull() ?: 0L
                    }
                    val text = match.groupValues[4].trim()
                    if (text.isNotEmpty()) {
                        add(LyricLine(minutes * 60_000L + seconds * 1_000L + millis, text))
                    }
                }
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    fun activeIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty() || positionMs < lines.first().timeMs) return -1
        var index = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) index = i else break
        }
        return index
    }
}
