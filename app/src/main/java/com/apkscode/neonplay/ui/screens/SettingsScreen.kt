package com.apkscode.neonplay.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.apkscode.neonplay.data.MediaRepository
import com.apkscode.neonplay.ui.AppViewModel
import com.apkscode.neonplay.ui.components.CyberBadge
import com.apkscode.neonplay.ui.components.CyberChip
import com.apkscode.neonplay.ui.components.CyberDialog
import com.apkscode.neonplay.ui.components.CyberSlider
import com.apkscode.neonplay.ui.components.CyberTopBar
import com.apkscode.neonplay.ui.components.NeonButton
import com.apkscode.neonplay.ui.components.NeonPanel
import com.apkscode.neonplay.ui.components.SectionLabel
import com.apkscode.neonplay.ui.theme.LocalCyber
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.ui.theme.UiAnimation

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val accent = LocalCyber.current.accent
    val accent2 = LocalCyber.current.accent2
    val videos by vm.videos.collectAsState()
    val audio by vm.audio.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val playlists by vm.store.playlists.collectAsState()
    val hud by vm.hud.collectAsState()
    val gestures by vm.gestures.collectAsState()
    val glow by vm.glow.collectAsState()
    val themeMode = vm.themeMode
    var cacheCleared by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            title = "ajustes",
            subtitle = "CONFIGURACIÓN DEL SISTEMA",
            onBack = { vm.navigateBack() },
            accent = accent,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            SectionLabel("MODO DE COLOR", accent = accent)
            Spacer(Modifier.height(8.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("AUTO", "NOCHE", "CLARO").forEachIndexed { index, label ->
                            CyberChip(
                                text = label,
                                selected = themeMode == index,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.selectThemeMode(index) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Paleta neón", accent = accent)
            Spacer(Modifier.height(8.dp))
            vm.accentNames.chunked(4).forEach { rowNames ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowNames.forEach { name ->
                        val index = vm.accentNames.indexOf(name)
                        val colors = vm.accentColorPairs[index]
                        val selected = index == vm.accentIndex
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent.copy(alpha = 0.14f) else Neon.Surface.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (selected) accent else Neon.Dim2.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { vm.setAccent(index) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(colors.first.copy(alpha = if (selected) 1f else 0.6f)),
                                )
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(colors.second.copy(alpha = if (selected) 1f else 0.6f)),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) accent else Neon.Dim,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(10.dp))
            SectionLabel("Acento secundario", accent = accent2)
            Spacer(Modifier.height(8.dp))
            vm.accent2Names.chunked(4).forEach { rowNames ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowNames.forEach { name ->
                        val index = vm.accent2Names.indexOf(name)
                        val color = vm.accent2Colors[index]
                        val selected = index == vm.accent2Index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) color.copy(alpha = 0.14f) else Neon.Surface.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (selected) color else Neon.Dim2.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { vm.setAccent2(index) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = if (selected) 1f else 0.6f)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) color else Neon.Dim,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Efectos visuales", accent = accent)
            Spacer(Modifier.height(8.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    ToggleRow(
                        title = "Líneas de escaneo",
                        subtitle = "Textura CRT sobre toda la interfaz",
                        checked = vm.scanlines,
                        accent = accent,
                        onCheckedChange = { vm.updateScanlines(it) },
                    )
                    ToggleRow(
                        title = "Rejilla de fondo",
                        subtitle = "Perspectiva neón animada",
                        checked = vm.showGrid,
                        accent = accent,
                        onCheckedChange = { vm.updateGrid(it) },
                    )
                    ToggleRow(
                        title = "HUD táctil",
                        subtitle = "Controles sobre la pantalla de reproducción",
                        checked = hud,
                        accent = accent,
                        onCheckedChange = { vm.updateHud(it) },
                    )
                    ToggleRow(
                        title = "Gestos de reproducción",
                        subtitle = "Doble toque, deslizamientos y volumen",
                        checked = gestures,
                        accent = accent,
                        onCheckedChange = { vm.updateGestures(it) },
                    )
                    ToggleRow(
                        title = "Resplandor de fondo",
                        subtitle = "Aura neón detrás de la interfaz",
                        checked = glow,
                        accent = accent,
                        onCheckedChange = { vm.updateGlow(it) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Animación de interfaz", accent = accent)
            Spacer(Modifier.height(8.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "TRANSICIÓN ENTRE PANTALLAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Neon.Dim,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UiAnimation.entries.take(3).forEach { animation ->
                            CyberChip(
                                text = motionLabel(animation),
                                selected = vm.uiAnimation == animation,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.updateUiAnimation(animation) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UiAnimation.entries.drop(3).forEach { animation ->
                            CyberChip(
                                text = motionLabel(animation),
                                selected = vm.uiAnimation == animation,
                                modifier = Modifier.weight(1f),
                                onClick = { vm.updateUiAnimation(animation) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "DURACIÓN",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neon.Dim,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${vm.animDurationMs} MS",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent2,
                        )
                    }
                    CyberSlider(
                        value = vm.animDurationMs.toFloat(),
                        onValueChange = { vm.updateAnimDurationMs(it.toInt()) },
                        modifier = Modifier.fillMaxWidth(),
                        valueRange = 80f..250f,
                        steps = 16,
                        accent = accent,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Biblioteca", accent = accent)
            Spacer(Modifier.height(8.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(14.dp)) {
                    StatRow(Icons.Rounded.Movie, "Videos detectados", videos.size.toString(), accent)
                    StatRow(Icons.Rounded.MusicNote, "Pistas de audio", audio.size.toString(), accent2)
                    StatRow(Icons.Rounded.Bolt, "Favoritos", favorites.size.toString(), accent)
                    StatRow(Icons.Rounded.Tune, "Listas", playlists.size.toString(), accent2)
                    Spacer(Modifier.height(6.dp))
                    NeonButton(
                        text = if (cacheCleared) "Caché limpiada" else "Limpiar caché de miniaturas",
                        icon = Icons.Rounded.Delete,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            MediaRepository.clearCache()
                            cacheCleared = true
                        },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionLabel("Capacidades", accent = accent)
            Spacer(Modifier.height(8.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CapabilityRow("VIDEO", "MP4 • MKV • WEBM • AVI • 3GP • HDR", accent)
                    CapabilityRow("AUDIO", "MP3 • AAC • FLAC • OGG • WAV • M4A", accent2)
                    CapabilityRow("EDITOR", "RECORTE • UNIÓN • VELOCIDAD • ROTACIÓN • FLIP H/V • 8 FILTROS • M4A", accent)
                    CapabilityRow("LISTAS", "NORMAL • INTELIGENTES • M3U", accent2)
                    CapabilityRow("SALIDA", "MP4 H.264/AAC • AUDIO M4A", accent2)
                    CapabilityRow("GESTOS", "DOBLE TOQUE • VOLUMEN • BRILLO • BLOQUEO", accent)
                }
            }

            Spacer(Modifier.height(18.dp))
            NeonPanel(Modifier.fillMaxWidth(), accent = accent) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("NEONPLAY v0.2", style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                        Spacer(Modifier.weight(1f))
                        CyberBadge("MEDIA3", accent = accent)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Reproductor y editor cyberpunk para Android. Todo el procesamiento ocurre en el dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neon.Dim,
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "Acerca de",
                        icon = Icons.Rounded.Bolt,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showAbout = true },
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showAbout) {
        CyberDialog("acerca de", onDismiss = { showAbout = false }, accent = accent) {
            Column {
                Text(
                    "NEONPLAY",
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent,
                )
                Text(
                    "CYBER MEDIA STATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Reproductor de video y música con editor integrado. Construido con Jetpack Compose, Media3 ExoPlayer y Media3 Transformer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Text,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Atajos: doble toque a los lados para ±10s, desliza horizontal para buscar, desliza vertical para volumen (derecha) y brillo (izquierda).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
            }
        }
    }
}

private fun motionLabel(animation: UiAnimation): String = when (animation) {
    UiAnimation.NONE -> "NINGUNA"
    UiAnimation.FADE -> "FUNDIDO"
    UiAnimation.SLIDE -> "DESLIZAR"
    UiAnimation.ZOOM -> "ZOOM"
    UiAnimation.GLITCH -> "GLITCH"
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Neon.Dim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = accent,
                checkedTrackColor = accent.copy(alpha = 0.35f),
                uncheckedThumbColor = Neon.Dim,
                uncheckedTrackColor = Neon.Surface3,
            ),
        )
    }
}

@Composable
private fun StatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Neon.Dim, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
    }
}

@Composable
private fun CapabilityRow(tag: String, detail: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CyberBadge(tag, accent = accent)
        Spacer(Modifier.width(8.dp))
        Text(
            detail,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
        )
    }
}
