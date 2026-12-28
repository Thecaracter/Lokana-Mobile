package id.lokana.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import id.lokana.mobile.BuildConfig
import id.lokana.mobile.ui.theme.LkBg
import id.lokana.mobile.ui.theme.LkBorder
import id.lokana.mobile.ui.theme.LkChrome
import id.lokana.mobile.ui.theme.LkMuted
import id.lokana.mobile.ui.theme.LkRaised

/**
 * Lokana Mobile main layout (desktop parity, adapted for phone):
 * - Wide (tablet, >= 600dp): left rail 76px like desktop, topbar 44px.
 * - Phone: topbar 44px + bottom bar 64px (mobile adaptation).
 * - No service selected (first run): the Welcome screen, never an
 *   auto-opened WhatsApp.
 */
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestNotificationPermission: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val context = LocalContext.current

    var showAdd by remember { mutableStateOf(false) }
    var showMute by remember { mutableStateOf(false) }
    var showInbox by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showAgent by remember { mutableStateOf(false) }
    var showGroups by remember { mutableStateOf(false) }
    var showMuse by remember { mutableStateOf(false) }
    var showUpdate by remember { mutableStateOf(false) }
    val agentRunning by viewModel.agentEngine.running.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateAvailable = updateState is UpdateState.Available ||
        updateState is UpdateState.ReadyToInstall ||
        updateState is UpdateState.Downloading ||
        updateState is UpdateState.Cancelled

    LaunchedEffect(
        uiState.notificationsEnabled,
        uiState.hasNotificationPermission,
        uiState.notificationPermissionAsked,
    ) {
        if (
            uiState.notificationsEnabled &&
            !uiState.hasNotificationPermission &&
            !uiState.notificationPermissionAsked
        ) {
            viewModel.markNotificationPermissionAsked()
            onRequestNotificationPermission()
        }
    }

    // Automatic check only surfaces when an update IS available:
    // show the dialog once per detected update, never when up to
    // date and never again until a new check runs.
    LaunchedEffect(updateState) {
        val s = updateState
        if (s is UpdateState.Available && s.prompt) showUpdate = true
    }

    // Returning from the "install unknown apps" settings page:
    // continue the update download automatically when granted.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumedForUpdate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // PIN lock gates everything until unlocked (cold start only).
    if (uiState.isLocked) {
        PinLockScreen(onUnlock = viewModel::unlock)
        return
    }

    val goHome: (String) -> Unit = { serviceId ->
        viewModel.selectService(serviceId)
        if (currentRoute != "home") {
            navController.navigate("home") {
                popUpTo("home") { inclusive = false }
                launchSingleTop = true
            }
        }
    }
    val goSettings: () -> Unit = {
        navController.navigate("settings") { launchSingleTop = true }
    }
    val topBar: @Composable () -> Unit = {
        LokanaTopBar(
            uiState = uiState,
            onReload = viewModel::reloadActive,
            onZoomIn = { viewModel.setZoomForCurrent(zoomStep(uiState.currentService?.zoom ?: 1f, up = true)) },
            onZoomOut = { viewModel.setZoomForCurrent(zoomStep(uiState.currentService?.zoom ?: 1f, up = false)) },
            onZoomReset = viewModel::resetZoomForCurrent,
            onMuteClick = { showMute = true },
            onInboxClick = { showInbox = true },
            onDownloadsClick = { showDownloads = true },
            onCheckUpdate = {
                viewModel.checkAppUpdate()
                showUpdate = true
            },
            versionName = BuildConfig.VERSION_NAME,
            onAgentClick = { showAgent = true },
            onMenuClick = { showGroups = true },
            onMuseClick = { showMuse = true },
            agentRunning = agentRunning,
            updateAvailable = updateAvailable,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(LkBg),
    ) {
        val wide = maxWidth >= 600.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                LokanaRail(
                    uiState = uiState,
                    onSelect = goHome,
                    onAdd = { showAdd = true },
                    onSettings = goSettings,
                    currentRoute = currentRoute,
                )
                Column(Modifier.weight(1f)) {
                    topBar()
                    MainNavHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        navController = navController,
                        onRequestNotificationPermission = onRequestNotificationPermission,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                topBar()
                MainNavHost(
                    uiState = uiState,
                    viewModel = viewModel,
                    navController = navController,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    modifier = Modifier.weight(1f),
                )
                LokanaBottomBar(
                    uiState = uiState,
                    onSelect = goHome,
                    onAdd = { showAdd = true },
                    onSettings = goSettings,
                    currentRoute = currentRoute,
                )
            }
        }
    }

    if (showAdd) {
        AddServiceDialog(
            onDismiss = { showAdd = false },
            onAdd = { service ->
                showAdd = false
                viewModel.addService(service)
            },
            onSkip = viewModel::markOnboardingComplete,
        )
    }
    if (showMute) {
        MuteDialog(
            isMuted = uiState.isMuted,
            muteUntilMs = uiState.muteUntilMs,
            onDismiss = { showMute = false },
            onSelect = viewModel::setMuteUntil,
        )
    }
    if (showInbox) {
        InboxDialog(
            items = uiState.inboxItems,
            onDismiss = { showInbox = false },
            onOpen = { viewModel.selectService(it) },
            onMarkRead = viewModel::markInboxRead,
        )
    }
    if (showDownloads) {
        DownloadsDialog(
            records = uiState.downloads,
            totalBytes = uiState.downloadStorageBytes,
            notice = viewModel.downloadNotice.collectAsStateWithLifecycle().value,
            onDismiss = {
                showDownloads = false
                viewModel.markDownloadsSeen()
            },
            onOpen = viewModel::openDownload,
            onShare = viewModel::shareDownload,
            onSaveToSystem = viewModel::saveDownloadToSystem,
            onDelete = viewModel::deleteDownload,
            onCancel = { viewModel.cancelDownload(it.id) },
            onRedownload = viewModel::redownload,
            onDeleteAll = viewModel::deleteAllDownloads,
            onClearNotice = viewModel::clearDownloadNotice,
        )
    }
    if (showAgent) {
        AgentPanel(
            viewModel = viewModel,
            onDismiss = { showAgent = false },
            onOpenSettings = {
                showAgent = false
                goSettings()
            },
        )
    }
    if (showGroups) {
        ServiceGroupDialog(
            services = uiState.enabledServices,
            currentServiceId = uiState.currentServiceId,
            unread = uiState.unread,
            onDismiss = { showGroups = false },
            onSelect = { serviceId ->
                showGroups = false
                goHome(serviceId)
            },
            onAdd = {
                showGroups = false
                showAdd = true
            },
        )
    }
    // Always composed; the Muse WebView itself is created lazily
    // on first open and then retained so the session survives close.
    MusePanel(
        visible = showMuse,
        onClose = { showMuse = false },
        onOpenAgent = {
            showMuse = false
            showAgent = true
        },
    )
    if (showUpdate) {
        UpdateDialog(
            state = updateState,
            currentVersion = BuildConfig.VERSION_NAME,
            onCheck = viewModel::checkAppUpdate,
            onDownload = viewModel::downloadAppUpdate,
            onCancelDownload = viewModel::cancelUpdateDownload,
            onInstall = viewModel::startAppUpdateInstall,
            onOpenInstallSettings = viewModel::openAppInstallSettings,
            onOpenReleasesPage = { viewModel.openReleasesPage(context) },
            onDismiss = {
                showUpdate = false
                // Dismissing the dialog keeps the topbar dot: the
                // update is still available until installed.
                if (updateState is UpdateState.UpToDate ||
                    updateState is UpdateState.Failed
                ) {
                    viewModel.dismissUpdate()
                } else if (updateState is UpdateState.Available) {
                    // "Nanti": snooze the dialog 24h, red dot stays.
                    viewModel.snoozeUpdate()
                } else if (updateState is UpdateState.Cancelled) {
                    viewModel.dismissCancelledUpdate()
                }
            },
        )
    }
}

