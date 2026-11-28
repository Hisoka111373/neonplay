@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.apkscode.neonplay.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkscode.neonplay.LocalMediaDeleteHandler
import com.apkscode.neonplay.data.LibraryTab
import com.apkscode.neonplay.data.MediaEntry
import com.apkscode.neonplay.data.Playlist
import com.apkscode.neonplay.data.SmartRule
import com.apkscode.neonplay.data.SortMode
import com.apkscode.neonplay.data.VideoFolder
import com.apkscode.neonplay.playback.PlayerEngine
import com.apkscode.neonplay.ui.AppViewModel
import com.apkscode.neonplay.ui.LibraryScrollSnapshot
import com.apkscode.neonplay.ui.components.CyberBadge
import com.apkscode.neonplay.ui.components.CyberChip
import com.apkscode.neonplay.ui.components.CyberDialog
import com.apkscode.neonplay.ui.components.CyberTopBar
import com.apkscode.neonplay.ui.components.EmptyState
import com.apkscode.neonplay.ui.components.GlitchText
import com.apkscode.neonplay.ui.components.MediaThumb
import com.apkscode.neonplay.ui.components.MiniProgressBar
import com.apkscode.neonplay.ui.components.NeonButton
import com.apkscode.neonplay.ui.components.NeonIconButton
import com.apkscode.neonplay.ui.components.NeonPanel
import com.apkscode.neonplay.ui.components.NeonVisualizer
import com.apkscode.neonplay.ui.components.SectionLabel
import com.apkscode.neonplay.ui.components.WarningBanner
import com.apkscode.neonplay.ui.theme.LocalCyber
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.util.asBytes
import com.apkscode.neonplay.util.asClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import kotlin.math.max

