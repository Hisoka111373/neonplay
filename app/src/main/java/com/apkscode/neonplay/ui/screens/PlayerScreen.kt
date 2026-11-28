@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.apkscode.neonplay.ui.screens

import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import android.view.SurfaceView
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import com.apkscode.neonplay.data.AspectMode
import com.apkscode.neonplay.data.Bookmark
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.playback.EqualizerController
import com.apkscode.neonplay.playback.PlayerEngine
import com.apkscode.neonplay.playback.PlayerUiState
import com.apkscode.neonplay.ui.AppViewModel
import com.apkscode.neonplay.ui.components.CyberBadge
import com.apkscode.neonplay.ui.components.CyberChip
import com.apkscode.neonplay.ui.components.CyberDialog
import com.apkscode.neonplay.ui.components.CyberSlider
import com.apkscode.neonplay.ui.components.EmptyState
import com.apkscode.neonplay.ui.components.MediaThumb
import com.apkscode.neonplay.ui.components.NeonButton
import com.apkscode.neonplay.ui.components.NeonIconButton
import com.apkscode.neonplay.ui.components.NeonPanel
import com.apkscode.neonplay.ui.components.NeonSeekBar
import com.apkscode.neonplay.ui.components.NeonVisualizer
import com.apkscode.neonplay.ui.theme.LocalCyber
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.util.ShareUtils
import com.apkscode.neonplay.util.asClock
import com.apkscode.neonplay.util.asSpeed
import com.apkscode.neonplay.util.findActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

