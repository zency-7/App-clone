package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.SpaceSlotLauncher
import com.example.ui.VaultEvent
import com.example.ui.VaultTab
import com.example.ui.VaultViewModel
import com.example.ui.components.ConfigureSpaceSheet
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.PhoneAppsScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SpacesScreen
import com.example.ui.theme.DualVaultTheme
import com.example.util.InstalledAppsHelper
import com.example.util.ShortcutHelper

class MainActivity : ComponentActivity() {

    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeShortcutIntent(intent)

        setContent {
            DualVaultTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current
                val context = LocalContext.current
                val snackbarHostState = remember { SnackbarHostState() }

                // Apply FLAG_SECURE dynamically based on user preference
                LaunchedEffect(state.security.flagSecureEnabled) {
                    if (state.security.flagSecureEnabled) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Lifecycle observer for auto-lock on background return
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                            Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val workProvisionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    viewModel.refreshInstalledApps()
                    if (result.resultCode == RESULT_OK) {
                        viewModel.notifyMessage("Work Profile created! Refreshing cloned apps…")
                    } else {
                        viewModel.notifyMessage("Work Profile setup was cancelled or blocked by this phone. Try 'Dual Apps' settings.")
                    }
                }

                // One-shot ViewModel events
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is VaultEvent.ShowMessage -> {
                                snackbarHostState.showSnackbar(event.message)
                            }
                            is VaultEvent.LaunchIsolatedSpace -> {
                                SpaceSlotLauncher.launchSpace(
                                    context = context,
                                    space = event.space,
                                    flagSecure = event.flagSecure
                                )
                            }
                            is VaultEvent.LaunchInstalledApp -> {
                                val launched = InstalledAppsHelper.launchInstalledApp(
                                    context = context,
                                    packageName = event.packageName,
                                    workUserSerial = event.workUserSerial
                                )
                                if (!launched) {
                                    snackbarHostState.showSnackbar("App could not be opened. It may have been uninstalled.")
                                }
                            }
                            is VaultEvent.RequestWorkProfileProvision -> {
                                val intent = InstalledAppsHelper.buildProvisionWorkProfileIntent(context)
                                runCatching {
                                    workProvisionLauncher.launch(intent)
                                }.onFailure {
                                    snackbarHostState.showSnackbar("Work Profile setup is not supported on this device. Opening Dual Apps settings instead.")
                                    InstalledAppsHelper.openSystemDualAppsOrSettings(context)
                                }
                            }
                            is VaultEvent.OpenSystemDualApps -> {
                                val opened = InstalledAppsHelper.openSystemDualAppsOrSettings(context)
                                if (!opened) {
                                    snackbarHostState.showSnackbar("Open your phone Settings → Apps → Dual Apps / App Cloner.")
                                }
                            }
                            is VaultEvent.OpenPlayStore -> {
                                InstalledAppsHelper.openPlayStoreForApp(context, event.packageName)
                            }
                            is VaultEvent.PinShortcut -> {
                                val ok = ShortcutHelper.pinSpaceShortcut(context, event.space)
                                val msg = if (ok) {
                                    context.getString(R.string.shortcut_pinned_toast)
                                } else {
                                    context.getString(R.string.shortcut_unsupported_toast)
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    }
                }

                // Return to Spaces tab from secondary tabs on back press
                BackHandler(enabled = state.activeTab != VaultTab.SPACES && state.pinModal == null) {
                    viewModel.selectTab(VaultTab.SPACES)
                }

                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    DualVaultShell(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState
                    )

                    // Sleek Full-Screen PIN Lock Overlay
                    AnimatedVisibility(
                        visible = state.pinModal != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        state.pinModal?.let { modal ->
                            PinLockOverlay(
                                mode = modal,
                                currentPinLength = state.security.pinLength,
                                initialLockoutUntilMs = state.security.lockoutUntilMs,
                                onVerifyPin = { viewModel.verifyPinForModal(it) },
                                onVerified = { viewModel.onPinVerified(it) },
                                onPinCreated = { viewModel.saveNewPin(it) },
                                onDismiss = { viewModel.dismissPinModal() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeShortcutIntent(intent)
    }

    private fun consumeShortcutIntent(intent: Intent?) {
        val spaceId = intent?.getLongExtra(ShortcutHelper.EXTRA_SHORTCUT_SPACE_ID, -1L) ?: -1L
        if (spaceId > 0L) {
            intent?.removeExtra(ShortcutHelper.EXTRA_SHORTCUT_SPACE_ID)
            viewModel.handleShortcutIntent(spaceId)
        }
    }
}

@Composable
private fun DualVaultShell(
    viewModel: VaultViewModel,
    snackbarHostState: SnackbarHostState
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    VaultTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { TabIcon(tab, selected) },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (useRail) WindowInsets.statusBars else WindowInsets.safeDrawing,
                floatingActionButton = {
                    if (state.activeTab == VaultTab.SPACES) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.selectTab(VaultTab.PHONE_APPS) },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null
                                )
                            },
                            text = { Text("Add App") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("fab_clone_space")
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            VaultTab.entries.forEach { tab ->
                                val selected = state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { TabIcon(tab, selected) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "vaultTab"
                    ) { tab ->
                        when (tab) {
                            VaultTab.SPACES -> SpacesScreen(
                                state = state,
                                onSearchToggle = viewModel::setSearchActive,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onFilterSelect = viewModel::selectFilter,
                                onToggleLayout = viewModel::toggleGridLayout,
                                onLockNow = viewModel::lockVaultNow,
                                onOpenSpace = { viewModel.requestLaunchSpace(it) },
                                onEditSpace = viewModel::openEditSpaceSheet,
                                onPinShortcut = viewModel::pinShortcut,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onClearSession = viewModel::promptClearSession,
                                onDeleteSpace = viewModel::promptDeleteSpace,
                                onQuickTemplate = viewModel::openCreateFromTemplate,
                                onCreateCustom = viewModel::openCreateCustomSheet,
                                onBrowsePhoneApps = { viewModel.selectTab(VaultTab.PHONE_APPS) }
                            )
                            VaultTab.PHONE_APPS -> PhoneAppsScreen(
                                apps = state.installedApps,
                                isLoading = state.isLoadingInstalledApps,
                                workProfileStatus = state.workProfileStatus,
                                onRefresh = viewModel::refreshInstalledApps,
                                onActivateWorkProfile = viewModel::requestWorkProfileProvision,
                                onOpenSystemDualApps = viewModel::openSystemDualApps,
                                onAddWorkClone = viewModel::openAddWorkCloneSheet,
                                onCreateWebClone = viewModel::openCreateWebCloneFromApp,
                                onAddVaultShortcut = viewModel::openAddVaultShortcutSheet,
                                onOpenInPlayStore = viewModel::openPlayStoreForApp
                            )
                            VaultTab.CATALOG -> CatalogScreen(
                                usedSlots = state.webCloneCount,
                                maxSlots = state.maxSlots,
                                onSelectTemplate = viewModel::openCreateFromTemplate,
                                onCreateCustom = viewModel::openCreateCustomSheet
                            )
                            VaultTab.SECURITY -> SecurityScreen(
                                state = state,
                                onEnablePin = { viewModel.openCreatePinModal(state.security.pinLength) },
                                onChangePin = viewModel::openChangePinModal,
                                onDisablePin = viewModel::openDisablePinModal,
                                onSelectAutoLock = viewModel::setAutoLockOption,
                                onToggleFlagSecure = viewModel::setFlagSecure,
                                onClearSpaceSession = viewModel::promptClearSession,
                                onWipeAllSessions = { viewModel.promptWipeAllSessions(true) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Create / Edit & Disguise Modal Bottom Sheet
    state.configureSheet?.let { sheetState ->
        ConfigureSpaceSheet(
            state = sheetState,
            pinEnabled = state.security.pinEnabled,
            onImportPickedIcon = viewModel::importPickedIcon,
            onDismiss = viewModel::dismissConfigureSheet,
            onSave = viewModel::saveConfiguredSpace
        )
    }

    // Delete Space Confirmation
    state.pendingSpaceToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { viewModel.promptDeleteSpace(null) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Delete \"${target.name}\"?") },
            text = {
                Text("This removes the space from your vault and frees Slot S${target.slotIndex} for future clones.")
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmDeleteSpace,
                    modifier = Modifier.testTag("confirm_delete_space_button")
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptDeleteSpace(null) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Clear Single Space Session Confirmation
    state.pendingSpaceToClear?.let { target ->
        AlertDialog(
            onDismissRequest = { viewModel.promptClearSession(null) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Clear Slot S${target.slotIndex} session?") },
            text = {
                Text("Cookies, login state, and cache for \"${target.name}\" will be wiped automatically the next time you open it.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmClearSession) {
                    Text(
                        stringResource(R.string.action_clear_session),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptClearSession(null) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Wipe All Sessions Confirmation
    if (state.showWipeAllConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.promptWipeAllSessions(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Wipe all cloned sessions?") },
            text = {
                Text("Every isolated space will be queued to clear its cookies, login tokens, and cache on next launch.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmWipeAllSessions) {
                    Text(
                        "Wipe All",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptWipeAllSessions(false) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TabIcon(tab: VaultTab, selected: Boolean) {
    val icon = when (tab) {
        VaultTab.SPACES -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
        VaultTab.PHONE_APPS -> if (selected) Icons.Rounded.PhoneAndroid else Icons.Outlined.PhoneAndroid
        VaultTab.CATALOG -> if (selected) Icons.Rounded.Language else Icons.Outlined.Language
        VaultTab.SECURITY -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