@Composable
fun LibraryScreen(vm: AppViewModel) {
    val videos by vm.videos.collectAsState()
    val folders by vm.videoFolders.collectAsState()
    val audio by vm.audio.collectAsState()
    val loading by vm.loading.collectAsState()
    val error by vm.error.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val trash by vm.store.trash.collectAsState()
    val trashItems by vm.trashItems.collectAsState()
    val playlists by vm.store.playlists.collectAsState()
    val stats by vm.store.stats.collectAsState()
    val player by PlayerEngine.state.collectAsState()
    val palette = LocalCyber.current
    val accent = palette.accent
    val context = LocalContext.current
    val deleteHandler = LocalMediaDeleteHandler.current

    var showSearch by remember { mutableStateOf(false) }
    var optionsEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var addToListEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var createList by remember { mutableStateOf(false) }
    var createSmartList by remember { mutableStateOf(false) }
    var pendingAdd by remember { mutableStateOf<MediaEntry?>(null) }
    var exportTarget by remember { mutableStateOf<Playlist?>(null) }
    var exportName by remember { mutableStateOf("") }
    var deleteList by remember { mutableStateOf<Playlist?>(null) }
    var renameList by remember { mutableStateOf<Playlist?>(null) }
    var permanentEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("ARCHIVO NO DISPONIBLE")
                    val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                    vm.importM3U(text)
                }
                withContext(Dispatchers.Main) {
                    val message = result.fold(
                        onSuccess = { "$it pistas enlazadas" },
                        onFailure = { "No se pudo importar el M3U" },
                    )
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl"),
    ) { uri ->
        val target = exportTarget
        exportTarget = null
        exportName = ""
        if (uri != null && target != null) {
            scope.launch(Dispatchers.IO) {
                val ok = runCatching {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("ARCHIVO NO DISPONIBLE")
                    stream.use { output ->
                        OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
                            writer.write(vm.exportM3U(target))
                        }
                    }
                    true
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) "M3U exportado" else "No se pudo exportar el M3U",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val allMedia = remember(videos, audio) { videos + audio }
    val byKey = remember(allMedia) { allMedia.associateBy { it.key } }
    val openFolderId = vm.videoFolderId
    val openFolder = folders.firstOrNull { it.id == openFolderId }
    val base = when (vm.tab) {
        LibraryTab.VIDEOS -> if (openFolderId != null) {
            videos.filter {
                it.bucketId.ifBlank { it.bucketDisplayName.ifBlank { "ROOT" } } == openFolderId
            }
        } else videos
        LibraryTab.MUSIC -> audio
        LibraryTab.FAVORITES -> allMedia.filter { it.key in favorites }
        LibraryTab.LISTS -> emptyList()
        LibraryTab.TRASH -> trashItems
    }
    val filtered = remember(base, vm.searchQuery, vm.sortMode, stats) {
        val query = vm.searchQuery.trim().lowercase()
        val searched = if (query.isEmpty()) base else base.filter {
            it.title.lowercase().contains(query) ||
                it.artist.lowercase().contains(query) ||
                it.album.lowercase().contains(query) ||
                it.displayName.lowercase().contains(query)
        }
        when (vm.sortMode) {
            SortMode.DATE -> searched.sortedByDescending { it.dateAdded }
            SortMode.NAME -> searched.sortedBy { it.title.lowercase() }
            SortMode.DURATION -> searched.sortedByDescending { it.durationMs }
            SortMode.SIZE -> searched.sortedByDescending { it.sizeBytes }
            SortMode.PLAYED -> searched.sortedWith(
                compareByDescending<MediaEntry> { stats[it.key]?.count ?: 0 }
                    .thenByDescending { stats[it.key]?.lastPlayed ?: 0L }
                    .thenByDescending { it.dateAdded },
            )
        }
    }

    val scrollKey = vm.libraryScrollKey()
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val useGrid = vm.tab == LibraryTab.VIDEOS && vm.gridMode

    LaunchedEffect(scrollKey, filtered) {
        if (filtered.isEmpty()) return@LaunchedEffect
        val snapshot = vm.consumeLibraryScroll(scrollKey) ?: return@LaunchedEffect
        val target = snapshot.anchorKey?.let { key -> filtered.indexOfFirst { it.key == key } }
            ?.takeIf { it >= 0 }
            ?: snapshot.index.coerceIn(filtered.indices)
        if (useGrid) {
            gridState.scrollToItem(target, snapshot.offset)
        } else {
            listState.scrollToItem(target, snapshot.offset)
        }
    }

    LaunchedEffect(scrollKey, gridState, listState, filtered) {
        snapshotFlow {
            if (useGrid) {
                gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
            } else {
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
            }
        }.collect { (index, offset) ->
            if (vm.hasLibraryScroll(scrollKey)) return@collect
            val anchor = filtered.getOrNull(index)?.key
            vm.saveLibraryScroll(scrollKey, LibraryScrollSnapshot(anchor, index, offset))
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        if (vm.tab == LibraryTab.VIDEOS && openFolderId != null) {
            CyberTopBar(
                title = openFolder?.name ?: "VIDEOS",
                subtitle = "${filtered.size} VIDEOS",
                onBack = { vm.closeVideoFolder() },
                accent = accent,
            )
        } else {
            Header(
                accent = accent,
                onSearch = { showSearch = !showSearch },
                onRefresh = { vm.refresh() },
                onSettings = { vm.openSettings() },
            )
        }
        if (showSearch) {
            SearchField(vm.searchQuery, accent) { vm.searchQuery = it }
        }
        TabsBar(
            current = vm.tab,
            videos = videos.size,
            audio = audio.size,
            favorites = favorites.count { it in byKey },
            lists = playlists.size,
            trash = trashItems.size,
            accent = accent,
            onSelect = { vm.selectTab(it) },
        )
        if (vm.tab == LibraryTab.VIDEOS && openFolderId == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                CyberChip("Todos", !vm.videoFoldersShown, accent = accent) {
                    vm.showVideoFolders(false)
                }
                CyberChip(
                    "Carpetas ${folders.size}",
                    vm.videoFoldersShown,
                    leading = Icons.Rounded.Folder,
                    accent = accent,
                ) {
                    vm.showVideoFolders(true)
                }
            }
        }
        if (error != null) {
            WarningBanner(
                text = error.orEmpty(),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                onDismiss = { vm.clearError() },
            )
        }
        if (vm.tab == LibraryTab.TRASH) {
            TrashToolbar(
                count = filtered.size,
                accent = accent,
                onRestoreAll = {
                    vm.restoreFromTrash(trashItems)
                    vm.selectTab(LibraryTab.VIDEOS)
                },
                onEmpty = { confirmEmptyTrash = true },
            )
        } else if (vm.tab != LibraryTab.LISTS) {
            LibraryToolbar(
                count = filtered.size,
                gridMode = vm.gridMode,
                sortMode = vm.sortMode,
                sortOpen = sortOpen,
                accent = accent,
                onPlayAll = { if (filtered.isNotEmpty()) vm.play(filtered, 0) },
                onShuffle = {
                    if (filtered.isNotEmpty()) vm.playPlaylist(filtered.shuffled(), shuffle = true)
                },
                onSortOpen = { sortOpen = it },
                onSort = { vm.sortMode = it },
                onToggleGrid = { vm.gridMode = !vm.gridMode },
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                vm.tab == LibraryTab.LISTS -> PlaylistContent(
                    playlists = playlists,
                    byKey = byKey,
                    accent = accent,
                    onCreate = { createList = true },
                    onCreateSmart = { createSmartList = true },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onResolve = { vm.resolvePlaylist(it) },
                    onPlay = { playlist ->
                        val entries = vm.resolvePlaylist(playlist)
                        if (entries.isNotEmpty()) vm.playPlaylist(entries)
                    },
                    onDelete = { deleteList = it },
                    onRename = { renameList = it },
                    onExport = { playlist ->
                        exportTarget = playlist
                        exportName = "${playlist.name}.m3u"
                    },
                    onMove = { playlist, from, to ->
                        vm.store.moveInPlaylist(playlist.id, from, to)
                    },
                )
                vm.tab == LibraryTab.VIDEOS &&
                    vm.videoFoldersShown &&
                    openFolderId == null -> FolderGrid(
                    folders = folders,
                    accent = accent,
                    onOpen = { vm.openVideoFolder(it) },
                )
                loading && allMedia.isEmpty() -> LoadingState(accent)
                filtered.isEmpty() -> EmptyState(
                    icon = when (vm.tab) {
                        LibraryTab.VIDEOS -> Icons.Rounded.VideoLibrary
                        LibraryTab.MUSIC -> Icons.Rounded.MusicNote
                        LibraryTab.TRASH -> Icons.Rounded.Delete
                        else -> Icons.Rounded.FavoriteBorder
                    },
                    title = if (vm.searchQuery.isBlank()) "sin señal" else "sin resultados",
                    subtitle = when {
                        vm.searchQuery.isNotBlank() -> "Prueba con otro término de búsqueda."
                        vm.tab == LibraryTab.VIDEOS -> "No hay videos en este dispositivo. Añade archivos y pulsa refrescar."
                        vm.tab == LibraryTab.MUSIC -> "No hay audio MP3 o música detectada."
                        vm.tab == LibraryTab.TRASH -> "La papelera está vacía. Los archivos movidos aquí aparecerán en esta pestaña."
                        vm.tab == LibraryTab.LISTS -> "Crea listas para mezclar videos y música en tu propio orden."
                        else -> "Marca tus videos y canciones favoritas con el corazón."
                    },
                    modifier = Modifier.align(Alignment.Center),
                    accent = accent,
                )
                vm.tab == LibraryTab.VIDEOS && vm.gridMode -> LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(158.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    gridItems(filtered, key = { it.key }) { entry ->
                        VideoCard(
                            entry = entry,
                            accent = accent,
                            isFavorite = entry.key in favorites,
                            isPlaying = player.mediaKey == entry.key,
                            playCount = stats[entry.key]?.count ?: 0,
                            onClick = {
                                val index = filtered.indexOfFirst { it.key == entry.key }
                                vm.play(filtered, max(index, 0))
                            },
                            onOptions = { optionsEntry = entry },
                        )
                    }
                }
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    lazyItems(filtered, key = { it.key }) { entry ->
                        MediaRow(
                            entry = entry,
                            accent = accent,
                            isFavorite = entry.key in favorites,
                            isPlaying = player.mediaKey == entry.key,
                            isAudioPlaying = player.isPlaying,
                            playCount = stats[entry.key]?.count ?: 0,
                            onClick = {
                                val index = filtered.indexOfFirst { it.key == entry.key }
                                vm.play(filtered, max(index, 0))
                            },
                            onFavorite = { vm.store.toggleFavorite(entry.key) },
                            onOptions = { optionsEntry = entry },
                        )
                    }
                }
            }
        }

        MiniPlayer(
            vm = vm,
            player = player,
            accent = accent,
        )
        BottomBar(
            accent = accent,
            onLibrary = { vm.selectTab(LibraryTab.VIDEOS) },
            onEditor = { vm.openEditor() },
            onSettings = { vm.openSettings() },
        )
    }

    optionsEntry?.let { entry ->
        CyberDialog(title = "opciones", onDismiss = { optionsEntry = null }, accent = accent) {
            Column {
                if (vm.tab == LibraryTab.TRASH) {
                    ActionRow(Icons.Rounded.Refresh, "Restaurar") {
                        optionsEntry = null
                        vm.restoreFromTrash(listOf(entry))
                    }
                    ActionRow(Icons.Rounded.Delete, "Borrar definitivamente") {
                        optionsEntry = null
                        permanentEntry = entry
                    }
                } else {
                    ActionRow(Icons.Rounded.PlayArrow, "Reproducir ahora") {
                        optionsEntry = null
                        vm.playEntry(entry)
                    }
                    ActionRow(Icons.Rounded.PlaylistPlay, "Reproducir siguiente") {
                        optionsEntry = null
                        PlayerEngine.enqueueNext(context, entry)
                    }
                    ActionRow(
                        if (entry.key in favorites) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        if (entry.key in favorites) "Quitar de favoritos" else "Añadir a favoritos",
                    ) {
                        vm.store.toggleFavorite(entry.key)
                        optionsEntry = null
                    }
                    ActionRow(Icons.Rounded.PlaylistAdd, "Añadir a una lista") {
                        optionsEntry = null
                        addToListEntry = entry
                    }
                    if (entry.isVideo) {
                        ActionRow(Icons.Rounded.Tune, "Editar video") {
                            optionsEntry = null
                            vm.openEditor(entry)
                        }
                    }
                    ActionRow(Icons.Rounded.Share, "Compartir") {
                        optionsEntry = null
                        shareEntry(context, entry)
                    }
                    ActionRow(Icons.Rounded.Delete, "Mover a papelera") {
                        optionsEntry = null
                        vm.moveToTrash(listOf(entry))
                    }
                }
            }
        }
    }

    addToListEntry?.let { entry ->
        CyberDialog(title = "añadir a lista", onDismiss = { addToListEntry = null }, accent = accent) {
            Column {
                if (playlists.isEmpty()) {
                    Text(
                        "Todavía no tienes listas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neon.Dim,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                playlists.forEach { playlist ->
                    ActionRow(Icons.Rounded.PlaylistAdd, "${playlist.name} (${playlist.keys.size})") {
                        vm.store.addToPlaylist(playlist.id, listOf(entry.key))
                        addToListEntry = null
                    }
                }
                Spacer(Modifier.height(8.dp))
                NeonButton(
                    text = "Crear lista nueva",
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        pendingAdd = entry
                        addToListEntry = null
                        createList = true
                    },
                )
            }
        }
    }

    if (createList) {
        var name by remember { mutableStateOf("") }
        CyberDialog(title = "nueva lista", onDismiss = { createList = false }, accent = accent) {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("NOMBRE DE LA LISTA", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = neonFieldColors(accent),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Crear",
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val playlist = vm.store.createPlaylist(name)
                        pendingAdd?.let { vm.store.addToPlaylist(playlist.id, listOf(it.key)) }
                        pendingAdd = null
                        createList = false
                    },
                )
            }
        }
    }

    if (createSmartList) {
        var name by remember { mutableStateOf("") }
        var rule by remember { mutableStateOf(SmartRule.RECENT) }
        CyberDialog(title = "lista inteligente", onDismiss = { createSmartList = false }, accent = accent) {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("NOMBRE DE LA LISTA", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = neonFieldColors(accent),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text("REGLA", style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmartRule.entries.forEach { option ->
                        CyberChip(option.label, option == rule, accent = accent) { rule = option }
                    }
                }
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Crear",
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        vm.store.createSmartPlaylist(name, rule)
                        createSmartList = false
                    },
                )
            }
        }
    }

    exportTarget?.let { playlist ->
        CyberDialog(title = "exportar m3u", onDismiss = { exportTarget = null }, accent = accent) {
            Column {
                Text(
                    "Guarda \"${playlist.name}\" como lista M3U.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = exportName,
                    onValueChange = { exportName = it },
                    singleLine = true,
                    placeholder = { Text("NOMBRE DEL ARCHIVO", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = neonFieldColors(accent),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Guardar",
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val name = exportName.trim().ifBlank { playlist.name }
                        exportLauncher.launch(if (name.contains('.')) name else "$name.m3u")
                    },
                )
            }
        }
    }

    deleteList?.let { playlist ->
        CyberDialog(title = "borrar lista", onDismiss = { deleteList = null }, accent = accent) {
            Column {
                Text(
                    "¿Borrar \"${playlist.name}\"? Los archivos no se eliminan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Borrar",
                    icon = Icons.Rounded.Delete,
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Danger,
                    onClick = {
                        vm.store.deletePlaylist(playlist.id)
                        deleteList = null
                    },
                )
            }
        }
    }

    renameList?.let { playlist ->
        var name by remember { mutableStateOf(playlist.name) }
        CyberDialog(title = "renombrar lista", onDismiss = { renameList = null }, accent = accent) {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = neonFieldColors(accent),
                    shape = RoundedCornerShape(10.dp),
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Guardar",
                    icon = Icons.Rounded.Edit,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        vm.store.renamePlaylist(playlist.id, name)
                        renameList = null
                    },
                )
            }
        }
    }

    permanentEntry?.let { entry ->
        CyberDialog(title = "borrar definitivamente", onDismiss = { permanentEntry = null }, accent = accent) {
            Column {
                Text(
                    "Esto borrará \"${entry.title}\" del dispositivo. No se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Borrar",
                    icon = Icons.Rounded.Delete,
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Danger,
                    onClick = {
                        deleteHandler(listOf(entry.uri))
                        permanentEntry = null
                    },
                )
            }
        }
    }

    if (confirmEmptyTrash) {
        CyberDialog(title = "vaciar papelera", onDismiss = { confirmEmptyTrash = false }, accent = accent) {
            Column {
                Text(
                    "Se borrarán definitivamente ${trash.size} archivos. No se puede deshacer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(14.dp))
                NeonButton(
                    text = "Vaciar papelera",
                    icon = Icons.Rounded.Delete,
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Danger,
                    onClick = {
                        deleteHandler(trashItems.map { it.uri })
                        confirmEmptyTrash = false
                    },
                )
            }
        }
    }
}

