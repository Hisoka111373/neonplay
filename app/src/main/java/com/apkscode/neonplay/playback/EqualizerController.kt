package com.apkscode.neonplay.playback

import android.media.audiofx.Equalizer

class EqualizerController {

    data class Band(
        val index: Short,
        val centerHz: Int,
        val minMb: Short,
        val maxMb: Short,
        val levelMb: Short,
    )

    private var equalizer: Equalizer? = null

    val isAvailable: Boolean get() = equalizer != null
    val isEnabled: Boolean get() = equalizer?.enabled == true

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId == 0) return
        try {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
        } catch (_: Exception) {
            equalizer = null
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
        } catch (_: Exception) {
        }
    }

    fun bands(): List<Band> {
        val eq = equalizer ?: return emptyList()
        return try {
            val range = eq.bandLevelRange
            val count = eq.numberOfBands.toInt()
            (0 until count).map { i ->
                val index = i.toShort()
                Band(
                    index = index,
                    centerHz = eq.getCenterFreq(index) / 1000,
                    minMb = range[0],
                    maxMb = range[1],
                    levelMb = eq.getBandLevel(index),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun setBand(index: Short, levelMb: Short) {
        try {
            equalizer?.setBandLevel(index, levelMb)
        } catch (_: Exception) {
        }
    }

    fun presetNames(): List<String> {
        val eq = equalizer ?: return emptyList()
        return try {
            val count = eq.numberOfPresets.toInt()
            (0 until count).map { eq.getPresetName(it.toShort()) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun usePreset(name: String) {
        val eq = equalizer ?: return
        try {
            val count = eq.numberOfPresets.toInt()
            for (i in 0 until count) {
                val index = i.toShort()
                if (eq.getPresetName(index).equals(name, ignoreCase = true)) {
                    eq.usePreset(index)
                    return
                }
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
    }
}
