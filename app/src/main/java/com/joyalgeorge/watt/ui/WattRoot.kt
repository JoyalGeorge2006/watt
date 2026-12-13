package com.joyalgeorge.watt.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.joyalgeorge.watt.WattApp
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.Tutorial
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.export.Exporter
import com.joyalgeorge.watt.overlay.OverlayActions
import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.service.OverlayService
import com.joyalgeorge.watt.ui.components.LocalTips
import com.joyalgeorge.watt.ui.components.TipsState
import com.joyalgeorge.watt.service.MonitorService
import com.joyalgeorge.watt.service.PowerPolicy
import com.joyalgeorge.watt.ui.components.WattDestination
import com.joyalgeorge.watt.ui.overlays.LocalWattMenu
import com.joyalgeorge.watt.ui.overlays.OverlayLook
import com.joyalgeorge.watt.ui.overlays.OverlayMenuController
import com.joyalgeorge.watt.ui.overlays.PermissionRefusedDialog
import com.joyalgeorge.watt.ui.overlays.WattMenu
import com.joyalgeorge.watt.ui.screens.ChargeScreen
import com.joyalgeorge.watt.ui.screens.HealthScreen
import com.joyalgeorge.watt.ui.screens.HistoryScreen
import com.joyalgeorge.watt.ui.screens.WattDetail
import com.joyalgeorge.watt.ui.screens.WattDetailScreen
import com.joyalgeorge.watt.ui.screens.NowScreen
import com.joyalgeorge.watt.ui.screens.OverlayConfigScreen
import com.joyalgeorge.watt.ui.screens.SessionScreen
import com.joyalgeorge.watt.ui.screens.SettingsScreen
import com.joyalgeorge.watt.ui.screens.UseScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import com.joyalgeorge.watt.ui.tutorial.TutorialScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun WattRoot(app: WattApp) {
    var ui by remember { mutableStateOf(WattUi()) }
    var destination by remember { mutableStateOf(WattDestination.NOW) }
    var openSession by remember { mutableStateOf<SessionRow?>(null) }
    var settingsOpen by remember { mutableStateOf(false) }
    var openDetail by remember { mutableStateOf<WattDetail?>(null) }
    var historyOpen by remember { mutableStateOf(false) }
    var historyRows by remember { mutableStateOf<List<SessionRow>>(emptyList()) }
    var historyRollups by remember { mutableStateOf<List<com.joyalgeorge.watt.domain.rollup.DailyRollup>>(emptyList()) }
    var historyTotal by remember { mutableStateOf(0) }
    var historyLoading by remember { mutableStateOf(false) }
    var overlayConfigOpen by remember { mutableStateOf(false) }
    var tutorialOpen by remember { mutableStateOf(false) }
    var dismissedTips by remember { mutableStateOf(app.prefs.dismissedTips) }
    var overlayLook by remember {
        mutableStateOf(
            OverlayLook(
                size = app.prefs.overlaySize,
                interval = app.prefs.overlayInterval,
                showLabels = app.prefs.overlayShowLabels,
            )
        )
    }
    var readings by remember { mutableStateOf<OverlayReadings?>(null) }
    val overlays = remember { OverlayMenuController(app) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (true) {
            ui = app.repository.ui()
            delay(15_000)
        }
    }

    // Whether Watt can reach him at all: asked once, then shown as a row so a later system-level
    // denial is never silent. Re-read on every resume, because it can change while Watt is closed.
    fun notificationsAllowed(): Boolean =
        androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

    var notificationsEnabled by remember { mutableStateOf(notificationsAllowed()) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        app.prefs.notificationsAsked = true
        notificationsEnabled = notificationsAllowed()
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = notificationsAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openNotificationSettings() {
        runCatching {
            context.startActivity(
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }

    // The ask, on the Now page after the first sample, with the reason attached to it.
    val enableNotifications: () -> Unit = {
        val asked = app.prefs.notificationsAsked
        val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!asked && canAsk) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }

    LaunchedEffect(Unit) {
        if (!app.prefs.tutorialSeen) tutorialOpen = true
    }

    // Opening the app is the one moment the widget is certain to be out of date.
    LaunchedEffect(Unit) {
        com.joyalgeorge.watt.widget.WidgetRefresh.push(context, force = true)
    }

    // The preview reads the same snapshot the service drew, and never an older one.
    LaunchedEffect(overlayConfigOpen) {
        while (overlayConfigOpen) {
            readings = OverlayService.lastReading
            overlays.refresh()
            delay(1_000)
        }
    }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        overlays.onPermissionResult()
    }

    val openOverlaySettings: () -> Unit = {
        overlays.refresh()
        runCatching { overlayLauncher.launch(OverlayActions.permissionIntent(context)) }
    }

    var pendingSession by remember { mutableStateOf<SessionRow?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val session = pendingSession
            scope.launch {
                val text = if (session == null) {
                    app.repository.csvText()
                } else {
                    withContext(Dispatchers.IO) {
                        val samples = app.db.samplesSince(session.startTs).filter { it.ts <= session.endTs }
                        Exporter.csv(samples, listOf(session))
                    }
                }
                writeText(context, uri, text)
            }
        }
        pendingSession = null
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val session = pendingSession
            scope.launch {
                val text = if (session == null) {
                    app.repository.jsonText()
                } else {
                    withContext(Dispatchers.IO) {
                        val samples = app.db.samplesSince(session.startTs).filter { it.ts <= session.endTs }
                        Exporter.json(ui, listOf(session))
                    }
                }
                writeText(context, uri, text)
            }
        }
        pendingSession = null
    }

    fun startCsvExport(session: SessionRow?) {
        pendingSession = session
        csvLauncher.launch(fileName("csv"))
    }

    fun startJsonExport(session: SessionRow?) {
        pendingSession = session
        jsonLauncher.launch(fileName("json"))
    }

    fun refresh() {
        scope.launch { ui = app.repository.ui() }
    }

    val tips = TipsState(
        dismissed = dismissedTips,
        dismiss = { id ->
            val next = dismissedTips + id
            app.prefs.dismissedTips = next
            dismissedTips = next
        },
        showAll = {
            app.prefs.dismissedTips = emptySet()
            dismissedTips = emptySet()
        },
    )

    val menu: @Composable () -> Unit = {
        WattMenu(
            state = overlays.state(),
            onToggleOverlay = { id, wanted -> overlays.toggle(id, wanted, openOverlaySettings) },
            onConfigure = { overlayConfigOpen = true },
            onReplayTutorial = { tutorialOpen = true },
            onUnhideTips = { tips.showAll() },
            tipsShowing = dismissedTips.size,
        )
    }

    fun openHistory() {
        historyOpen = true
        historyLoading = true
        scope.launch {
            val page = app.repository.history()
            historyRows = page.rows
            historyRollups = page.rollups
            historyTotal = page.total
            historyLoading = false
        }
    }

    WattTheme(theme = ui.theme, appearance = ui.appearance) {
        CompositionLocalProvider(
            LocalWattMenu provides menu,
            LocalTips provides tips,
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                val session = openSession
                when {
                    session != null -> SessionScreen(
                        session = session,
                        ui = ui,
                        onBack = { openSession = null },
                        onExportCsv = { startCsvExport(session) },
                        onExportJson = { startJsonExport(session) },
                    )

                    historyOpen -> HistoryScreen(
                        rows = historyRows,
                        rollups = historyRollups,
                        total = historyTotal,
                        loading = historyLoading,
                        units = ui.units,
                        onBack = { historyOpen = false },
                        onOpenSession = { openSession = it },
                    )

                    settingsOpen -> SettingsScreen(
                        notificationsEnabled = notificationsEnabled,
                        onEnableNotifications = enableNotifications,
                        ui = ui,
                        onBack = { settingsOpen = false },
                        onAppearanceChange = { appearance ->
                            app.prefs.appearance = appearance
                            ui = ui.copy(appearance = appearance)
                        },
                        onThemeChange = { choice ->
                            app.prefs.theme = choice
                            ui = ui.copy(theme = choice)
                        },
                        onUnitsChange = { units ->
                            app.prefs.units = units
                            ui = ui.copy(units = units)
                        },
                        onThresholdChange = { value ->
                            app.prefs.alarmThreshold = value
                            ui = ui.copy(alarmThreshold = value)
                        },
                        onQuietHoursChange = { start, end ->
                            app.prefs.quietStart = start
                            app.prefs.quietEnd = end
                            ui = ui.copy(quietStart = start, quietEnd = end)
                        },
                        onDesignCapacityChange = { value ->
                            app.prefs.designCapacityOverride = value
                            refresh()
                        },
                        onCalibrate = {
                            scope.launch {
                                app.repository.recalibrate()
                                refresh()
                            }
                        },
                        onHideNotificationChange = { hidden ->
                            app.prefs.hideMonitorNotification = hidden
                            ui = ui.copy(hideMonitorNotification = hidden)
                        },
                        onAskBatteryExemption = {
                            runCatching { context.startActivity(PowerPolicy.exemptionIntent(context)) }
                        },
                        onBatteryPromptDismiss = {
                            app.prefs.batteryExemptionAsked = true
                            ui = ui.copy(batteryExemptionAsked = true)
                        },
                        onOpenDndAccess = {
                            runCatching { context.startActivity(PowerPolicy.dndAccessIntent()) }
                        },
                        onExportCsv = { startCsvExport(null) },
                        onExportJson = { startJsonExport(null) },
                        onReset = {
                            scope.launch {
                                app.repository.clearHistory()
                                app.prefs.lastCalibrationTs = null
                                refresh()
                            }
                        },
                    )

                    overlayConfigOpen -> OverlayConfigScreen(
                        state = overlays.state(),
                        look = overlayLook,
                        readings = readings,
                        onBack = { overlayConfigOpen = false },
                        onToggleOverlay = { id, wanted -> overlays.toggle(id, wanted, openOverlaySettings) },
                        onRequestPermission = openOverlaySettings,
                        onLookChange = { look ->
                            overlayLook = look
                            app.prefs.overlaySize = look.size
                            app.prefs.overlayInterval = look.interval
                            app.prefs.overlayShowLabels = look.showLabels
                            OverlayService.refresh(context)
                        },
                    )

                    tutorialOpen -> TutorialScreen(
                        steps = Tutorial.steps,
                        canDrawOverlays = overlays.canDrawOverlays,
                        onRequestOverlays = openOverlaySettings,
                        onDone = {
                            tutorialOpen = false
                            app.prefs.tutorialSeen = true
                        },
                    )

                    else -> when (destination) {
                        WattDestination.NOW -> NowScreen(
                        onOpenDetail = { openDetail = it },
                        notificationsEnabled = notificationsEnabled,
                        onEnableNotifications = enableNotifications,
                            detail = openDetail.takeIf { it?.page == WattDestination.NOW },
                            onBack = { openDetail = null },
                            ui = ui,
                            onSelect = { destination = it },
                            onSettings = { settingsOpen = true },
                            onThresholdChange = { value ->
                                app.prefs.alarmThreshold = value
                                ui = ui.copy(alarmThreshold = value)
                            },
                        )

                        WattDestination.HEALTH -> HealthScreen(
                        onOpenDetail = { openDetail = it },
                            detail = openDetail.takeIf { it?.page == WattDestination.HEALTH },
                            onBack = { openDetail = null },
                            ui = ui,
                            onSelect = { destination = it },
                            onSettings = { settingsOpen = true },
                        )

                        WattDestination.USE -> UseScreen(
                        onOpenDetail = { openDetail = it },
                            detail = openDetail.takeIf { it?.page == WattDestination.USE },
                            onBack = { openDetail = null },
                            ui = ui,
                            onSelect = { destination = it },
                            onSettings = { settingsOpen = true },
                            onGrantUsageAccess = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                }
                            },
                        )

                        WattDestination.CHARGE -> ChargeScreen(
                        onOpenDetail = { openDetail = it },
                            detail = openDetail.takeIf { it?.page == WattDestination.CHARGE },
                            onBack = { openDetail = null },
                            ui = ui,
                            onSelect = { destination = it },
                            onSettings = { settingsOpen = true },
                            onThresholdChange = { value ->
                                app.prefs.alarmThreshold = value
                                ui = ui.copy(alarmThreshold = value)
                            },
                            onOpenSession = { openSession = it },
                            onOpenHistory = { openHistory() },
                            onExportCsv = { startCsvExport(null) },
                            onExportJson = { startJsonExport(null) },
                        )
                    }
                }
            }

            val refused = overlays.refused
            if (refused != null) {
                PermissionRefusedDialog(
                    id = refused,
                    onRetry = { overlays.retryPermission(openOverlaySettings) },
                    onDismiss = { overlays.dismissRefusal() },
                )
            }
        }
    }
}

private fun fileName(extension: String): String =
    "watt-${LocalDate.now()}.$extension"

private fun writeText(context: Context, uri: Uri, text: String) {
    runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
        }
    }
}

@Suppress("unused")
private val unusedTheme = ThemeChoice.SYSTEM
