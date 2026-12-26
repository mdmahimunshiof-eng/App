package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.model.AppTab
import com.example.model.GlassThemeMode
import com.example.model.stringsFor
import com.example.service.LiveShieldService
import com.example.ui.ShieldViewModel
import com.example.ui.components.LiquidGlassNavBar
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.PordaShieldTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PordaShieldApp()
        }
    }
}

@Composable
private fun PordaShieldApp(
    viewModel: ShieldViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val strings = remember(settings.language) { stringsFor(settings.language) }
    val isDark = settings.themeMode == GlassThemeMode.MIDNIGHT

    var currentTab by rememberSaveable { mutableStateOf(AppTab.SHIELD) }
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Re-check overlay & notification permissions when returning from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = Settings.canDrawOverlays(context)
                hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back gesture from secondary tabs returns to Shield home tab
    BackHandler(enabled = currentTab != AppTab.SHIELD) {
        currentTab = AppTab.SHIELD
    }

    // Permission & system launchers
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            LiveShieldService.start(context, result.resultCode, result.data!!)
        } else {
            scope.launch { snackbarHostState.showSnackbar(strings.projectionCancelledMsg) }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        uri?.let { viewModel.processPickedPhoto(it) }
    }

    val requestOverlaySettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
    }

    val startLiveShieldFlow: () -> Unit = {
        if (!Settings.canDrawOverlays(context)) {
            scope.launch { snackbarHostState.showSnackbar(strings.permissionDeniedMsg) }
            requestOverlaySettings()
        } else {
            val mpManager = context.getSystemService(MediaProjectionManager::class.java)
            if (mpManager != null) {
                mediaProjectionLauncher.launch(mpManager.createScreenCaptureIntent())
            }
        }
    }

    PordaShieldTheme(darkTheme = isDark) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Ambient Liquid Glass wallpaper backdrop with smooth crossfade
            Crossfade(
                targetState = isDark,
                animationSpec = tween(420),
                label = "wallpaper_crossfade",
            ) { dark ->
                val wallpaperRes = if (dark) {
                    R.drawable.img_wallpaper_dark_1798325275022
                } else {
                    R.drawable.img_wallpaper_light_1798325273331
                }
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(wallpaperRes)
                } else {
                    null
                }
                AsyncImage(
                    model = wallpaperRes,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = 92.dp),
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(tween(240)) + slideInHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                initialOffsetX = { fullWidth -> fullWidth / 6 * dir },
                            )) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(
                                animationSpec = tween(180),
                                targetOffsetX = { fullWidth -> -fullWidth / 8 * dir },
                            ))
                        },
                        label = "tab_content_transition",
                    ) { tab ->
                        when (tab) {
                            AppTab.SHIELD -> DashboardScreen(
                                settings = settings,
                                telemetry = telemetry,
                                strings = strings,
                                hasOverlayPermission = hasOverlayPermission,
                                hasNotificationPermission = hasNotificationPermission,
                                onStartShield = startLiveShieldFlow,
                                onTogglePause = { LiveShieldService.togglePause(context) },
                                onStopShield = { LiveShieldService.stop(context) },
                                onSelectMode = viewModel::setMode,
                                onRequestOverlay = requestOverlaySettings,
                                onRequestNotification = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenStudio = { currentTab = AppTab.STUDIO },
                                onToggleTheme = {
                                    val next = if (isDark) GlassThemeMode.DAYLIGHT else GlassThemeMode.MIDNIGHT
                                    viewModel.setThemeMode(next)
                                },
                                contentPadding = innerPadding,
                            )

                            AppTab.STUDIO -> StudioScreen(
                                settings = settings,
                                studioState = studioState,
                                strings = strings,
                                onPickPhoto = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onSelectBlurStyle = viewModel::setBlurStyle,
                                onChangeIntensity = viewModel::setBlurIntensity,
                                onSavePhoto = {
                                    viewModel.saveBlurredPhoto { ok ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (ok) strings.labelSavedOk else strings.saveErrorMsg
                                            )
                                        }
                                    }
                                },
                                onClearPhoto = viewModel::clearStudioPhoto,
                                contentPadding = innerPadding,
                            )

                            AppTab.RULES -> RulesScreen(
                                settings = settings,
                                strings = strings,
                                onSelectBlurStyle = viewModel::setBlurStyle,
                                onSelectCoverage = viewModel::setCoverageMode,
                                onSelectSpeed = viewModel::setSpeedPreset,
                                onToggleFloatingPill = viewModel::setShowFloatingPill,
                                onToggleAutoPause = viewModel::setAutoPause,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectTheme = viewModel::setThemeMode,
                                onResetStats = {
                                    viewModel.resetLocalStats()
                                    scope.launch { snackbarHostState.showSnackbar(strings.statsResetDone) }
                                },
                                contentPadding = innerPadding,
                            )
                        }
                    }

                    // Floating iOS 27 Liquid Glass bottom capsule navigation bar
                    LiquidGlassNavBar(
                        selectedTab = currentTab,
                        onSelectTab = { currentTab = it },
                        shieldActive = telemetry.isRunning,
                        shieldPaused = telemetry.isPaused,
                        onToggleQuickShield = {
                            if (telemetry.isRunning) {
                                LiveShieldService.togglePause(context)
                            } else {
                                startLiveShieldFlow()
                            }
                        },
                        tabLabels = Triple(strings.tabShield, strings.tabStudio, strings.tabRules),
                        quickButtonDesc = strings.quickShieldDesc,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
