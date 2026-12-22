package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.SpaceIconBadge
import com.example.util.InstalledAppInfo
import com.example.util.WorkProfileStatus

private enum class PhoneAppFilter(val label: String) {
    ALL("All Apps"),
    WORK_CLONES("Work Clones"),
    MULTI_ACCOUNT("Multi-Account"),
    INSTALLED("Installed")
}

@Composable
fun PhoneAppsScreen(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    workProfileStatus: WorkProfileStatus,
    onRefresh: () -> Unit,
    onActivateWorkProfile: () -> Unit,
    onOpenSystemDualApps: () -> Unit,
    onAddWorkClone: (InstalledAppInfo) -> Unit,
    onCreateWebClone: (InstalledAppInfo) -> Unit,
    onAddVaultShortcut: (InstalledAppInfo) -> Unit,
    onOpenInPlayStore: (InstalledAppInfo) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(PhoneAppFilter.ALL) }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val workCloneCount = remember(apps) { apps.count { it.isWorkProfileApp } }

    val filteredApps = remember(apps, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        apps.filter { app ->
            val matchesFilter = when (activeFilter) {
                PhoneAppFilter.ALL -> true
                PhoneAppFilter.WORK_CLONES -> app.isWorkProfileApp || app.hasWorkCloneAvailable
                PhoneAppFilter.MULTI_ACCOUNT -> app.matchedTemplate != null
                PhoneAppFilter.INSTALLED -> !app.isWorkProfileApp
            }
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Phone Apps",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${apps.count { !it.isWorkProfileApp }} installed • $workCloneCount work clones",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("phone_apps_refresh")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh installed apps",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search installed apps on your phone") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp)
                .testTag("phone_apps_search")
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Work Profile Cloning Banner
            item(contentType = "banner") {
                WorkProfileBanner(
                    status = workProfileStatus,
                    workCloneCount = workCloneCount,
                    onActivate = onActivateWorkProfile,
                    onOpenSystemDualApps = onOpenSystemDualApps
                )
            }

            // Honest Android cloning capability note
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tap any installed app to create a Work Profile OS clone (separate real app data), add an isolated multi-account Web Clone (up to 12 sessions), or pin a PIN-locked Vault Shortcut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Filter chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(PhoneAppFilter.entries) { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try clearing search or tapping refresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredApps,
                    key = { "${it.packageName}_${it.isWorkProfileApp}_${it.workUserSerial ?: -1}" },
                    contentType = { "app_row" }
                ) { app ->
                    InstalledAppRow(
                        app = app,
                        onClick = { selectedApp = app }
                    )
                }
            }
        }
    }

    selectedApp?.let { app ->
        AppCloneOptionsSheet(
            app = app,
            workProfileStatus = workProfileStatus,
            onDismiss = { selectedApp = null },
            onAddWorkClone = {
                selectedApp = null
                onAddWorkClone(app)
            },
            onActivateWorkProfile = {
                selectedApp = null
                onActivateWorkProfile()
            },
            onCreateWebClone = {
                selectedApp = null
                onCreateWebClone(app)
            },
            onAddVaultShortcut = {
                selectedApp = null
                onAddVaultShortcut(app)
            },
            onOpenInPlayStore = {
                selectedApp = null
                onOpenInPlayStore(app)
            }
        )
    }
}

@Composable
private fun WorkProfileBanner(
    status: WorkProfileStatus,
    workCloneCount: Int,
    onActivate: () -> Unit,
    onOpenSystemDualApps: () -> Unit
) {
    val isActive = status == WorkProfileStatus.ACTIVE
    val accent = when (status) {
        WorkProfileStatus.ACTIVE -> MaterialTheme.colorScheme.secondary
        WorkProfileStatus.AVAILABLE_TO_CREATE -> MaterialTheme.colorScheme.primary
        WorkProfileStatus.UNAVAILABLE -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.2f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Work,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (status) {
                            WorkProfileStatus.ACTIVE -> "Work Profile Active ($workCloneCount apps)"
                            WorkProfileStatus.AVAILABLE_TO_CREATE -> "Enable Real App Cloning"
                            WorkProfileStatus.UNAVAILABLE -> "Work Profile Unavailable"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (status) {
                            WorkProfileStatus.ACTIVE -> "Second OS-isolated copies run separately with zero bans."
                            WorkProfileStatus.AVAILABLE_TO_CREATE -> "Create an Android Work Profile for a true second copy of WhatsApp, Facebook, or games."
                            WorkProfileStatus.UNAVAILABLE -> "This device already manages profiles or blocks Work Profiles. You can still use Isolated Web Clones & Vault Apps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (status == WorkProfileStatus.AVAILABLE_TO_CREATE) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onActivate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("activate_work_profile_button")
                    ) {
                        Text("Create Work Profile", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onOpenSystemDualApps,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_dual_apps_button")
                    ) {
                        Text("Dual Apps")
                    }
                }
            } else if (status == WorkProfileStatus.UNAVAILABLE) {
                Spacer(modifier = Modifier.height(12.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = onOpenSystemDualApps,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_dual_apps_button")
                ) {
                    Text("Open Phone Dual Apps Settings")
                }
            }
        }
    }
}

