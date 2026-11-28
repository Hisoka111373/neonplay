@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.apkscode.neonplay.editor

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.Crop
import androidx.media3.effect.GaussianBlur
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.apkscode.neonplay.data.MediaEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun fx(value: Float, min: Float, max: Float): Float = value.coerceIn(min, max)

enum class CyberFilter(val label: String) {
    NONE("ORIGINAL"),
    NEON("NEÓN"),
    MAGENTA("MAGENTA"),
    ACID("ÁCIDO"),
    NOIR("NOIR"),
    INVERT("INVERTIR"),
    VHS("VHS"),
    SOLAR("SOLAR"),
    BRILLO("BRILLO"),
    FRIO("FRÍO"),
    CALIDO("CÁLIDO"),
    SEPIA("SEPIA"),
    DESENFOQUE("DESENFOQUE"),
    VIVO("VIVO"),
}

enum class CropPreset(val label: String) {
    ORIGINAL("ORIGINAL"),
    SQUARE("1:1"),
    PORTRAIT_9_16("9:16"),
    PORTRAIT_4_5("4:5"),
    WIDE_16_9("16:9"),
}

private fun cropRect(preset: CropPreset, aspect: Float): FloatArray {
    if (preset == CropPreset.ORIGINAL) return floatArrayOf(0f, 0f, 1f, 1f)
    val ratio = when (preset) {
        CropPreset.SQUARE -> 1f
        CropPreset.PORTRAIT_9_16 -> 9f / 16f
        CropPreset.PORTRAIT_4_5 -> 4f / 5f
        CropPreset.WIDE_16_9 -> 16f / 9f
        else -> 1f
    }
    val safeAspect = aspect.coerceAtLeast(0.01f)
    val width = fx(minOf(1f, ratio / safeAspect), 0.01f, 1f)
    val height = fx(minOf(1f, safeAspect / ratio), 0.01f, 1f)
    val left = (1f - width) / 2f
    val top = (1f - height) / 2f
    return floatArrayOf(left, top, left + width, top + height)
}

data class ClipEdit(
    val uid: String = UUID.randomUUID().toString(),
    val entry: MediaEntry,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = entry.durationMs,
    val speed: Float = 1f,
    val rotation: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val crop: CropPreset = CropPreset.ORIGINAL,
    val flattenSlowMo: Boolean = false,
    val filter: CyberFilter = CyberFilter.NONE,
    val muted: Boolean = false,
) {
    val trimmedDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(0L)
    val effectiveDurationMs: Long
        get() = (trimmedDurationMs / speed.coerceAtLeast(0.01f)).toLong()
}

object VideoEditor {

    fun buildEffects(
        edit: ClipEdit,
        forExport: Boolean,
        normalize: Boolean = false,
        exportHeight: Int = 720,
    ): Effects {
        val videoEffects = ArrayList<Effect>()
        val audioEffects = ArrayList<AudioProcessor>()

        if (forExport && edit.speed != 1f) {
            videoEffects += SpeedChangeEffect(edit.speed)
            audioEffects += SonicAudioProcessor().apply { setSpeed(edit.speed) }
        }
        if (edit.crop != CropPreset.ORIGINAL) {
            val rect = cropRect(edit.crop, edit.entry.aspect)
            videoEffects += Crop(rect[0], rect[1], rect[2], rect[3])
        }
        if (edit.rotation != 0 || edit.flipH || edit.flipV) {
            videoEffects += ScaleAndRotateTransformation.Builder()
                .setRotationDegrees(edit.rotation.toFloat())
                .setScale(
                    if (edit.flipH) -1f else 1f,
                    if (edit.flipV) -1f else 1f,
                )
                .build()
        }
        videoEffects += filterEffects(edit.filter)
        if (normalize) {
            videoEffects += Presentation.createForHeight(fx(exportHeight.toFloat(), 240f, 2160f).toInt())
        }
        return Effects(audioEffects, videoEffects)
    }