@Composable
private fun FolderGrid(
    folders: List<VideoFolder>,
    accent: Color,
    onOpen: (String) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        if (folders.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Folder,
                title = "sin carpetas",
                subtitle = "No hay carpetas de video en este dispositivo.",
                modifier = Modifier.align(Alignment.Center),
                accent = accent,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(158.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                gridItems(folders, key = { it.id }) { folder ->
                    NeonPanel(
                        modifier = Modifier.clickable { onOpen(folder.id) },
                        accent = accent,
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                                val cover = folder.cover
                                if (cover != null) {
                                    MediaThumb(
                                        entry = cover,
                                        modifier = Modifier.fillMaxSize(),
                                        accent = accent,
                                    )
                                } else {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Neon.Surface.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Folder,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }
                                CyberBadge(
                                    text = "${folder.count} VIDEOS • ${folder.durationMs.asClock()}",
                                    accent = accent,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(7.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = Neon.Text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(
    accent: Color,
    onSearch: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                GlitchText(
                    text = "NEON",
                    style = MaterialTheme.typography.headlineLarge,
                )
                Text(
                    text = "PLAY",
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "v1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim2,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = "CYBER MEDIA STATION // 88.4 MHz",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
            )
        }
        NeonIconButton(Icons.Rounded.Search, "Buscar", size = 38.dp, tint = accent, onClick = onSearch)
        Spacer(Modifier.width(6.dp))
        NeonIconButton(Icons.Rounded.Refresh, "Refrescar", size = 38.dp, tint = accent, onClick = onRefresh)
        Spacer(Modifier.width(6.dp))
        NeonIconButton(Icons.Rounded.Settings, "Ajustes", size = 38.dp, tint = accent, onClick = onSettings)
    }
}

@Composable
private fun SearchField(query: String, accent: Color, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        singleLine = true,
        placeholder = {
            Text(
                "BUSCAR TÍTULO, ARTISTA O ARCHIVO",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim2,
            )
        },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = neonFieldColors(accent),
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun neonFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = Neon.Dim2.copy(alpha = 0.5f),
    cursorColor = accent,
    focusedTextColor = Neon.Text,
    unfocusedTextColor = Neon.Text,
    focusedContainerColor = Neon.Surface.copy(alpha = 0.7f),
    unfocusedContainerColor = Neon.Surface.copy(alpha = 0.55f),
)

@Composable
private fun TabsBar(
    current: LibraryTab,
    videos: Int,
    audio: Int,
    favorites: Int,
    lists: Int,
    trash: Int,
    accent: Color,
    onSelect: (LibraryTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        CyberChip("Videos $videos", current == LibraryTab.VIDEOS, accent = accent) {
            onSelect(LibraryTab.VIDEOS)
        }
        CyberChip("Música $audio", current == LibraryTab.MUSIC, accent = accent) {
            onSelect(LibraryTab.MUSIC)
        }
        CyberChip("Favoritos $favorites", current == LibraryTab.FAVORITES, accent = accent) {
            onSelect(LibraryTab.FAVORITES)
        }
        CyberChip("Listas $lists", current == LibraryTab.LISTS, accent = accent) {
            onSelect(LibraryTab.LISTS)
        }
        CyberChip("Papelera $trash", current == LibraryTab.TRASH, accent = accent) {
            onSelect(LibraryTab.TRASH)
        }
    }
}

@Composable
private fun LibraryToolbar(
    count: Int,
    gridMode: Boolean,
    sortMode: SortMode,
    sortOpen: Boolean,
    accent: Color,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onSortOpen: (Boolean) -> Unit,
    onSort: (SortMode) -> Unit,
    onToggleGrid: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$count ELEMENTOS",
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
            modifier = Modifier.weight(1f),
        )
        CyberChip("Play", false, accent = accent, leading = Icons.Rounded.PlayArrow, onClick = onPlayAll)
        Spacer(Modifier.width(6.dp))
        CyberChip("Mix", false, accent = accent, leading = Icons.Rounded.Shuffle, onClick = onShuffle)
        Spacer(Modifier.width(6.dp))
        Box {
            NeonIconButton(
                Icons.Rounded.Sort,
                "Ordenar",
                size = 32.dp,
                tint = accent,
                onClick = { onSortOpen(true) },
            )
            DropdownMenu(
                expanded = sortOpen,
                onDismissRequest = { onSortOpen(false) },
                modifier = Modifier.background(Neon.Surface2),
            ) {
                SortMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (mode == sortMode) accent else Neon.Text,
                            )
                        },
                        onClick = {
                            onSort(mode)
                            onSortOpen(false)
                        },
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        NeonIconButton(
            if (gridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
            "Vista",
            size = 32.dp,
            tint = accent,
            onClick = onToggleGrid,
        )
    }
}

@Composable
private fun TrashToolbar(
    count: Int,
    accent: Color,
    onRestoreAll: () -> Unit,
    onEmpty: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$count EN PAPELERA",
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
            modifier = Modifier.weight(1f),
        )
        CyberChip("Restaurar", false, accent = accent, leading = Icons.Rounded.Refresh, onClick = onRestoreAll)
        Spacer(Modifier.width(6.dp))
        CyberChip("Vaciar", false, accent = accent, leading = Icons.Rounded.Delete, onClick = onEmpty)
    }
}

@Composable
private fun VideoCard(
    entry: MediaEntry,
    accent: Color,
    isFavorite: Boolean,
    isPlaying: Boolean,
    playCount: Int,
    onClick: () -> Unit,
    onOptions: () -> Unit,
) {
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(if (isPlaying) accent.copy(alpha = 0.10f) else Neon.Surface.copy(alpha = 0.6f))
            .border(
                1.dp,
                if (isPlaying) accent.copy(alpha = 0.85f) else Neon.Dim2.copy(alpha = 0.35f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(7.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            MediaThumb(
                entry = entry,
                modifier = Modifier.fillMaxSize(),
                accent = accent,
                showPlayBadge = true,
            )
            if (playCount > 0) {
                CyberBadge(
                    text = "$playCount REPROD.",
                    accent = Neon.Magenta,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp),
                )
            }
            CyberBadge(
                text = entry.durationMs.asClock(),
                accent = accent,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(7.dp),
            )
            if (entry.width > 0 && entry.height > 0) {
                CyberBadge(
                    text = if (entry.height >= entry.width) "9:16" else "16:9",
                    accent = Neon.Magenta,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp),
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (isFavorite) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Neon.Magenta,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onOptions),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Opciones",
                        tint = Neon.Text,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            if (isPlaying) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            color = Neon.Text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "${entry.width}×${entry.height} • ${entry.sizeBytes.asBytes()}",
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MediaRow(
    entry: MediaEntry,
    accent: Color,
    isFavorite: Boolean,
    isPlaying: Boolean,
    isAudioPlaying: Boolean,
    playCount: Int,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onOptions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isPlaying) accent.copy(alpha = 0.10f) else Neon.Surface.copy(alpha = 0.5f))
            .border(
                1.dp,
                if (isPlaying) accent.copy(alpha = 0.75f) else Neon.Dim2.copy(alpha = 0.25f),
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp)) {
            MediaThumb(entry, Modifier.fillMaxSize(), accent = accent)
            if (isPlaying) {
                NeonVisualizer(
                    active = isAudioPlaying,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(15.dp)
                        .padding(horizontal = 4.dp),
                    bars = 10,
                    accent = accent,
                    accent2 = LocalCyber.current.accent2,
                )
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlaying) accent else Neon.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            val details = if (entry.isVideo) {
                "${entry.width}×${entry.height} • ${entry.durationMs.asClock()}"
            } else {
                "${entry.artist} • ${entry.durationMs.asClock()}"
            }
            Text(
                text = if (playCount > 0) "$details • $playCount reprod." else details,
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Favorito",
            tint = if (isFavorite) Neon.Magenta else Neon.Dim2,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onFavorite)
                .padding(8.dp),
        )
        Icon(
            Icons.Rounded.MoreVert,
            contentDescription = "Opciones",
            tint = Neon.Dim,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onOptions)
                .padding(8.dp),
        )
    }
}

