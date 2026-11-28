package com.apkscode.neonplay

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apkscode.neonplay.ui.AppViewModel
import com.apkscode.neonplay.ui.Screen
import com.apkscode.neonplay.ui.components.CyberBackdrop
import com.apkscode.neonplay.ui.components.GlitchText
import com.apkscode.neonplay.ui.components.NeonButton
import com.apkscode.neonplay.ui.components.NeonPanel
import com.apkscode.neonplay.ui.screens.EditorScreen
import com.apkscode.neonplay.ui.screens.LibraryScreen
import com.apkscode.neonplay.ui.screens.PlayerScreen
import com.apkscode.neonplay.ui.screens.SettingsScreen
import com.apkscode.neonplay.ui.theme.CyberTheme
import com.apkscode.neonplay.ui.theme.Neon
import com.apkscode.neonplay.ui.theme.screenContentTransform

val LocalMediaDeleteHandler = staticCompositionLocalOf<(List<Uri>) -> Unit> { {} }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(if (AppViewModel.preferredDark(this)) R.style.Theme_NeonPlay else R.style.Theme_NeonPlay_Light)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            val viewModel: AppViewModel = viewModel()
            NeonRoot(viewModel)
        }
    }
}

@Composable
private fun NeonRoot(vm: AppViewModel) {
    val context = LocalContext.current
    val palette = vm.palette
    val dark = when (vm.themeMode) {
        1 -> true
        2 -> false
        else -> isSystemInDarkTheme()
    }
    var granted by remember { mutableStateOf(hasMediaPermission(context)) }
    val glow by vm.glow.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        granted = hasMediaPermission(context)
    }

    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.onDeleteApproved(pendingUris)
        pendingUris = emptyList()
    }
    val deleteHandler: (List<Uri>) -> Unit = { uris ->
        pendingUris = uris
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val request = MediaStore.createDeleteRequest(context.contentResolver, uris)
                deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } catch (_: Exception) {
                vm.onDeleteApproved(uris)
                pendingUris = emptyList()
            }
        } else {
            vm.onDeleteApproved(uris)
            pendingUris = emptyList()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = hasMediaPermission(context)
                if (now && !granted) granted = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(granted) {
        if (granted && vm.videos.value.isEmpty() && vm.audio.value.isEmpty()) {
            vm.refresh()
        }
    }

    BackHandler(enabled = vm.screen != Screen.Library) {
        vm.navigateBack()
    }
    BackHandler(enabled = vm.screen == Screen.Library && vm.videoFolderId != null) {
        vm.closeVideoFolder()
    }

    CompositionLocalProvider(LocalMediaDeleteHandler provides deleteHandler) {
    CyberTheme(palette = palette.copy(dark = dark)) {
        Box(Modifier.fillMaxSize().background(Neon.Bg)) {
            CyberBackdrop(
                showGrid = vm.showGrid,
                showScanlines = vm.scanlines,
                showGlow = glow,
            )
            if (granted) {
                AnimatedContent(
                    targetState = vm.screen,
                    transitionSpec = {
                        screenContentTransform(
                            animation = vm.uiAnimation,
                            forward = screenOrder(targetState) >= screenOrder(initialState),
                            durationMs = vm.animDurationMs,
                        )
                    },
                    label = "screen",
                ) { screen ->
                    when (screen) {
                        Screen.Library -> LibraryScreen(vm)
                        Screen.Player -> PlayerScreen(vm)
                        Screen.Editor -> EditorScreen(vm)
                        Screen.Settings -> SettingsScreen(vm)
                    }
                }
            } else {
                PermissionScreen(
                    onRequest = { launcher.launch(requiredPermissions()) },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    },
                )
            }
        }
    }
    }
}

private fun screenOrder(screen: Screen): Int = when (screen) {
    Screen.Library -> 0
    Screen.Player -> 1
    Screen.Editor -> 2
    Screen.Settings -> 3
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(40.dp))
        GlitchText("NEON", style = MaterialTheme.typography.displayLarge)
        GlitchText("PLAY", style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(10.dp))
        Text(
            text = "CYBER MEDIA STATION",
            style = MaterialTheme.typography.labelLarge,
            color = Neon.Magenta,
        )
        Spacer(Modifier.height(34.dp))
        NeonPanel(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "ACCESO A LA BIBLIOTECA",
                    style = MaterialTheme.typography.titleLarge,
                    color = Neon.Text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "NEONPLAY necesita leer tus videos y audios para construir la estación de medios. Nada sale de tu dispositivo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                NeonButton(
                    text = "Conceder acceso",
                    icon = Icons.Rounded.Folder,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRequest,
                )
                Spacer(Modifier.height(10.dp))
                NeonButton(
                    text = "Ajustes del sistema",
                    icon = Icons.Rounded.Settings,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenSettings,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Neon.Cyan,
                modifier = Modifier.height(16.dp),
            )
            Spacer(Modifier.height(0.dp))
            Text(
                text = "VIDEO • MÚSICA • EDICIÓN",
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
            )
        }
        Spacer(Modifier.height(40.dp))
    }
}

private fun requiredPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        Manifest.permission.POST_NOTIFICATIONS,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO,
        Manifest.permission.POST_NOTIFICATIONS,
    )
    Build.VERSION.SDK_INT >= 29 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    else -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
    )
}

private fun hasMediaPermission(context: android.content.Context): Boolean = when {
    Build.VERSION.SDK_INT >= 33 -> {
        val videoGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO,
        ) == PackageManager.PERMISSION_GRANTED || (
            Build.VERSION.SDK_INT >= 34 &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
            )
        videoGranted &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
    }
    else -> ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE,
    ) == PackageManager.PERMISSION_GRANTED
}