@Composable
fun PlayerScreen(vm: AppViewModel) {
    val engine by PlayerEngine.state.collectAsState()
    val entry = remember(engine.mediaKey) { PlayerEngine.currentEntry() }
    val accent = LocalCyber.current.accent
    val context = LocalContext.current
    val favorites by vm.store.favorites.collectAsState()
    val bookmarks by vm.store.bookmarks.collectAsState()
    val hudEnabled by vm.hud.collectAsState()
    val gesturesEnabled by vm.gestures.collectAsState()

    var showSpeed by remember { mutableStateOf(false) }
    var showAspect by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(AspectMode.FIT) }
    var showSleep by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var saveQueueName by remember { mutableStateOf<String?>(null) }
    var showEq by remember { mutableStateOf(false) }
    var showOptions by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }

    val eqController = remember { EqualizerController() }
    DisposableEffect(engine.audioSessionId, entry?.isVideo) {
        if (entry?.isVideo == false && engine.audioSessionId != 0) {
            eqController.attach(engine.audioSessionId)
        }
        onDispose { eqController.release() }
    }

    if (entry == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                "SIN MEDIO ACTIVO",
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                modifier = Modifier.padding(20.dp),
            )
            EmptyState(
                icon = Icons.Rounded.QueueMusic,
                title = "nada sonando",
                subtitle = "Elige un video o una canción en la biblioteca.",
                accent = accent,
            )
        }
        return
    }

    if (entry.isVideo) {
        VideoContent(
            entry = entry,
            engine = engine,
            accent = accent,
            aspectMode = aspectMode,
            isFavorite = entry.key in favorites,
            onFavorite = { vm.store.toggleFavorite(entry.key) },
            onSpeed = { showSpeed = true },
            onAspect = { showAspect = true },
            onSleep = { showSleep = true },
            onQueue = { showQueue = true },
            onOptions = { showOptions = true },
            onBack = { vm.navigateBack() },
            hudEnabled = hudEnabled,
            gesturesEnabled = gesturesEnabled,
            onBookmarks = { showBookmarks = true },
            onPip = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        context.findActivity()?.enterPictureInPictureMode(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(
                                    Rational(
                                        engine.videoWidth.coerceAtLeast(1),
                                        engine.videoHeight.coerceAtLeast(1),
                                    ),
                                )
                                .build(),
                        )
                    } catch (_: Exception) {
                    }
                }
            },
        )
    } else {
        AudioContent(
            vm = vm,
            entry = entry,
            engine = engine,
            accent = accent,
            isFavorite = entry.key in favorites,
            onFavorite = { vm.store.toggleFavorite(entry.key) },
            onSpeed = { showSpeed = true },
            onSleep = { showSleep = true },
            onQueue = { showQueue = true },
            onEqualizer = { showEq = true },
            onOptions = { showOptions = true },
            onBack = { vm.navigateBack() },
            onBookmarks = { showBookmarks = true },
        )
    }

    if (showSpeed) {
        SpeedDialog(
            current = engine.speed,
            accent = accent,
            onSelect = {
                PlayerEngine.setSpeed(it)
                showSpeed = false
            },
            onDismiss = { showSpeed = false },
        )
    }
    if (showAspect) {
        AspectDialog(
            current = aspectMode,
            accent = accent,
            onSelect = {
                aspectMode = it
                showAspect = false
            },
            onDismiss = { showAspect = false },
        )
    }
    if (showSleep) {
        SleepDialog(
            activeEnd = engine.sleepTimerEndMs,
            accent = accent,
            onSelect = {
                PlayerEngine.setSleepTimer(it)
                showSleep = false
            },
            onDismiss = { showSleep = false },
        )
    }
    if (showQueue) {
        QueueDialog(
            queue = PlayerEngine.queue,
            currentKey = engine.mediaKey,
            accent = accent,
            onSelect = {
                PlayerEngine.playQueueIndex(it)
                showQueue = false
            },
            onRemove = { PlayerEngine.removeQueueIndex(it) },
            onMove = { from, to -> PlayerEngine.moveQueueIndex(from, to) },
            onSave = {
                showQueue = false
                saveQueueName = ""
            },
            onClear = { PlayerEngine.clearUpcoming() },
            onDismiss = { showQueue = false },
        )
    }
    saveQueueName?.let { initialName ->
        var name by remember { mutableStateOf(initialName) }
        CyberDialog(title = "guardar cola", onDismiss = { saveQueueName = null }, accent = accent) {
            Column {
                Text(
                    "${PlayerEngine.queue.size} pistas se guardarán en una lista nueva.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("NOMBRE DE LA LISTA", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Neon.Dim2.copy(alpha = 0.5f),
                        cursorColor = accent,
                        focusedTextColor = Neon.Text,
                        unfocusedTextColor = Neon.Text,
                    ),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Guardar",
                    icon = Icons.Rounded.PlaylistAdd,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val playlist = vm.store.createPlaylist(name)
                        vm.store.addToPlaylist(playlist.id, PlayerEngine.queue.map { it.key })
                        saveQueueName = null
                    },
                )
            }
        }
    }
    if (showEq) {
        EqualizerDialog(
            controller = eqController,
            accent = accent,
            onDismiss = { showEq = false },
        )
    }
    if (showOptions) {
        val context2 = LocalContext.current
        CyberDialog("opciones", onDismiss = { showOptions = false }, accent = accent) {
            Column {
                OptionRow(Icons.Rounded.Speed, "Velocidad ${engine.speed.asSpeed()}") {
                    showOptions = false
                    showSpeed = true
                }
                OptionRow(Icons.Rounded.AspectRatio, "Modo de imagen") {
                    showOptions = false
                    showAspect = true
                }
                OptionRow(Icons.Rounded.Timer, "Temporizador") {
                    showOptions = false
                    showSleep = true
                }
                OptionRow(Icons.Rounded.QueueMusic, "Cola (${PlayerEngine.queue.size})") {
                    showOptions = false
                    showQueue = true
                }
                OptionRow(Icons.Rounded.Bookmark, "Marcadores") {
                    showOptions = false
                    showBookmarks = true
                }
                if (!entry.isVideo) {
                    OptionRow(Icons.Rounded.GraphicEq, "Ecualizador") {
                        showOptions = false
                        showEq = true
                    }
                }
                OptionRow(Icons.Rounded.Share, "Compartir con apps") {
                    showOptions = false
                    ShareUtils.share(context2, entry)
                }
            }
        }
    }
    if (showBookmarks) {
        BookmarksDialog(
            key = entry.key,
            positionMs = engine.positionMs,
            bookmarks = bookmarks,
            accent = accent,
            onSeek = {
                PlayerEngine.seekTo(it)
                showBookmarks = false
            },
            onAdd = { label -> vm.store.addBookmark(entry.key, engine.positionMs, label) },
            onRemove = { vm.store.removeBookmark(it) },
            onDismiss = { showBookmarks = false },
        )
    }

    engine.error?.let { error ->
        CyberDialog("error de reproducción", onDismiss = { PlayerEngine.clearError() }, accent = Neon.Danger) {
            Column {
                Text(
                    error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Danger,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "Puede que el códec no esté soportado por el dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
            }
        }
    }
}

