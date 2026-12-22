package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClonedSpace
import com.example.data.SpaceCatalog
import com.example.data.SpaceTemplate
import com.example.data.SpaceType
import com.example.ui.SpaceFilter
import com.example.ui.VaultUiState
import com.example.ui.components.SpaceIconBadge

@Composable
fun SpacesScreen(
    state: VaultUiState,
    onSearchToggle: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelect: (SpaceFilter) -> Unit,
    onToggleLayout: () -> Unit,
    onLockNow: () -> Unit,
    onOpenSpace: (ClonedSpace) -> Unit,
    onEditSpace: (ClonedSpace) -> Unit,
    onPinShortcut: (ClonedSpace) -> Unit,
    onToggleFavorite: (ClonedSpace) -> Unit,
    onClearSession: (ClonedSpace) -> Unit,
    onDeleteSpace: (ClonedSpace) -> Unit,
    onQuickTemplate: (SpaceTemplate) -> Unit,
    onCreateCustom: () -> Unit,
    onBrowsePhoneApps: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Top Vault Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(38.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_vault_logo),
                        contentDescription = stringResource(R.string.cd_vault_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.webCloneCount}/${state.maxSlots} web • ${state.workCloneCount} work",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSearchToggle(!state.isSearchActive) },
                    modifier = Modifier.testTag("spaces_search_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onToggleLayout,
                    modifier = Modifier.testTag("spaces_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (state.security.gridLayout) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = stringResource(R.string.action_toggle_layout),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onLockNow,
                    modifier = Modifier.testTag("spaces_lock_now_button")
                ) {
                    Icon(
                        imageVector = if (state.security.pinEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = stringResource(R.string.action_lock_now),
                        tint = if (state.security.pinEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Expandable search field
        AnimatedVisibility(visible = state.isSearchActive) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search name, URL, or slot (e.g. S1)") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear_search)
                            )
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
                    .testTag("spaces_search_input")
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val gridColumns = when {
                !state.security.gridLayout -> 1
                maxWidth >= 840.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero Status Banner
                item(span = { GridItemSpan(gridColumns) }) {
                    VaultStatusHeroCard(
                        usedSlots = state.webCloneCount,
                        maxSlots = state.maxSlots,
                        workCount = state.workCloneCount,
                        pinArmed = state.security.pinEnabled,
                        lockedSpacesCount = state.spaces.count { it.isLocked }
                    )
                }

                // Filter Chips Strip
                if (state.spaces.isNotEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(SpaceFilter.entries) { filter ->
                                val selected = state.activeFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onFilterSelect(filter) },
                                    label = { Text(filter.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }

                // Empty State vs Cloned Spaces
                if (state.spaces.isEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        EmptyVaultPanel(
                            onQuickTemplate = onQuickTemplate,
                            onCreateCustom = onCreateCustom,
                            onBrowsePhoneApps = onBrowsePhoneApps
                        )
                    }
                } else if (state.filteredSpaces.isEmpty()) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        EmptyFilterPanel(
                            onClear = {
                                onSearchQueryChange("")
                                onFilterSelect(SpaceFilter.ALL)
                            }
                        )
                    }
                } else {
                    items(state.filteredSpaces, key = { it.id }) { space ->
                        if (state.security.gridLayout) {
                            SpaceGridCard(
                                space = space,
                                onOpen = { onOpenSpace(space) },
                                onEdit = { onEditSpace(space) },
                                onPinShortcut = { onPinShortcut(space) },
                                onToggleFavorite = { onToggleFavorite(space) },
                                onClearSession = { onClearSession(space) },
                                onDelete = { onDeleteSpace(space) }
                            )
                        } else {
                            SpaceListRow(
                                space = space,
                                onOpen = { onOpenSpace(space) },
                                onEdit = { onEditSpace(space) },
                                onPinShortcut = { onPinShortcut(space) },
                                onToggleFavorite = { onToggleFavorite(space) },
                                onClearSession = { onClearSession(space) },
                                onDelete = { onDeleteSpace(space) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultStatusHeroCard(
    usedSlots: Int,
    maxSlots: Int,
    workCount: Int,
    pinArmed: Boolean,
    lockedSpacesCount: Int
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_vault_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.56f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (pinArmed) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pinArmed) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.tertiary
                                )
                        )
                        Text(
                            text = if (pinArmed) "Vault Armed" else "PIN Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pinArmed) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            }
                        )
                    }
                }
                if (lockedSpacesCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "$lockedSpacesCount locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = if (workCount > 0) "$usedSlots/$maxSlots Web • $workCount Work" else "$usedSlots / $maxSlots Web Slots",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(0.72f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(maxSlots) { index ->
                        val active = index < usedSlots
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultPanel(
    onQuickTemplate: (SpaceTemplate) -> Unit,
    onCreateCustom: () -> Unit,
    onBrowsePhoneApps: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_vault),
                contentDescription = stringResource(R.string.cd_empty_vault),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        CircleShape
                    )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_vault_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_vault_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            val quickTemplates = remember {
                SpaceCatalog.templates.take(3)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTemplates.forEach { template ->
                    val accent = Color(template.accentHex)
                    Surface(
                        onClick = { onQuickTemplate(template) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                accent.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .testTag("quick_clone_${template.key}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = SpaceCatalog.iconForKey(template.defaultIconKey),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = template.name.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onBrowsePhoneApps,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_browse_phone_apps_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clone Installed Phone Apps")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCreateCustom,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_custom_url_button")
            ) {
                Text("Add Custom Website URL")
            }
        }
    }
}

@Composable
private fun EmptyFilterPanel(onClear: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.empty_search_title),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_search_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onClear,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Show All Spaces")
            }
        }
    }
}

@Composable
private fun SpaceGridCard(
    space: ClonedSpace,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPinShortcut: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClearSession: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(space.accentHex)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (space.isLocked) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .testTag("space_card_${space.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle accent top glow bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.15f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SpaceIconBadge(
                        iconKey = space.disguiseIconKey,
                        customIconPath = space.customIconPath,
                        accentColor = accent,
                        contentDescription = space.name,
                        size = 50.dp,
                        cornerRadius = 14.dp,
                        packageName = space.packageName,
                        workUserSerial = space.workUserSerial
                    )

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("space_menu_${space.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SpaceOverflowMenu(
                            expanded = menuExpanded,
                            isFavorite = space.isPinnedFavorite,
                            onDismiss = { menuExpanded = false },
                            onOpen = {
                                menuExpanded = false
                                onOpen()
                            },
                            onEdit = {
                                menuExpanded = false
                                onEdit()
                            },
                            onPinShortcut = {
                                menuExpanded = false
                                onPinShortcut()
                            },
                            onToggleFavorite = {
                                menuExpanded = false
                                onToggleFavorite()
                            },
                            onClearSession = {
                                menuExpanded = false
                                onClearSession()
                            },
                            onDelete = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = space.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 10.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = space.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        val badgeLabel = when (space.spaceType) {
                            SpaceType.WORK_CLONE -> "WORK"
                            SpaceType.VAULT_SHORTCUT -> "VAULT"
                            else -> "S${space.slotIndex}"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (space.isDesktopMode) {
                        Icon(
                            imageVector = Icons.Rounded.DesktopWindows,
                            contentDescription = "Desktop mode",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (space.isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (space.isPinnedFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (space.pendingClearData) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpaceListRow(
    space: ClonedSpace,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPinShortcut: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClearSession: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(space.accentHex)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("space_row_${space.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpaceIconBadge(
                iconKey = space.disguiseIconKey,
                customIconPath = space.customIconPath,
                accentColor = accent,
                contentDescription = space.name,
                size = 48.dp,
                cornerRadius = 14.dp,
                packageName = space.packageName,
                workUserSerial = space.workUserSerial
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = space.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (space.isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (space.isPinnedFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when (space.spaceType) {
                        SpaceType.WEB_CLONE -> space.url.removePrefix("https://")
                        SpaceType.WORK_CLONE -> "Work Profile Clone"
                        else -> "PIN-Locked App Launcher"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = when (space.spaceType) {
                        SpaceType.WORK_CLONE -> "WORK"
                        SpaceType.VAULT_SHORTCUT -> "VAULT"
                        else -> "S${space.slotIndex}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SpaceOverflowMenu(
                    expanded = menuExpanded,
                    isFavorite = space.isPinnedFavorite,
                    onDismiss = { menuExpanded = false },
                    onOpen = {
                        menuExpanded = false
                        onOpen()
                    },
                    onEdit = {
                        menuExpanded = false
                        onEdit()
                    },
                    onPinShortcut = {
                        menuExpanded = false
                        onPinShortcut()
                    },
                    onToggleFavorite = {
                        menuExpanded = false
                        onToggleFavorite()
                    },
                    onClearSession = {
                        menuExpanded = false
                        onClearSession()
                    },
                    onDelete = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun SpaceOverflowMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onPinShortcut: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClearSession: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_open)) },
            leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
            onClick = onOpen
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_edit_disguise)) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = onEdit
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_pin_home)) },
            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
            onClick = onPinShortcut
        )
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Unpin Favorite" else "Pin to Top") },
            leadingIcon = {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.StarBorder else Icons.Rounded.Star,
                    contentDescription = null
                )
            },
            onClick = onToggleFavorite
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_clear_session)) },
            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
            onClick = onClearSession
        )
        DropdownMenuItem(
            text = {
                Text(
                    stringResource(R.string.action_delete),
                    color = MaterialTheme.colorScheme.error
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            onClick = onDelete
        )
    }
}
