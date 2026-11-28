@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.media3.common.util.UnstableApi::class,
)

package com.apkscode.neonplay.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.editor.ClipEdit
import com.apkscode.neonplay.editor.CropPreset
import com.apkscode.neonplay.editor.CyberFilter
import com.apkscode.neonplay.editor.ExportController
import com.apkscode.neonplay.editor.VideoEditor
import com.apkscode.neonplay.ui.AppViewModel
import com.apkscode.neonplay.ui.components.CyberBadge
import com.apkscode.neonplay.ui.components.CyberChip
import com.apkscode.neonplay.ui.components.CyberDialog
import com.apkscode.neonplay.ui.components.CyberSlider
import com.apkscode.neonplay.ui.components.CyberTopBar
import com.apkscode.neonplay.ui.components.EmptyState
import com.apkscode.neonplay.ui.components.MediaThumb
import com.apkscode.neonplay.ui.components.NeonButton
import com.apkscode.neonplay.ui.components.NeonIconButton
import com.apkscode.neonplay.ui.components.NeonPanel
import com.apkscode.neonplay.ui.components.SectionLabel
import com.apkscode.neonplay.ui.theme.LocalCyber
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.util.ShareUtils
import com.apkscode.neonplay.util.asClock
import com.apkscode.neonplay.util.asSpeed
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