@Composable
private fun InstalledAppRow(
    app: InstalledAppInfo,
    onClick: () -> Unit
) {
    val badgeColor = when {
        app.isWorkProfileApp -> MaterialTheme.colorScheme.secondary
        app.matchedTemplate != null -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("installed_app_${app.packageName}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpaceIconBadge(
                iconKey = "app_real",
                customIconPath = null,
                accentColor = badgeColor,
                contentDescription = app.label,
                size = 48.dp,
                cornerRadius = 13.dp,
                packageName = app.packageName,
                workUserSerial = app.workUserSerial
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = when {
                        app.isWorkProfileApp -> "Work"
                        app.matchedTemplate != null -> "Multi"
                        else -> "Add"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppCloneOptionsSheet(
    app: InstalledAppInfo,
    workProfileStatus: WorkProfileStatus,
    onDismiss: () -> Unit,
    onAddWorkClone: () -> Unit,
    onActivateWorkProfile: () -> Unit,
    onCreateWebClone: () -> Unit,
    onAddVaultShortcut: () -> Unit,
    onOpenInPlayStore: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SpaceIconBadge(
                    iconKey = "app_real",
                    customIconPath = null,
                    accentColor = if (app.isWorkProfileApp) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    contentDescription = app.label,
                    size = 52.dp,
                    cornerRadius = 15.dp,
                    packageName = app.packageName,
                    workUserSerial = app.workUserSerial
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (app.isWorkProfileApp) "Isolated Work Profile Copy" else app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Option 1: Real Work Profile Clone
            if (app.isWorkProfileApp) {
                CloneOptionRow(
                    icon = Icons.Rounded.Work,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = "Add Work Clone to Vault",
                    subtitle = "Pin this real OS-isolated second copy inside Spaces with optional PIN lock",
                    onClick = onAddWorkClone
                )
            } else if (workProfileStatus == WorkProfileStatus.AVAILABLE_TO_CREATE) {
                CloneOptionRow(
                    icon = Icons.Rounded.Work,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = "Create OS Work Profile Clone",
                    subtitle = "Set up Android Work Profile to install a separate real copy of ${app.label}",
                    onClick = onActivateWorkProfile
                )
            } else if (workProfileStatus == WorkProfileStatus.ACTIVE && !app.hasWorkCloneAvailable) {
                CloneOptionRow(
                    icon = Icons.Rounded.OpenInNew,
                    accent = MaterialTheme.colorScheme.secondary,
                    title = "Install 2nd Copy via Work Play Store",
                    subtitle = "Open ${app.label} in Play Store to install it into your Work Profile",
                    onClick = onOpenInPlayStore
                )
            }

            // Option 2: True Multi-Account Web Clone (up to 12)
            app.matchedTemplate?.let { template ->
                CloneOptionRow(
                    icon = Icons.Rounded.Web,
                    accent = Color(template.accentHex),
                    title = "Add Isolated Web Clone (Multi-Account)",
                    subtitle = "Run extra separate logged-in accounts (${template.name}) inside Slots S1–S12",
                    onClick = onCreateWebClone
                )
            }

            // Option 3: Locked Vault Shortcut (disguisable launcher, honest label)
            if (!app.isWorkProfileApp) {
                CloneOptionRow(
                    icon = Icons.Rounded.Lock,
                    accent = MaterialTheme.colorScheme.primary,
                    title = "Add to Vault (PIN-Locked Launcher)",
                    subtitle = "Disguise icon/name & lock access to ${app.label} behind your DualVault PIN",
                    onClick = onAddVaultShortcut
                )
            }
        }
    }
}

@Composable
private fun CloneOptionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = accent
            )
        }
    }
}