    fun filterEffects(filter: CyberFilter): List<Effect> = when (filter) {
        CyberFilter.NONE -> emptyList()
        CyberFilter.NEON -> listOf(
            HslAdjustment.Builder()
                .adjustSaturation(fx(28f, -100f, 100f))
                .adjustLightness(fx(4f, -100f, 100f))
                .build(),
            Contrast(fx(1.18f, -1f, 1f)),
            RgbAdjustment.Builder()
                .setRedScale(fx(1.06f, 0f, 2f))
                .setGreenScale(fx(0.98f, 0f, 2f))
                .setBlueScale(fx(1.24f, 0f, 2f))
                .build(),
        )
        CyberFilter.MAGENTA -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(1.32f, 0f, 2f))
                .setGreenScale(fx(0.78f, 0f, 2f))
                .setBlueScale(fx(1.22f, 0f, 2f))
                .build(),
            Contrast(fx(1.12f, -1f, 1f)),
            HslAdjustment.Builder().adjustSaturation(fx(15f, -100f, 100f)).build(),
        )
        CyberFilter.ACID -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(0.82f, 0f, 2f))
                .setGreenScale(fx(1.28f, 0f, 2f))
                .setBlueScale(fx(0.74f, 0f, 2f))
                .build(),
            HslAdjustment.Builder().adjustSaturation(fx(22f, -100f, 100f)).build(),
            Contrast(fx(1.08f, -1f, 1f)),
        )
        CyberFilter.NOIR -> listOf(
            RgbFilter.createGrayscaleFilter(),
            Contrast(fx(1.38f, -1f, 1f)),
        )
        CyberFilter.INVERT -> listOf(
            RgbFilter.createInvertedFilter(),
            Contrast(fx(1.10f, -1f, 1f)),
        )
        CyberFilter.VHS -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(1.16f, 0f, 2f))
                .setGreenScale(fx(0.96f, 0f, 2f))
                .setBlueScale(fx(1.10f, 0f, 2f))
                .build(),
            HslAdjustment.Builder()
                .adjustSaturation(fx(-8f, -100f, 100f))
                .adjustLightness(fx(3f, -100f, 100f))
                .build(),
            Contrast(fx(1.20f, -1f, 1f)),
        )
        CyberFilter.SOLAR -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(1.22f, 0f, 2f))
                .setGreenScale(fx(1.06f, 0f, 2f))
                .setBlueScale(fx(0.72f, 0f, 2f))
                .build(),
            HslAdjustment.Builder()
                .adjustHue(fx(8f, -180f, 180f))
                .adjustSaturation(fx(30f, -100f, 100f))
                .build(),
            Contrast(fx(1.14f, -1f, 1f)),
        )
        CyberFilter.BRILLO -> listOf(
            Brightness(fx(0.14f, -1f, 1f)),
            HslAdjustment.Builder()
                .adjustSaturation(fx(12f, -100f, 100f))
                .adjustLightness(fx(12f, -100f, 100f))
                .build(),
            Contrast(fx(0.40f, -1f, 1f)),
        )
        CyberFilter.FRIO -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(0.86f, 0f, 2f))
                .setGreenScale(fx(0.98f, 0f, 2f))
                .setBlueScale(fx(1.26f, 0f, 2f))
                .build(),
            HslAdjustment.Builder()
                .adjustHue(fx(12f, -180f, 180f))
                .adjustSaturation(fx(18f, -100f, 100f))
                .build(),
            Brightness(fx(-0.04f, -1f, 1f)),
        )
        CyberFilter.CALIDO -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(1.24f, 0f, 2f))
                .setGreenScale(fx(0.94f, 0f, 2f))
                .setBlueScale(fx(0.72f, 0f, 2f))
                .build(),
            HslAdjustment.Builder()
                .adjustHue(fx(-12f, -180f, 180f))
                .adjustSaturation(fx(16f, -100f, 100f))
                .build(),
            Brightness(fx(0.03f, -1f, 1f)),
        )
        CyberFilter.SEPIA -> listOf(
            RgbFilter.createGrayscaleFilter(),
            RgbAdjustment.Builder()
                .setRedScale(fx(1f, 0f, 2f))
                .setGreenScale(fx(0.82f, 0f, 2f))
                .setBlueScale(fx(0.58f, 0f, 2f))
                .build(),
            Brightness(fx(0.05f, -1f, 1f)),
        )
        CyberFilter.DESENFOQUE -> listOf(
            GaussianBlur(fx(3.5f, 0f, 24f)),
            HslAdjustment.Builder().adjustSaturation(fx(-6f, -100f, 100f)).build(),
        )
        CyberFilter.VIVO -> listOf(
            RgbAdjustment.Builder()
                .setRedScale(fx(1.18f, 0f, 2f))
                .setGreenScale(fx(0.92f, 0f, 2f))
                .setBlueScale(fx(1.10f, 0f, 2f))
                .build(),
            HslAdjustment.Builder()
                .adjustHue(fx(-6f, -180f, 180f))
                .adjustSaturation(fx(34f, -100f, 100f))
                .adjustLightness(fx(6f, -100f, 100f))
                .build(),
            Contrast(fx(1.22f, -1f, 1f)),
        )
    }

    fun previewEffects(edit: ClipEdit): List<Effect> =
        buildEffects(edit, forExport = false).videoEffects
}