@Composable
private fun MainNavHost(
    uiState: MainUiState,
    viewModel: MainViewModel,
    navController: NavHostController,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                if (uiState.isReady && uiState.currentServiceId.isNotEmpty()) {
                    ServiceWebViews(
                        uiState = uiState,
                        viewModel = viewModel,
                        visible = true,
                    )
                } else if (uiState.isReady) {
                    WelcomeScreen(
                        onAddService = viewModel::addService,
                        onSkip = viewModel::markOnboardingComplete,
                    )
                }
            }
            composable("settings") {
                SettingsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onRequestNotificationPermission = onRequestNotificationPermission,
                )
            }
        }
    }
}

/** Desktop sidebar: 76px vertical rail, services, + button, settings gear at the bottom. */
@Composable
private fun LokanaRail(
    uiState: MainUiState,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    currentRoute: String?,
) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .fillMaxHeight()
            .background(LkChrome)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (service in uiState.enabledServices) {
                ServiceTile(
                    service = service,
                    unreadCount = uiState.unread[service.id] ?: 0,
                    active = currentRoute == "home" && uiState.currentServiceId == service.id,
                    showName = uiState.showNames,
                    iconSizePx = uiState.iconSizePx,
                    pillHorizontal = false,
                    onClick = { onSelect(service.id) },
                )
                Spacer(Modifier.height(8.dp))
            }
            AddButton(onClick = onAdd)
        }
        Spacer(Modifier.height(8.dp))
        IconButton(
            onClick = onSettings,
            modifier = Modifier
                .size(48.dp)
                .background(LkRaised, RoundedCornerShape(14.dp))
                .border(1.dp, LkBorder, RoundedCornerShape(14.dp)),
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = LkMuted)
        }
    }
}