@Composable
private fun PlaylistContent(
    playlists: List<Playlist>,
    byKey: Map<String, MediaEntry>,
    accent: Color,
    onCreate: () -> Unit,
    onCreateSmart: () -> Unit,
    onImport: () -> Unit,
    onResolve: (Playlist) -> List<MediaEntry>,
    onPlay: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
    onRename: (Playlist) -> Unit,
    onExport: (Playlist) -> Unit,
    onMove: (Playlist, Int, Int) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${playlists.size} LISTAS",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
                modifier = Modifier.padding(end = 12.dp),
            )
            NeonButton("Importar M3U", icon = Icons.Rounded.Folder, onClick = onImport)
            Spacer(Modifier.width(6.dp))
            NeonButton("Inteligente", icon = Icons.Rounded.Tune, onClick = onCreateSmart)
            Spacer(Modifier.width(6.dp))
            NeonButton("Nueva lista", icon = Icons.Rounded.Add, onClick = onCreate)
        }
        if (playlists.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.PlaylistPlay,
                title = "sin listas",
                subtitle = "Crea listas, importa M3U o deja que una regla llene la lista por ti.",
                accent = accent,
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                lazyItems(playlists, key = { it.id }) { playlist ->
                    val entries = onResolve(playlist)
                    NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(accent.copy(alpha = 0.25f), Neon.Magenta.copy(alpha = 0.18f)),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PlaylistPlay, null, tint = accent, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        playlist.name.uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Neon.Text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${entries.size} PISTAS • ${entries.sumOf { it.durationMs }.asClock()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Neon.Dim,
                                    )
                                }
                                NeonIconButton(
                                    Icons.Rounded.PlayArrow,
                                    "Reproducir lista",
                                    size = 36.dp,
                                    tint = accent,
                                    onClick = { onPlay(playlist) },
                                )
                                Spacer(Modifier.width(5.dp))
                                NeonIconButton(
                                    Icons.Rounded.Share,
                                    "Exportar M3U",
                                    size = 36.dp,
                                    tint = accent,
                                    onClick = { onExport(playlist) },
                                )
                                Spacer(Modifier.width(5.dp))
                                NeonIconButton(
                                    Icons.Rounded.Edit,
                                    "Renombrar lista",
                                    size = 36.dp,
                                    tint = accent,
                                    onClick = { onRename(playlist) },
                                )
                                Spacer(Modifier.width(5.dp))
                                NeonIconButton(
                                    Icons.Rounded.Delete,
                                    "Borrar lista",
                                    size = 36.dp,
                                    tint = Neon.Danger,
                                    onClick = { onDelete(playlist) },
                                )
                            }
                            if (playlist.rule != SmartRule.NONE) {
                                Spacer(Modifier.height(8.dp))
                                CyberBadge(text = playlist.rule.label, accent = Neon.Magenta)
                            }
                            if (entries.isNotEmpty()) {
                                Spacer(Modifier.height(9.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    entries.take(6).forEach { entry ->
                                        MediaThumb(
                                            entry,
                                            Modifier.size(38.dp),
                                            accent = accent,
                                            showFrame = false,
                                        )
                                    }
                                    if (entries.size > 6) {
                                        Text(
                                            "+${entries.size - 6}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Neon.Dim,
                                            modifier = Modifier.align(Alignment.CenterVertically),
                                        )
                                    }
                                }
                            }
                            if (playlist.keys.size > 1) {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    playlist.keys.forEachIndexed { index, key ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Neon.Dim,
                                                modifier = Modifier.width(20.dp),
                                            )
                                            Text(
                                                text = byKey[key]?.title ?: key.substringAfterLast('/'),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Neon.Text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            NeonIconButton(
                                                Icons.Rounded.ArrowUpward,
                                                "Subir pista",
                                                size = 28.dp,
                                                tint = if (index > 0) accent else Neon.Dim2,
                                                onClick = {
                                                    if (index > 0) onMove(playlist, index, index - 1)
                                                },
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            NeonIconButton(
                                                Icons.Rounded.ArrowDownward,
                                                "Bajar pista",
                                                size = 28.dp,
                                                tint = if (index < playlist.keys.lastIndex) accent else Neon.Dim2,
                                                onClick = {
                                                    if (index < playlist.keys.lastIndex) onMove(playlist, index, index + 1)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(vm: AppViewModel, player: com.apkscode.neonplay.playback.PlayerUiState, accent: Color) {
    val entry = remember(player.mediaKey) { vm.findEntry(player.mediaKey) }
    if (entry == null) return
    Column {
        MiniProgressBar(
            fraction = if (player.durationMs > 0) player.positionMs.toFloat() / player.durationMs else 0f,
            accent = accent,
            accent2 = LocalCyber.current.accent2,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Neon.Surface.copy(alpha = 0.92f))
                .clickable { vm.openPlayer() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaThumb(entry, Modifier.size(42.dp), accent = accent)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (entry.isVideo) "VIDEO • ${player.positionMs.asClock()}" else entry.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            NeonIconButton(
                if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                "Play/Pausa",
                size = 34.dp,
                tint = accent,
                onClick = { PlayerEngine.toggle() },
            )
            Spacer(Modifier.width(6.dp))
            NeonIconButton(
                Icons.Rounded.SkipNext,
                "Siguiente",
                size = 34.dp,
                tint = accent,
                onClick = { PlayerEngine.next() },
            )
        }
    }
}

@Composable
private fun BottomBar(accent: Color, onLibrary: () -> Unit, onEditor: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Neon.Surface.copy(alpha = 0.96f))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                ),
                shape = RoundedCornerShape(0.dp),
            )
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomItem(Icons.Rounded.LibraryMusic, "BIBLIOTECA", true, accent, onLibrary)
        BottomItem(Icons.Rounded.Tune, "EDITOR", false, accent, onEditor)
        BottomItem(Icons.Rounded.Settings, "AJUSTES", false, accent, onSettings)
    }
}

@Composable
private fun BottomItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) accent else Neon.Dim2,
            modifier = Modifier.size(21.dp),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else Neon.Dim2,
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = LocalCyber.current.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Neon.Text)
    }
}

@Composable
private fun LoadingState(accent: Color) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GlitchText("ESCANEANDO", style = MaterialTheme.typography.headlineMedium, color = accent)
        Spacer(Modifier.height(8.dp))
        Text(
            "BUSCANDO SEÑAL EN EL DISPOSITIVO...",
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
        )
        Spacer(Modifier.height(16.dp))
        NeonVisualizer(
            active = true,
            modifier = Modifier.fillMaxWidth(0.7f).height(48.dp),
            accent = accent,
            accent2 = LocalCyber.current.accent2,
        )
    }
}

private fun shareEntry(context: android.content.Context, entry: MediaEntry) {
    com.apkscode.neonplay.util.ShareUtils.share(context, entry)
}