class ExportController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var transformer: Transformer? = null
    private var progressJob: Job? = null
    private var finished = false

    var isRunning: Boolean = false
        private set

    fun export(
        clips: List<ClipEdit>,
        extractAudio: Boolean,
        exportHeight: Int = 720,
        onProgress: (Int) -> Unit,
        onDone: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (clips.isEmpty() || isRunning) return
        isRunning = true
        finished = false
        val exportDir = File(context.cacheDir, "neon_export").apply { mkdirs() }
        exportDir.listFiles()?.forEach { it.delete() }
        val extension = if (extractAudio) "m4a" else "mp4"
        val output = File(exportDir, "rendering_${System.currentTimeMillis()}.$extension")
        val normalize = !extractAudio

        val mediaItems = clips.map { clip ->
            val clipStart = clip.trimStartMs.coerceAtLeast(0L)
            val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clipStart)
            val clipEnd = when {
                clip.trimEndMs > clipStart -> clip.trimEndMs
                clip.entry.durationMs > clipStart -> clip.entry.durationMs
                else -> null
            }
            if (clipEnd != null) clippingBuilder.setEndPositionMs(clipEnd)
            val clipping = clippingBuilder.build()
            val mediaItem = MediaItem.Builder()
                .setUri(clip.entry.uri)
                .setClippingConfiguration(clipping)
                .build()
            val effects = if (extractAudio) {
                val audio = if (clip.speed != 1f) {
                    listOf<AudioProcessor>(SonicAudioProcessor().apply { setSpeed(clip.speed) })
                } else {
                    emptyList()
                }
                Effects(audio, emptyList())
            } else {
                VideoEditor.buildEffects(
                    clip,
                    forExport = true,
                    normalize = normalize,
                    exportHeight = exportHeight,
                )
            }
            EditedMediaItem.Builder(mediaItem)
                .setEffects(effects)
                .setFlattenForSlowMotion(clip.flattenSlowMo)
                .setRemoveAudio(extractAudio || clip.muted)
                .setRemoveVideo(extractAudio)
                .build()
        }

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                complete(output, extractAudio, onDone, onError)
            }

            override fun onTransformationCompleted(mediaItem: MediaItem) {
                complete(output, extractAudio, onDone, onError)
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException,
            ) {
                fail(exportException, output, onError)
            }

            override fun onTransformationError(mediaItem: MediaItem, exception: Exception) {
                fail(exception, output, onError)
            }
        }

        val builder = Transformer.Builder(context)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(listener)
        if (!extractAudio) {
            builder.setVideoMimeType(MimeTypes.VIDEO_H264)
        }
        val instance = builder.build()
        transformer = instance

        try {
            if (mediaItems.size == 1) {
                instance.start(mediaItems.first(), output.absolutePath)
            } else {
                val sequence = EditedMediaItemSequence(mediaItems)
                val composition = Composition.Builder(sequence)
                    .setTransmuxAudio(false)
                    .setTransmuxVideo(false)
                    .build()
                instance.start(composition, output.absolutePath)
            }
        } catch (e: Exception) {
            fail(e, output, onError)
            return
        }

        progressJob = scope.launch {
            val holder = ProgressHolder()
            while (isActive && isRunning) {
                val state = try {
                    instance.getProgress(holder)
                } catch (_: Exception) {
                    Transformer.PROGRESS_STATE_NOT_STARTED
                }
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 100))
                }
                delay(280L)
            }
        }
    }

    fun cancel() {
        if (!isRunning) return
        isRunning = false
        finished = true
        progressJob?.cancel()
        try {
            transformer?.cancel()
        } catch (_: Exception) {
        }
        transformer = null
    }

    fun release() {
        cancel()
        scope.cancel()
    }

    private fun complete(
        output: File,
        extractAudio: Boolean,
        onDone: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (finished) return
        finished = true
        isRunning = false
        progressJob?.cancel()
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                try {
                    MediaStoreSaver.save(context, output, isVideo = !extractAudio)
                } catch (_: Exception) {
                    null
                } finally {
                    output.delete()
                }
            }
            transformer = null
            if (uri != null) onDone(uri) else onError("No se pudo guardar el archivo en la galería.")
        }
    }

    private fun fail(exception: Exception, output: File, onError: (String) -> Unit) {
        if (finished) return
        finished = true
        isRunning = false
        progressJob?.cancel()
        output.delete()
        transformer = null
        onError(exception.message ?: "La exportación falló.")
    }
}

object MediaStoreSaver {

    suspend fun save(context: Context, source: File, isVideo: Boolean): Uri =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val name = "NEONPLAY_$stamp.${if (isVideo) "mp4" else "m4a"}"
            val mime = if (isVideo) "video/mp4" else "audio/mp4"
            val collection = if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        if (isVideo) {
                            Environment.DIRECTORY_MOVIES + "/NEONPLAY"
                        } else {
                            Environment.DIRECTORY_MUSIC + "/NEONPLAY"
                        },
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values)
                    ?: throw IOException("MediaStore rechazó el archivo")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        source.inputStream().use { input -> input.copyTo(out) }
                    } ?: throw IOException("No se pudo abrir el destino")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Exception) {
                    try {
                        resolver.delete(uri, null, null)
                    } catch (_: Exception) {
                    }
                    throw e
                }
                uri
            } else {
                val publicDir = Environment.getExternalStoragePublicDirectory(
                    if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC,
                )
                val neonDir = File(publicDir, "NEONPLAY").apply { mkdirs() }
                val destination = File(neonDir, name)
                source.copyTo(destination, overwrite = true)
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.DATA, destination.absolutePath)
                    put(MediaStore.MediaColumns.DATE_ADDED, System.currentTimeMillis() / 1000L)
                }
                val uri = resolver.insert(collection, values)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destination.absolutePath),
                    arrayOf(mime),
                    null,
                )
                uri ?: Uri.fromFile(destination)
            }
        }
}