@Composable
private fun VideoContent(
    entry: MediaEntry,
    engine: PlayerUiState,
    accent: Color,
    aspectMode: AspectMode,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onSpeed: () -> Unit,
    onAspect: () -> Unit,
    onSleep: () -> Unit,
    onQueue: () -> Unit,
    onOptions: () -> Unit,
    onBack: () -> Unit,
    hudEnabled: Boolean,
    gesturesEnabled: Boolean,
    onBookmarks: () -> Unit,
    onPip: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var hud by remember { mutableStateOf<String?>(null) }
    var hudNonce by remember { mutableIntStateOf(0) }
    var seekPreview by remember { mutableLongStateOf(0L) }
    var draggingSeek by remember { mutableStateOf(false) }
    var brightness by remember {
        val window = context.findActivity()?.window
        val current = window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (current >= 0f) current else 0.5f)
    }

    fun flashHud(text: String) {
        if (!hudEnabled) return
        hud = text
        hudNonce++
    }

    LaunchedEffect(hudNonce) {
        if (hudNonce > 0) {
            delay(1100)
            hud = null
        }
    }
    LaunchedEffect(controlsVisible, engine.isPlaying, locked) {
        if (controlsVisible && engine.isPlaying && !locked) {
            delay(3600)
            controlsVisible = false
        }
    }
    LaunchedEffect(entry.key) {
        controlsVisible = true
    }

    fun applyBrightness(value: Float) {
        brightness = value.coerceIn(0.04f, 1f)
        val window = context.findActivity()?.window ?: return
        val attrs = window.attributes
        attrs.screenBrightness = brightness
        window.attributes = attrs
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(locked, gesturesEnabled) {
                if (locked) return@pointerInput
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = if (gesturesEnabled) {
                        { offset ->
                            val forward = offset.x > size.width / 2f
                            PlayerEngine.seekBy(if (forward) 10_000L else -10_000L)
                            flashHud(if (forward) "▶▶ +10s" else "◀◀ -10s")
                            controlsVisible = true
                        }
                    } else null,
                )
            }
            .pointerInput(locked, gesturesEnabled) {
                if (locked || !gesturesEnabled) return@pointerInput
                var mode = 0
                var totalX = 0f
                var totalY = 0f
                var startPosition = 0L
                var startVolume = 1f
                var startBrightness = 0.5f
                var startX = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        mode = 0
                        totalX = 0f
                        totalY = 0f
                        startPosition = engine.positionMs
                        startVolume = engine.volume
                        startBrightness = brightness
                        startX = offset.x
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        totalX += amount.x
                        totalY += amount.y
                        if (mode == 0 && (abs(totalX) > 22f || abs(totalY) > 22f)) {
                            mode = when {
                                abs(totalX) > abs(totalY) -> 1
                                startX > size.width / 2f -> 2
                                else -> 3
                            }
                        }
                        when (mode) {
                            1 -> {
                                draggingSeek = true
                                val delta = (totalX / size.width * 180_000f).toLong()
                                seekPreview = (startPosition + delta)
                                    .coerceIn(0L, max(engine.durationMs, 1L))
                                flashHud("${if (delta >= 0) "▶▶" else "◀◀"} ${seekPreview.asClock()}")
                            }
                            2 -> {
                                val value = (startVolume - totalY / size.height).coerceIn(0f, 1f)
                                PlayerEngine.setVolume(value)
                                flashHud("VOL ${(value * 100).toInt()}%")
                            }
                            3 -> {
                                val value = (startBrightness - totalY / size.height).coerceIn(0.04f, 1f)
                                applyBrightness(value)
                                flashHud("BRILLO ${(value * 100).toInt()}%")
                            }
                        }
                    },
                    onDragEnd = {
                        if (mode == 1) {
                            PlayerEngine.seekTo(seekPreview)
                        }
                        mode = 0
                        draggingSeek = false
                        hud = null
                    },
                    onDragCancel = {
                        mode = 0
                        draggingSeek = false
                        hud = null
                    },
                )
            },
    ) {
        VideoSurface(
            player = PlayerEngine.player,
            videoWidth = engine.videoWidth,
            videoHeight = engine.videoHeight,
            mode = aspectMode,
            modifier = Modifier.fillMaxSize(),
        )

        val showPoster = !engine.isPlaying && engine.positionMs < 800L
        AnimatedVisibility(
            visible = showPoster,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { PlayerEngine.toggle() },
                contentAlignment = Alignment.Center,
            ) {
                MediaThumb(
                    entry = entry,
                    modifier = Modifier.fillMaxSize(),
                    accent = accent,
                    contentScale = ContentScale.Crop,
                    showFrame = false,
                    corner = 0.dp,
                    overlay = false,
                    showPlayBadge = false,
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.82f),
                                ),
                            ),
                        ),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayButton(engine.isPlaying, accent, 76.dp) { PlayerEngine.toggle() }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "TOCA PARA REPRODUCIR",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }

        if (engine.cues.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible && !locked) 190.dp else 38.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                engine.cues.forEach { cue ->
                    Text(
                        text = cue,
                        style = TextStyle(
                            color = Color.White,
                            shadow = Shadow(color = accent, blurRadius = 10f),
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (engine.isBuffering) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CyberBadge("BUFFER", accent = accent)
                Spacer(Modifier.width(8.dp))
                Text("CARGANDO SEÑAL...", style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { -it / 3 },
            exit = fadeOut() + slideOutVertically { -it / 3 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NeonIconButton(Icons.Rounded.ArrowBack, "Atrás", size = 38.dp, tint = accent, onClick = onBack)
                Spacer(Modifier.width(8.dp))
                MediaThumb(
                    entry = entry,
                    modifier = Modifier.size(42.dp),
                    accent = accent,
                    showFrame = false,
                    showPlayBadge = false,
                )
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${entry.width}×${entry.height} • ${engine.positionMs.asClock()} / ${engine.durationMs.asClock()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                NeonIconButton(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    "Favorito",
                    size = 38.dp,
                    tint = if (isFavorite) Neon.Magenta else accent,
                    onClick = onFavorite,
                )
                Spacer(Modifier.width(4.dp))
                NeonIconButton(
                    Icons.Rounded.Share,
                    "Compartir",
                    size = 38.dp,
                    tint = accent,
                    onClick = { ShareUtils.share(context, entry) },
                )
                Spacer(Modifier.width(4.dp))
                NeonIconButton(
                    Icons.Rounded.Bookmark,
                    "Marcadores",
                    size = 38.dp,
                    tint = accent,
                    onClick = onBookmarks,
                )
                Spacer(Modifier.width(4.dp))
                NeonIconButton(
                    Icons.Rounded.PictureInPicture,
                    "Imagen en imagen",
                    size = 38.dp,
                    tint = accent,
                    onClick = onPip,
                )
                Spacer(Modifier.width(4.dp))
                NeonIconButton(Icons.Rounded.MoreVert, "Más", size = 38.dp, tint = accent, onClick = onOptions)
            }
        }

        AnimatedVisibility(
            visible = controlsVisible && !locked,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CyberChip(engine.speed.asSpeed(), false, accent = accent, leading = Icons.Rounded.Speed, onClick = onSpeed)
                    CyberChip(aspectMode.label, false, accent = accent, leading = Icons.Rounded.AspectRatio, onClick = onAspect)
                    CyberChip(
                        if (engine.sleepTimerEndMs != null) engine.sleepTimerRemainingMs.asClock() else "SUEÑO",
                        engine.sleepTimerEndMs != null,
                        accent = accent,
                        leading = Icons.Rounded.Timer,
                        onClick = onSleep,
                    )
                    Spacer(Modifier.weight(1f))
                    NeonIconButton(
                        if (engine.repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Repetir",
                        size = 32.dp,
                        tint = if (engine.repeatMode != 0) accent else Neon.Dim,
                        selected = engine.repeatMode != 0,
                        onClick = { PlayerEngine.cycleRepeatMode() },
                    )
                    NeonIconButton(
                        Icons.Rounded.Shuffle,
                        "Aleatorio",
                        size = 32.dp,
                        tint = if (engine.shuffle) accent else Neon.Dim,
                        selected = engine.shuffle,
                        onClick = { PlayerEngine.toggleShuffle() },
                    )
                    NeonIconButton(Icons.Rounded.QueueMusic, "Cola", size = 32.dp, tint = accent, onClick = onQueue)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(engine.positionMs.asClock(), style = MaterialTheme.typography.labelSmall, color = accent)
                    NeonSeekBar(
                        positionMs = engine.positionMs,
                        durationMs = engine.durationMs,
                        bufferedMs = engine.bufferedMs,
                        accent = accent,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        onSeek = { PlayerEngine.seekTo(it) },
                    )
                    Text(engine.durationMs.asClock(), style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonIconButton(Icons.Rounded.SkipPrevious, "Anterior", size = 42.dp, tint = accent, onClick = { PlayerEngine.previous() })
                    Spacer(Modifier.width(10.dp))
                    NeonIconButton(Icons.Rounded.FastRewind, "-10s", size = 42.dp, tint = Neon.Dim, onClick = { PlayerEngine.seekBy(-10_000L) })
                    Spacer(Modifier.width(14.dp))
                    PlayButton(engine.isPlaying, accent = accent, size = 66.dp) { PlayerEngine.toggle() }
                    Spacer(Modifier.width(14.dp))
                    NeonIconButton(Icons.Rounded.FastForward, "+10s", size = 42.dp, tint = Neon.Dim, onClick = { PlayerEngine.seekBy(10_000L) })
                    Spacer(Modifier.width(10.dp))
                    NeonIconButton(Icons.Rounded.SkipNext, "Siguiente", size = 42.dp, tint = accent, onClick = { PlayerEngine.next() })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CyberChip("Bloquear gestos", false, accent = accent, leading = Icons.Rounded.Lock) {
                        locked = true
                        controlsVisible = false
                    }
                }
            }
        }

        if (locked) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NeonIconButton(
                    Icons.Rounded.LockOpen,
                    "Desbloquear",
                    size = 40.dp,
                    tint = accent,
                    onClick = {
                        locked = false
                        controlsVisible = true
                    },
                )
            }
            if (hudEnabled && hud != null) {
                HudText(hud.orEmpty(), accent, Modifier.align(Alignment.Center))
            }
        } else if (hudEnabled && hud != null) {
            HudText(hud.orEmpty(), accent, Modifier.align(Alignment.Center))
        }

        if (draggingSeek) {
            Text(
                seekPreview.asClock(),
                style = MaterialTheme.typography.displayLarge,
                color = accent,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun PlayButton(playing: Boolean, accent: Color, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.28f), Neon.Surface.copy(alpha = 0.85f)),
                ),
            )
            .border(1.6.dp, accent, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pausa" else "Reproducir",
            tint = accent,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

@Composable
private fun HudText(text: String, accent: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = accent,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}

@Composable
private fun VideoSurface(
    player: ExoPlayer,
    videoWidth: Int,
    videoHeight: Int,
    mode: AspectMode,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val containerWidth = constraints.maxWidth.toFloat()
        val containerHeight = constraints.maxHeight.toFloat()
        val vw = if (videoWidth > 0) videoWidth.toFloat() else 16f
        val vh = if (videoHeight > 0) videoHeight.toFloat() else 9f
        val containerRatio = containerWidth / containerHeight.coerceAtLeast(1f)
        val videoRatio = vw / vh
        val scale = if (mode == AspectMode.ZOOM) 1.45f else 1f
        val (targetWidth, targetHeight) = when (mode) {
            AspectMode.FIT -> {
                if (containerRatio > videoRatio) {
                    (containerHeight * videoRatio) to containerHeight
                } else {
                    containerWidth to (containerWidth / videoRatio)
                }
            }
            AspectMode.FILL, AspectMode.ZOOM -> {
                if (containerRatio > videoRatio) {
                    containerWidth to (containerWidth / videoRatio)
                } else {
                    (containerHeight * videoRatio) to containerHeight
                }
            }
            AspectMode.STRETCH -> containerWidth to containerHeight
        }
        val widthDp = with(density) { (targetWidth * scale).toDp() }
        val heightDp = with(density) { (targetHeight * scale).toDp() }
        AndroidView(
            factory = { context -> SurfaceView(context) },
            modifier = Modifier.size(widthDp, heightDp),
            update = { view -> player.setVideoSurfaceView(view) },
        )
    }
}

@Composable
private fun AudioContent(
    vm: AppViewModel,
    entry: MediaEntry,
    engine: PlayerUiState,
    accent: Color,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onSpeed: () -> Unit,
    onSleep: () -> Unit,
    onQueue: () -> Unit,
    onEqualizer: () -> Unit,
    onOptions: () -> Unit,
    onBack: () -> Unit,
    onBookmarks: () -> Unit,
) {
    val accent2 = LocalCyber.current.accent2
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        AudioBackdrop(entry = entry, accent = accent, accent2 = accent2)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonIconButton(Icons.Rounded.ArrowBack, "Atrás", size = 38.dp, tint = accent, onClick = onBack)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("ESTACIÓN DE AUDIO", style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
                Text("MP3 // FLAC // AAC", style = MaterialTheme.typography.labelSmall, color = accent)
            }
            NeonIconButton(
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                "Favorito",
                size = 38.dp,
                tint = if (isFavorite) Neon.Magenta else accent,
                onClick = onFavorite,
            )
            Spacer(Modifier.width(4.dp))
            NeonIconButton(
                Icons.Rounded.Share,
                "Compartir",
                size = 38.dp,
                tint = accent,
                onClick = { ShareUtils.share(context, entry) },
            )
            Spacer(Modifier.width(4.dp))
            NeonIconButton(Icons.Rounded.MoreVert, "Más", size = 38.dp, tint = accent, onClick = onOptions)
        }

        Spacer(Modifier.weight(0.5f))

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (engine.lyrics.isNotEmpty()) {
                val artSize = (maxWidth * 0.46f).coerceAtMost(220.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlbumArt(
                        entry = entry,
                        accent = accent,
                        accent2 = accent2,
                        modifier = Modifier.size(artSize),
                    )
                    Spacer(Modifier.width(12.dp))
                    LyricsPanel(
                        lyrics = engine.lyrics,
                        times = engine.lyricTimes,
                        currentIndex = engine.lyricIndex,
                        accent = accent,
                        modifier = Modifier.size(artSize),
                    )
                }
            } else {
                AlbumArt(
                    entry = entry,
                    accent = accent,
                    accent2 = accent2,
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .widthIn(max = 330.dp)
                        .aspectRatio(1f),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = entry.title,
            style = MaterialTheme.typography.headlineMedium,
            color = Neon.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = entry.artist,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(14.dp))
        NeonVisualizer(
            active = engine.isPlaying,
            modifier = Modifier.fillMaxWidth().height(70.dp),
            accent = accent,
            accent2 = accent2,
        )

        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(engine.positionMs.asClock(), style = MaterialTheme.typography.labelSmall, color = accent)
            NeonSeekBar(
                positionMs = engine.positionMs,
                durationMs = engine.durationMs,
                bufferedMs = engine.bufferedMs,
                accent = accent,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                onSeek = { PlayerEngine.seekTo(it) },
            )
            Text(engine.durationMs.asClock(), style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonIconButton(
                if (engine.shuffle) Icons.Rounded.Shuffle else Icons.Rounded.Shuffle,
                "Aleatorio",
                size = 40.dp,
                tint = if (engine.shuffle) accent else Neon.Dim,
                selected = engine.shuffle,
                onClick = { PlayerEngine.toggleShuffle() },
            )
            Spacer(Modifier.width(12.dp))
            NeonIconButton(Icons.Rounded.SkipPrevious, "Anterior", size = 44.dp, tint = accent, onClick = { PlayerEngine.previous() })
            Spacer(Modifier.width(14.dp))
            PlayButton(engine.isPlaying, accent, 72.dp) { PlayerEngine.toggle() }
            Spacer(Modifier.width(14.dp))
            NeonIconButton(Icons.Rounded.SkipNext, "Siguiente", size = 44.dp, tint = accent, onClick = { PlayerEngine.next() })
            Spacer(Modifier.width(12.dp))
            NeonIconButton(
                if (engine.repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                "Repetir",
                size = 40.dp,
                tint = if (engine.repeatMode != 0) accent else Neon.Dim,
                selected = engine.repeatMode != 0,
                onClick = { PlayerEngine.cycleRepeatMode() },
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CyberChip(engine.speed.asSpeed(), false, accent = accent, leading = Icons.Rounded.Speed, onClick = onSpeed)
            CyberChip("EQ", false, accent = accent, leading = Icons.Rounded.Tune, onClick = onEqualizer)
            CyberChip(
                if (engine.sleepTimerEndMs != null) engine.sleepTimerRemainingMs.asClock() else "SUEÑO",
                engine.sleepTimerEndMs != null,
                accent = accent,
                leading = Icons.Rounded.Timer,
                onClick = onSleep,
            )
            CyberChip("COLA ${PlayerEngine.queue.size}", false, accent = accent, leading = Icons.Rounded.QueueMusic, onClick = onQueue)
            CyberChip("MARCADORES", false, accent = accent, leading = Icons.Rounded.Bookmark, onClick = onBookmarks)
            CyberChip("COMPARTIR", false, accent = accent, leading = Icons.Rounded.Share) {
                ShareUtils.share(context, entry)
            }
        }
        Spacer(Modifier.weight(0.5f))
        }
    }
}

@Composable
private fun AlbumArt(entry: MediaEntry, accent: Color, accent2: Color, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(14.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                    ),
                ),
        )
        NeonPanel(
            modifier = Modifier.fillMaxSize(),
            accent = accent,
            corner = 22.dp,
        ) {
            MediaThumb(
                entry = entry,
                modifier = Modifier.fillMaxSize(),
                accent = accent,
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.35f)),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CyberBadge(if (entry.displayName.endsWith(".mp3", true)) "MP3" else "AUDIO", accent = accent)
                if (entry.album.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    CyberBadge(entry.album, accent = accent2)
                }
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    lyrics: List<String>,
    times: List<Long>,
    currentIndex: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex, lyrics.size) {
        if (currentIndex in lyrics.indices) listState.animateScrollToItem(currentIndex)
    }
    NeonPanel(modifier = modifier, accent = accent, corner = 18.dp) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CyberBadge("LETRAS", accent = accent)
                Spacer(Modifier.weight(1f))
                Text(
                    "${(currentIndex + 1).coerceAtLeast(0)}/${lyrics.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(lyrics.size) { index ->
                    val active = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { times.getOrNull(index)?.let { PlayerEngine.seekTo(it) } }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(if (active) accent else Neon.Dim2),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            lyrics[index],
                            style = if (active) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                            color = if (active) accent else Neon.Dim,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioBackdrop(entry: MediaEntry, accent: Color, accent2: Color) {
    Box(Modifier.fillMaxSize()) {
        MediaThumb(
            entry = entry,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.35f
                    scaleY = 1.35f
                    alpha = 0.42f
                }
                .blur(46.dp),
            accent = accent,
            contentScale = ContentScale.Crop,
            showFrame = false,
            corner = 0.dp,
            overlay = false,
            showPlayBadge = false,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Neon.Bg.copy(alpha = 0.58f),
                            Neon.Bg.copy(alpha = 0.86f),
                            Neon.Bg.copy(alpha = 0.97f),
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(accent2.copy(alpha = 0.10f), Color.Transparent),
                    ),
                ),
        )
    }
}

