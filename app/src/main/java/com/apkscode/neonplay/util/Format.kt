package com.apkscode.neonplay.util

import java.util.Locale
import kotlin.math.abs

fun Long.asClock(): String {
    val total = (this / 1000L).coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun Long.asBytes(): String {
    if (this <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = this.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return if (index == 0) "${this} B" else String.format(Locale.US, "%.1f %s", value, units[index])
}

fun Float.asSpeed(): String {
    val rounded = (this * 100).toInt() / 100f
    return if (abs(rounded - rounded.toInt()) < 0.001f) "${rounded.toInt()}x"
    else String.format(Locale.US, "%.2fx", rounded).replace(",", ".")
}

fun Long.asRelativeAge(): String {
    val diff = System.currentTimeMillis() - this
    val minutes = diff / 60_000L
    return when {
        minutes < 60 -> "AHORA"
        minutes < 60 * 24 -> "HACE ${minutes / 60} H"
        minutes < 60 * 24 * 30 -> "HACE ${minutes / (60 * 24)} D"
        else -> "HACE ${minutes / (60 * 24 * 30)} M"
    }
}