@Composable
fun EditorScreen(vm: AppViewModel) {
    val videos by vm.videos.collectAsState()
    val accent = LocalCyber.current.accent
    val accent2 = LocalCyber.current.accent2
    val context = LocalContext.current

    val clips = remember { mutableStateListOf<ClipEdit>() }
    val history = remember { mutableStateListOf<List<ClipEdit>>(emptyList()) }
    var historyIndex by remember { mutableIntStateOf(0) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var showPicker by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var exportHeight by remember { mutableIntStateOf(720) }
    var progress by remember { mutableIntStateOf(0) }
    var resultUri by remember { mutableStateOf<Uri?>(null) }
    var resultIsAudio by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val exportController = remember { ExportController(context) }
    DisposableEffect(Unit) {
        onDispose { exportController.release() }
    }

    val previewPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0.85f
        }
    }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.release() }
    }

    val active = clips.getOrNull(activeIndex)
    var trimRange by remember(active?.uid) {
        mutableStateOf(
            (active?.trimStartMs ?: 0L).toFloat()..(active?.trimEndMs ?: 1L).toFloat(),
        )
    }
    var speedValue by remember(active?.uid) {
        mutableFloatStateOf(active?.speed ?: 1f)
    }

    LaunchedEffect(active) {
        if (active == null) {
            previewPlayer.clearMediaItems()
            return@LaunchedEffect
        }
        val wasPlaying = previewPlayer.isPlaying
        val previewStart = active.trimStartMs.coerceAtLeast(0L)
        val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(previewStart)
        val previewEnd = when {
            active.trimEndMs > previewStart -> active.trimEndMs
            active.entry.durationMs > previewStart -> active.entry.durationMs
            else -> null
        }
        if (previewEnd != null) clippingBuilder.setEndPositionMs(previewEnd)
        val clipping = clippingBuilder.build()
        val mediaItem = MediaItem.Builder()
            .setUri(active.entry.uri)
            .setClippingConfiguration(clipping)
            .build()
        previewPlayer.setMediaItem(mediaItem)
        previewPlayer.setVideoEffects(VideoEditor.previewEffects(active))
        previewPlayer.setPlaybackSpeed(active.speed)
        previewPlayer.volume = if (active.muted) 0f else 0.85f
        previewPlayer.prepare()
        previewPlayer.seekTo(0L)
        if (wasPlaying) previewPlayer.play()
    }

    fun restoreTimeline(snapshot: List<ClipEdit>) {
        val activeUid = clips.getOrNull(activeIndex)?.uid
        clips.clear()
        clips.addAll(snapshot)
        val kept = if (activeUid != null) clips.indexOfFirst { it.uid == activeUid } else -1
        activeIndex = if (kept >= 0) {
            kept
        } else {
            activeIndex.coerceAtMost(clips.lastIndex.coerceAtLeast(0))
        }
        val restored = clips.getOrNull(activeIndex)
        trimRange = (restored?.trimStartMs ?: 0L).toFloat()..(restored?.trimEndMs ?: 1L).toFloat()
        speedValue = restored?.speed ?: 1f
    }

    fun commit(mutate: () -> Unit) {
        val before = clips.toList()
        mutate()
        val after = clips.toList()
        if (before == after) return
        while (history.size - 1 > historyIndex) {
            history.removeAt(history.lastIndex)
        }
        history.add(after)
        historyIndex = history.lastIndex
    }

    fun undo() {
        if (historyIndex <= 0) return
        historyIndex--
        restoreTimeline(history[historyIndex])
    }

    fun redo() {
        if (historyIndex >= history.lastIndex) return
        historyIndex++
        restoreTimeline(history[historyIndex])
    }

    fun updateActive(transform: (ClipEdit) -> ClipEdit) {
        commit {
            if (activeIndex in clips.indices) {
                clips[activeIndex] = transform(clips[activeIndex])
            }
        }
    }

    fun addClip(entry: MediaEntry) {
        if (clips.none { it.entry.key == entry.key }) {
            commit {
                clips.add(ClipEdit(entry = entry))
                activeIndex = clips.lastIndex
            }
        }
        showPicker = false
    }

    fun duplicateActive() {
        if (activeIndex !in clips.indices) return
        commit {
            val copy = clips[activeIndex].copy(uid = UUID.randomUUID().toString())
            clips.add(activeIndex + 1, copy)
            activeIndex++
        }
    }

    fun removeClipAt(index: Int) {
        if (index !in clips.indices) return
        commit {
            val activeUid = clips.getOrNull(activeIndex)?.uid
            clips.removeAt(index)
            val kept = if (activeUid != null) clips.indexOfFirst { it.uid == activeUid } else -1
            activeIndex = if (kept >= 0) {
                kept
            } else {
                activeIndex.coerceAtMost(clips.lastIndex.coerceAtLeast(0))
            }
        }
    }

    fun removeActive() {
        removeClipAt(activeIndex)
    }

    fun moveActiveTo(target: Int) {
        if (activeIndex !in clips.indices || target !in clips.indices || target == activeIndex) return
        commit {
            val current = clips.removeAt(activeIndex)
            clips.add(target, current)
            activeIndex = target
        }
    }

    LaunchedEffect(Unit) {
        vm.consumeEditorSeed()?.let { entry ->
            if (clips.none { it.entry.key == entry.key }) {
                addClip(entry)
            }
        }
    }

    fun startExport(audioOnly: Boolean) {
        if (clips.isEmpty() || exporting) return
        previewPlayer.pause()
        resultIsAudio = audioOnly
        exporting = true
        progress = 0
        errorMessage = null
        exportController.export(
            clips = clips.toList(),
            extractAudio = audioOnly,
            exportHeight = exportHeight,
            onProgress = { progress = it },
            onDone = { uri ->
                exporting = false
                progress = 100
                resultUri = uri
            },
            onError = { message ->
                exporting = false
                errorMessage = message
            },
        )
    }

    val canUndo = historyIndex > 0
    val canRedo = historyIndex < history.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            title = "editor neón",
            subtitle = if (clips.isEmpty()) "SIN CLIPS" else {
                "${clips.size} CLIPS • ${clips.sumOf { it.effectiveDurationMs }.asClock()}"
            },
            onBack = { vm.navigateBack() },
            accent = accent,
            actions = {
                NeonIconButton(
                    Icons.Rounded.Undo,
                    "Deshacer",
                    modifier = Modifier.alpha(if (canUndo) 1f else 0.35f),
                    size = 38.dp,
                    tint = accent,
                    onClick = { if (canUndo) undo() },
                )
                Spacer(Modifier.width(6.dp))
                NeonIconButton(
                    Icons.Rounded.Redo,
                    "Rehacer",
                    modifier = Modifier.alpha(if (canRedo) 1f else 0.35f),
                    size = 38.dp,
                    tint = accent,
                    onClick = { if (canRedo) redo() },
                )
                Spacer(Modifier.width(6.dp))
                NeonIconButton(
                    Icons.Rounded.Add,
                    "Añadir clip",
                    size = 38.dp,
                    tint = accent,
                    onClick = { showPicker = true },
                )
            },
        )

        if (clips.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Movie,
                title = "línea de tiempo vacía",
                subtitle = "Añade uno o varios videos para recortarlos, aplicar filtros neón y exportarlos.",
                accent = accent,
            )
            NeonButton(
                text = "Añadir video",
                icon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                onClick = { showPicker = true },
            )
            Spacer(Modifier.height(12.dp))
            if (videos.isEmpty()) {
                Text(
                    "No se encontraron videos en el dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                    modifier = Modifier.padding(horizontal = 22.dp),
                )
            } else {
                Text(
                    "TOCA UN VIDEO PARA AÑADIRLO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                    modifier = Modifier.padding(horizontal = 22.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(videos, key = { it.key }) { video ->
                        AddVideoRow(video, accent, added = clips.any { it.entry.key == video.key }) {
                            addClip(video)
                        }
                    }
                }
            }
        } else if (active != null) {
            Preview(
                player = previewPlayer,
                active = active,
                accent = accent,
                accent2 = accent2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                onTogglePlay = {
                    if (previewPlayer.isPlaying) previewPlayer.pause() else previewPlayer.play()
                },
                onRestart = {
                    previewPlayer.seekTo(0L)
                    previewPlayer.play()
                },
            )

            ClipStrip(
                clips = clips,
                activeIndex = activeIndex,
                accent = accent,
                onSelect = { activeIndex = it },
                onRemove = { index -> removeClipAt(index) },
                onAdd = { showPicker = true },
                onMoveLeft = { moveActiveTo(activeIndex - 1) },
                onMoveRight = { moveActiveTo(activeIndex + 1) },
                onMoveFirst = { moveActiveTo(0) },
                onMoveLast = { moveActiveTo(clips.lastIndex) },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                val duration = active.entry.durationMs.toFloat().coerceAtLeast(1f)
                SectionLabel("Recorte de ${active.entry.title}", accent = accent)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        trimRange.start.toLong().asClock(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Text(
                        "DURACIÓN ${(trimRange.endInclusive - trimRange.start).toLong().asClock()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neon.Dim,
                    )
                    Text(
                        trimRange.endInclusive.toLong().asClock(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                RangeSlider(
                    value = trimRange,
                    onValueChange = { range ->
                        trimRange = range.start.coerceIn(0f, duration)..range.endInclusive.coerceIn(
                            0f,
                            duration,
                        )
                    },
                    valueRange = 0f..duration,
                    onValueChangeFinished = {
                        val start = min(trimRange.start, trimRange.endInclusive).toLong()
                        val end = max(trimRange.start, trimRange.endInclusive).toLong()
                        updateActive {
                            it.copy(
                                trimStartMs = start.coerceIn(0L, it.entry.durationMs),
                                trimEndMs = end.coerceIn(0L, it.entry.durationMs),
                            )
                        }
                        previewPlayer.seekTo(0L)
                        previewPlayer.play()
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Neon.Surface3,
                    ),
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CyberChip(
                        "Inicio",
                        false,
                        accent = accent,
                        leading = Icons.Rounded.ContentCut,
                    ) {
                        val newStart = (previewPlayer.currentPosition + active.trimStartMs)
                            .coerceIn(0L, active.trimEndMs)
                        updateActive { it.copy(trimStartMs = newStart) }
                        trimRange = newStart.toFloat()..trimRange.endInclusive
                    }
                    CyberChip(
                        "Fin",
                        false,
                        accent = accent,
                        leading = Icons.Rounded.ContentCut,
                    ) {
                        val lower = (active.trimStartMs + 1L)
                            .coerceAtMost(active.entry.durationMs.coerceAtLeast(1L))
                        val upper = active.entry.durationMs.coerceAtLeast(lower)
                        val newEnd = (previewPlayer.currentPosition + active.trimStartMs)
                            .coerceIn(lower, upper)
                        updateActive { it.copy(trimEndMs = newEnd) }
                        trimRange = trimRange.start..newEnd.toFloat()
                    }
                    CyberChip("Reset", false, accent = accent) {
                        updateActive { it.copy(trimStartMs = 0L, trimEndMs = it.entry.durationMs) }
                        trimRange = 0f..duration
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("Velocidad ${active.speed.asSpeed()}", accent = accent, trailing = {
                    Text(
                        "0.25x — 4x",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neon.Dim,
                    )
                })
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    listOf("0.5x" to 0.5f, "1x" to 1f, "1.5x" to 1.5f, "2x" to 2f, "4x" to 4f)
                        .forEach { (label, value) ->
                            CyberChip(label, active.speed == value, accent = accent) {
                                speedValue = value
                                updateActive { it.copy(speed = value) }
                            }
                        }
                    CyberChip(
                        "Aplanar cámara lenta",
                        active.flattenSlowMo,
                        accent = accent,
                        leading = Icons.Rounded.Speed,
                    ) {
                        updateActive { it.copy(flattenSlowMo = !it.flattenSlowMo) }
                    }
                }
                Spacer(Modifier.height(7.dp))
                CyberSlider(
                    value = speedValue,
                    onValueChange = { speedValue = it },
                    valueRange = 0.25f..4f,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth(),
                    onValueChangeFinished = {
                        updateActive { clip -> clip.copy(speed = speedValue) }
                    },
                )

                Spacer(Modifier.height(10.dp))
                SectionLabel("Rotación y espejo", accent = accent)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(0, 90, 180, 270).forEach { degrees ->
                        CyberChip("${degrees}°", active.rotation == degrees, accent = accent, leading = Icons.Rounded.Rotate90DegreesCcw) {
                            updateActive { it.copy(rotation = degrees) }
                        }
                    }
                    CyberChip("Flip H", active.flipH, accent = accent, leading = Icons.Rounded.Flip) {
                        updateActive { it.copy(flipH = !it.flipH) }
                    }
                    CyberChip("Flip V", active.flipV, accent = accent, leading = Icons.Rounded.Flip) {
                        updateActive { it.copy(flipV = !it.flipV) }
                    }
                }

                Spacer(Modifier.height(10.dp))
                SectionLabel("Proporción de recorte", accent = accent, trailing = {
                    Text(
                        active.crop.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Neon.Dim,
                    )
                })
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CropPreset.entries.forEach { preset ->
                        CyberChip(preset.label, active.crop == preset, accent = accent) {
                            updateActive { it.copy(crop = preset) }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("Filtro cyberpunk", accent = accent)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    CyberFilter.entries.forEach { filter ->
                        CyberChip(filter.label, active.filter == filter, accent = accent) {
                            updateActive { it.copy(filter = filter) }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel("Audio", accent = accent)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CyberChip(
                        if (active.muted) "Silenciado" else "Con audio",
                        active.muted,
                        accent = if (active.muted) Neon.Danger else accent,
                        leading = if (active.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    ) {
                        updateActive { it.copy(muted = !it.muted) }
                    }
                    CyberChip("Duplicar", false, accent = accent, leading = Icons.Rounded.ContentCopy) {
                        duplicateActive()
                    }
                    CyberChip("Añadir clip", false, accent = accent, leading = Icons.Rounded.Add) {
                        showPicker = true
                    }
                    CyberChip("Quitar clip", false, accent = Neon.Danger, leading = Icons.Rounded.Delete) {
                        removeActive()
                    }
                }

                Spacer(Modifier.height(18.dp))
                NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "EXPORTAR",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (clips.size > 1) {
                                "Se unirán ${clips.size} clips en un solo MP4 H.264 + AAC a ${exportHeight}p."
                            } else {
                                "MP4 H.264 + AAC a ${exportHeight}p. Se guardará en Movies/NEONPLAY."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neon.Dim,
                        )
                        Spacer(Modifier.height(10.dp))
                        SectionLabel("Resolución", accent = accent)
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            listOf(720, 1080).forEach { height ->
                                CyberChip("${height}p", exportHeight == height, accent = accent) {
                                    exportHeight = height
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        NeonButton(
                            text = "Exportar video",
                            icon = Icons.Rounded.Save,
                            modifier = Modifier.fillMaxWidth(),
                            accent = accent,
                            onClick = { startExport(false) },
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonButton(
                            text = "Extraer audio (M4A)",
                            icon = Icons.Rounded.MusicNote,
                            modifier = Modifier.fillMaxWidth(),
                            accent = accent2,
                            onClick = { startExport(true) },
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPicker) {
        CyberDialog("añadir video", onDismiss = { showPicker = false }, accent = accent) {
            Column {
                if (videos.isEmpty()) {
                    Text(
                        "No hay videos disponibles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neon.Dim,
                    )
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(videos, key = { it.key }) { video ->
                            AddVideoRow(
                                video = video,
                                accent = accent,
                                added = clips.any { it.entry.key == video.key },
                            ) { addClip(video) }
                        }
                    }
                }
            }
        }
    }

    if (exporting) {
        CyberDialog("exportando", onDismiss = {}, accent = accent) {
            Column {
                Text(
                    if (resultIsAudio) "RENDERIZANDO AUDIO..." else "RENDERIZANDO VIDEO...",
                    style = MaterialTheme.typography.labelLarge,
                    color = Neon.Text,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Neon.Surface3),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress / 100f)
                            .height(10.dp)
                            .background(Brush.horizontalGradient(listOf(accent, accent2))),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "$progress%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "No cierres la app. Mantén la pantalla activa durante el render.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Cancelar",
                    icon = Icons.Rounded.Close,
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Danger,
                    onClick = {
                        exportController.cancel()
                        exporting = false
                    },
                )
            }
        }
    }

    resultUri?.let { uri ->
        CyberDialog("exportación completa", onDismiss = {
            resultUri = null
            vm.refresh()
        }, accent = accent) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (resultIsAudio) "AUDIO GUARDADO EN MUSIC/NEONPLAY" else "VIDEO GUARDADO EN MOVIES/NEONPLAY",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    uri.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Abrir",
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { openUri(context, uri, resultIsAudio) },
                )
                Spacer(Modifier.height(8.dp))
                NeonButton(
                    text = "Compartir",
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        ShareUtils.shareUri(
                            context,
                            uri,
                            if (resultIsAudio) "audio/mp4" else "video/mp4",
                        )
                    },
                )
            }
        }
    }

    errorMessage?.let { message ->
        CyberDialog("error de exportación", onDismiss = { errorMessage = null }, accent = Neon.Danger) {
            Column {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = Neon.Danger)
                Spacer(Modifier.height(14.dp))
                Text(
                    "Prueba con otro clip o sin filtros. Algunos códecs del dispositivo pueden no ser compatibles.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
            }
        }
    }
}

@Composable
private fun Preview(
    player: ExoPlayer,
    active: ClipEdit,
    accent: Color,
    accent2: Color,
    modifier: Modifier = Modifier,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
) {
    var playing by remember { mutableStateOf(player.isPlaying) }
    LaunchedEffect(player) {
        while (true) {
            playing = player.isPlaying
            kotlinx.coroutines.delay(350L)
        }
    }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, accent.copy(alpha = 0.7f), shape),
    ) {
        EditorSurface(player, Modifier.fillMaxSize())
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CyberBadge("PREVIEW", accent = accent)
            if (active.filter != CyberFilter.NONE) CyberBadge(active.filter.label, accent = accent2)
            if (active.speed != 1f) CyberBadge(active.speed.asSpeed(), accent = accent)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                    ),
                )
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonIconButton(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                "Play preview",
                size = 36.dp,
                tint = accent,
                onClick = onTogglePlay,
            )
            Spacer(Modifier.width(8.dp))
            NeonIconButton(Icons.Rounded.FastForward, "Reiniciar", size = 36.dp, tint = Neon.Dim, onClick = onRestart)
            Spacer(Modifier.weight(1f))
            Text(
                "${active.trimmedDurationMs.asClock()} • ${active.entry.title}",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorSurface(player: ExoPlayer, modifier: Modifier = Modifier) {
    var ratio by remember { mutableFloatStateOf(16f / 9f) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    ratio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val containerWidth = constraints.maxWidth.toFloat()
        val containerHeight = constraints.maxHeight.toFloat()
        val (targetWidth, targetHeight) = if (containerWidth / containerHeight > ratio) {
            (containerHeight * ratio) to containerHeight
        } else {
            containerWidth to (containerWidth / ratio)
        }
        AndroidView(
            factory = { context -> SurfaceView(context) },
            modifier = Modifier.size(
                with(density) { targetWidth.toDp() },
                with(density) { targetHeight.toDp() },
            ),
            update = { view -> player.setVideoSurfaceView(view) },
        )
    }
}

@Composable
private fun ClipStrip(
    clips: List<ClipEdit>,
    activeIndex: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAdd: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveFirst: () -> Unit,
    onMoveLast: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "LÍNEA DE TIEMPO",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
                modifier = Modifier.weight(1f),
            )
            NeonIconButton(Icons.Rounded.FirstPage, "Al principio", size = 30.dp, tint = accent) {
                onMoveFirst()
            }
            Spacer(Modifier.width(5.dp))
            NeonIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Mover izquierda", size = 30.dp, tint = accent) {
                onMoveLeft()
            }
            Spacer(Modifier.width(5.dp))
            NeonIconButton(Icons.AutoMirrored.Rounded.ArrowForward, "Mover derecha", size = 30.dp, tint = accent) {
                onMoveRight()
            }
            Spacer(Modifier.width(5.dp))
            NeonIconButton(Icons.Rounded.LastPage, "Al final", size = 30.dp, tint = accent) {
                onMoveLast()
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(clips.size) { index ->
                val clip = clips[index]
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 68.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Neon.Surface2)
                        .border(
                            if (index == activeIndex) 2.dp else 1.dp,
                            if (index == activeIndex) accent else Neon.Dim2.copy(alpha = 0.4f),
                            RoundedCornerShape(9.dp),
                        )
                        .clickable { onSelect(index) },
                ) {
                    MediaThumb(clip.entry, Modifier.fillMaxSize(), accent = accent)
                    CyberBadge(
                        "${index + 1}",
                        accent = if (index == activeIndex) accent else Neon.Dim,
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(19.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.7f))
                            .clickable { onRemove(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = Neon.Danger, modifier = Modifier.size(12.dp))
                    }
                    CyberBadge(
                        clip.effectiveDurationMs.asClock(),
                        accent = accent,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                    )
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .size(width = 68.dp, height = 68.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, "Añadir clip", tint = accent, modifier = Modifier.size(26.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AddVideoRow(
    video: MediaEntry,
    accent: Color,
    added: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Neon.Surface.copy(alpha = 0.55f))
            .border(1.dp, Neon.Dim2.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MediaThumb(video, Modifier.size(width = 76.dp, height = 48.dp), accent = accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                video.title,
                style = MaterialTheme.typography.titleMedium,
                color = Neon.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${video.durationMs.asClock()} • ${video.width}×${video.height}",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
            )
        }
        if (added) {
            CyberBadge("EN TIMELINE", accent = accent)
        } else {
            Icon(Icons.Rounded.Add, "Añadir", tint = accent, modifier = Modifier.size(22.dp))
        }
    }
}

private fun openUri(context: android.content.Context, uri: Uri, audio: Boolean) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, if (audio) "audio/mp4" else "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