@Composable
private fun SpeedDialog(
    current: Float,
    accent: Color,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f)
    CyberDialog("velocidad", onDismiss = onDismiss, accent = accent) {
        Column {
            speeds.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { speed ->
                        CyberChip(
                            speed.asSpeed(),
                            abs(current - speed) < 0.01f,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                        ) { onSelect(speed) }
                    }
                    if (row.size < 3) Spacer(Modifier.weight((3 - row.size).toFloat()))
                }
            }
        }
    }
}

@Composable
private fun AspectDialog(
    current: AspectMode,
    accent: Color,
    onSelect: (AspectMode) -> Unit,
    onDismiss: () -> Unit,
) {
    CyberDialog("modo de imagen", onDismiss = onDismiss, accent = accent) {
        Column {
            AspectMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(mode) }
                        .padding(vertical = 11.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (mode == current) accent else Neon.Dim2),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (mode == current) accent else Neon.Text,
                    )
                }
            }
            Text(
                "El modo de imagen se aplica a la vista previa del reproductor.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
        }
    }
}

@Composable
private fun SleepDialog(
    activeEnd: Long?,
    accent: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(5, 10, 15, 30, 45, 60, 90, 120)
    CyberDialog("temporizador de sueño", onDismiss = onDismiss, accent = accent) {
        Column {
            if (activeEnd != null) {
                NeonIconButton(Icons.Rounded.Timer, "Cancelar", size = 34.dp, tint = Neon.Danger) {
                    onSelect(0)
                }
                Spacer(Modifier.height(6.dp))
            }
            options.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { minutes ->
                        CyberChip("${minutes}m", false, accent = accent, modifier = Modifier.weight(1f)) {
                            onSelect(minutes)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "La reproducción se pausará al terminar el tiempo.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
        }
    }
}

@Composable
private fun QueueDialog(
    queue: List<MediaEntry>,
    currentKey: String?,
    accent: Color,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    CyberDialog("cola de reproducción", onDismiss = onDismiss, accent = accent) {
        Column {
            Text(
                "${queue.size} PISTAS EN COLA",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CyberChip("Guardar", false, accent = accent, leading = Icons.Rounded.PlaylistAdd, onClick = onSave)
                CyberChip("Limpiar", false, accent = Neon.Danger, leading = Icons.Rounded.Delete, onClick = onClear)
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(queue.size) { index ->
                    val item = queue[index]
                    val selected = item.key == currentKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) accent.copy(alpha = 0.12f) else Color.Transparent)
                            .pointerInput(index, queue.size) {
                                if (queue.size < 2) return@pointerInput
                                var totalY = 0f
                                val rowHeight = size.height.toFloat()
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { totalY = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        totalY += amount.y
                                        if (rowHeight > 0f && abs(totalY) > rowHeight / 2f) {
                                            val target = (index + if (totalY > 0f) 1 else -1)
                                                .coerceIn(0, queue.lastIndex)
                                            if (target != index) {
                                                onMove(index, target)
                                                totalY = 0f
                                            }
                                        }
                                    },
                                    onDragEnd = { totalY = 0f },
                                    onDragCancel = { totalY = 0f },
                                )
                            }
                            .clickable { onSelect(index) }
                            .padding(vertical = 7.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "%02d".format(index + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) accent else Neon.Dim2,
                        )
                        Spacer(Modifier.width(10.dp))
                        MediaThumb(item, Modifier.size(36.dp), accent = accent, showFrame = false)
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) accent else Neon.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (item.isVideo) "VIDEO • ${item.durationMs.asClock()}" else item.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = Neon.Dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        NeonIconButton(
                            Icons.Rounded.ArrowUpward,
                            "Subir en la cola",
                            size = 24.dp,
                            tint = if (index > 0) accent else Neon.Dim2,
                            onClick = { if (index > 0) onMove(index, index - 1) },
                        )
                        NeonIconButton(
                            Icons.Rounded.ArrowDownward,
                            "Bajar en la cola",
                            size = 24.dp,
                            tint = if (index < queue.lastIndex) accent else Neon.Dim2,
                            onClick = { if (index < queue.lastIndex) onMove(index, index + 1) },
                        )
                        if (!selected) {
                            Spacer(Modifier.width(4.dp))
                            NeonIconButton(
                                Icons.Rounded.Delete,
                                "Quitar de la cola",
                                size = 28.dp,
                                tint = Neon.Danger,
                                onClick = { onRemove(index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerDialog(
    controller: EqualizerController,
    accent: Color,
    onDismiss: () -> Unit,
) {
    var enabled by remember { mutableStateOf(controller.isEnabled) }
    var bands by remember { mutableStateOf(controller.bands()) }
    var presets by remember { mutableStateOf(controller.presetNames()) }
    CyberDialog("ecualizador", onDismiss = onDismiss, accent = accent) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "ECUALIZADOR ACTIVO",
                    style = MaterialTheme.typography.labelLarge,
                    color = Neon.Text,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = enabled,
                    onCheckedChange = {
                        enabled = it
                        controller.setEnabled(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = accent,
                        checkedTrackColor = accent.copy(alpha = 0.35f),
                        uncheckedThumbColor = Neon.Dim,
                        uncheckedTrackColor = Neon.Surface3,
                    ),
                )
            }
            if (!controller.isAvailable) {
                Text(
                    "Este dispositivo no expone un ecualizador para la sesión de audio actual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
            } else {
                bands.forEach { band ->
                    val range = (band.maxMb - band.minMb).toFloat().coerceAtLeast(1f)
                    val normalized = ((band.levelMb - band.minMb).toFloat() / range).coerceIn(0f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${band.centerHz}HZ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neon.Dim,
                            modifier = Modifier.width(58.dp),
                        )
                        CyberSlider(
                            value = normalized,
                            onValueChange = { value ->
                                val level = (band.minMb + value * range).toInt().toShort()
                                controller.setBand(band.index, level)
                                bands = bands.map {
                                    if (it.index == band.index) it.copy(levelMb = level) else it
                                }
                            },
                            modifier = Modifier.weight(1f),
                            accent = accent,
                        )
                    }
                }
                if (presets.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("PRESETS", style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presets.take(8).forEach { preset ->
                            CyberChip(preset, false, accent = accent) {
                                controller.usePreset(preset)
                                bands = controller.bands()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarksDialog(
    key: String,
    positionMs: Long,
    bookmarks: List<Bookmark>,
    accent: Color,
    onSeek: (Long) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember { mutableStateOf("") }
    val visible = bookmarks.filter { it.key == key }
    CyberDialog("marcadores", onDismiss = onDismiss, accent = accent) {
        Column {
            Text(
                "Posición actual: ${positionMs.asClock()}",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            Spacer(Modifier.height(10.dp))
            if (visible.isEmpty()) {
                Text(
                    "Todavía no hay marcadores para esta pista.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(visible, key = { it.createdAt }) { bookmark ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(Neon.Surface2.copy(alpha = 0.55f))
                                .clickable { onSeek(bookmark.positionMs) }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    bookmark.label.ifBlank { "Marcador" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Neon.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    bookmark.positionMs.asClock(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                            }
                            NeonIconButton(
                                Icons.Rounded.Delete,
                                "Borrar marcador",
                                size = 28.dp,
                                tint = Neon.Danger,
                                onClick = { onRemove(bookmark.createdAt) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                singleLine = true,
                placeholder = { Text("ETIQUETA DEL MARCADOR", style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Neon.Dim2.copy(alpha = 0.5f),
                    cursorColor = accent,
                    focusedTextColor = Neon.Text,
                    unfocusedTextColor = Neon.Text,
                ),
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(Modifier.height(10.dp))
            NeonButton(
                text = "Guardar marcador",
                icon = Icons.Rounded.BookmarkAdd,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onAdd(label.ifBlank { "Marcador ${visible.size + 1}" })
                    label = ""
                },
            )
        }
    }
}

@Composable
private fun OptionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LocalCyber.current.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(11.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Neon.Text)
    }
}