/** Phone adaptation: 64px bottom bar, services scroll horizontally. */
@Composable
private fun LokanaBottomBar(
    uiState: MainUiState,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    currentRoute: String?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LkChrome)
            // Release blocker (user report 2026-12-06, itel P661N,
            // 3-button nav): with enableEdgeToEdge() the window draws
            // behind the system bars, so without this the bar — and
            // its tiles — sat under the Android navigation buttons,
            // cut in half and untappable. navigationBarsPadding lifts
            // the whole bar above the system navigation, on 3-button
            // nav and on gesture nav (where the inset is 0 / small).
            // It sits inside the background so the inset strip keeps
            // the chrome colour; the 64dp height is the bar itself.
            .navigationBarsPadding()
            .height(maxOf(64.dp, (uiState.iconSizePx + 16).dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (service in uiState.enabledServices) {
                ServiceTile(
                    service = service,
                    unreadCount = uiState.unread[service.id] ?: 0,
                    active = currentRoute == "home" && uiState.currentServiceId == service.id,
                    showName = false,
                    iconSizePx = uiState.iconSizePx,
                    pillHorizontal = true,
                    onClick = { onSelect(service.id) },
                )
                Spacer(Modifier.width(8.dp))
            }
            AddButton(onClick = onAdd)
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = onSettings,
            modifier = Modifier
                .size(48.dp)
                .background(LkRaised, RoundedCornerShape(14.dp))
                .border(1.dp, LkBorder, RoundedCornerShape(14.dp)),
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = LkMuted)
        }
    }
}

/** Desktop "+" button: 44px, dashed border, muted "+" — opens the picker. */
@Composable
private fun AddButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .dashedBorder(LkMuted, 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Text("+", color = LkMuted, fontSize = 22.sp)
        }
    }
}

private fun Modifier.dashedBorder(color: Color, cornerRadius: Dp): Modifier =
    drawBehind {
        val stroke = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
        )
        drawRoundRect(
            color = color,
            style = stroke,
            cornerRadius = CornerRadius(cornerRadius.toPx()),
        )
    }
