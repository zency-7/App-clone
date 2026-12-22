package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClonedSpace
import com.example.data.SpaceCatalog
import com.example.data.SpaceCategory
import com.example.data.SpaceType
import com.example.ui.ConfigureSheetState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigureSpaceSheet(
    state: ConfigureSheetState,
    pinEnabled: Boolean,
    onImportPickedIcon: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (
        editingSpace: ClonedSpace?,
        spaceType: String,
        packageName: String?,
        workUserSerial: Long?,
        templateKey: String?,
        name: String,
        url: String,
        category: String,
        iconKey: String,
        customIconPath: String?,
        accentHex: Long,
        isDesktopMode: Boolean,
        isLocked: Boolean,
        pinShortcutAfter: Boolean,
        onValidationError: (String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember(state) { mutableStateOf(state.initialName) }
    var url by remember(state) { mutableStateOf(state.initialUrl) }
    var category by remember(state) { mutableStateOf(state.initialCategory) }
    var iconKey by remember(state) { mutableStateOf(state.initialIconKey) }
    var customIconPath by remember(state) { mutableStateOf(state.initialCustomIconPath) }
    var accentHex by remember(state) { mutableLongStateOf(state.initialAccentHex) }
    var isDesktopMode by remember(state) { mutableStateOf(state.initialDesktopMode) }
    var isLocked by remember(state) { mutableStateOf(state.initialLocked) }
    var pinAfterSave by remember(state) { mutableStateOf(state.pinAfterCreate) }
    var errorMsg by remember(state) { mutableStateOf<String?>(null) }

    val accentColor = Color(accentHex)
    val isEdit = state.editingSpace != null
    val isWebSpace = state.spaceType == SpaceType.WEB_CLONE

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copiedPath = onImportPickedIcon(uri)
                if (copiedPath != null) {
                    customIconPath = copiedPath
                    iconKey = "custom_photo"
                    errorMsg = null
                } else {
                    errorMsg = "Could not import image. Please try another photo."
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpaceIconBadge(
                        iconKey = iconKey,
                        customIconPath = customIconPath,
                        accentColor = accentColor,
                        contentDescription = stringResource(R.string.cd_space_icon),
                        size = 48.dp,
                        cornerRadius = 14.dp,
                        packageName = state.packageName,
                        workUserSerial = state.workUserSerial
                    )
                    Column {
                        Text(
                            text = when {
                                isEdit -> "Edit & Disguise"
                                state.spaceType == SpaceType.WORK_CLONE -> "Add Work Profile Clone"
                                state.spaceType == SpaceType.VAULT_SHORTCUT -> "Add Vault App"
                                else -> "New Isolated Web Clone"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = when {
                                isEdit && isWebSpace -> "Slot S${state.editingSpace?.slotIndex}"
                                state.spaceType == SpaceType.WORK_CLONE -> "Real OS-isolated Work copy"
                                state.spaceType == SpaceType.VAULT_SHORTCUT -> "PIN-locked app launcher"
                                else -> "Dedicated cookies & session"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close sheet"
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Display Name / Disguise Label
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 30) {
                        name = it
                        errorMsg = null
                    }
                },
                label = { Text("Display Name or Disguise") },
                placeholder = { Text("e.g. Work Chat or Calculator") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("space_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    focusedLabelColor = accentColor,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                supportingText = { Text("${name.length}/30") }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Target URL (only for isolated web clones)
            if (isWebSpace) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMsg = null
                    },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://web.whatsapp.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("space_url_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        focusedLabelColor = accentColor,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Category chips
            Text(
                text = "Category",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(SpaceCategory.entries) { cat ->
                    val selected = category == cat.label
                    FilterChip(
                        selected = selected,
                        onClick = { category = cat.label },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.18f),
                            selectedLabelColor = accentColor
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Accent Glow Swatches
            Text(
                text = "Vault Rim Glow",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SpaceCatalog.accentSwatches.forEach { (swatchName, hex) ->
                    val color = Color(hex)
                    val selected = accentHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { accentHex = hex }
                            .testTag("swatch_${swatchName.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (selected) 1f else 0.72f))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = swatchName,
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Disguise Icon Picker + Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Icon & Disguise",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pick_custom_icon_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Custom Photo")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                if (!state.packageName.isNullOrBlank()) {
                    item {
                        val isSelected = iconKey == "app_real" && customIconPath == null
                        Surface(
                            onClick = {
                                iconKey = "app_real"
                                customIconPath = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .size(width = 56.dp, height = 46.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                SpaceIconBadge(
                                    iconKey = "app_real",
                                    customIconPath = null,
                                    accentColor = accentColor,
                                    contentDescription = "App icon",
                                    size = 24.dp,
                                    cornerRadius = 6.dp,
                                    packageName = state.packageName,
                                    workUserSerial = state.workUserSerial
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Original",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                items(SpaceCatalog.iconOptions) { option ->
                    val isSelected = iconKey == option.key && customIconPath == null
                    Surface(
                        onClick = {
                            iconKey = option.key
                            customIconPath = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("disguise_icon_${option.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .size(width = 56.dp, height = 46.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            if (isWebSpace) {
                SheetToggleRow(
                    icon = Icons.Rounded.DesktopWindows,
                    title = "Desktop Mode",
                    subtitle = "Recommended for WhatsApp Web & Discord",
                    checked = isDesktopMode,
                    accentColor = accentColor,
                    onCheckedChange = { isDesktopMode = it }
                )
            }

            SheetToggleRow(
                icon = Icons.Rounded.Lock,
                title = "Require Space PIN",
                subtitle = if (pinEnabled) "Ask passcode every time this space opens" else "Enable master PIN in Security first",
                checked = isLocked,
                accentColor = accentColor,
                onCheckedChange = { next ->
                    if (next && !pinEnabled) {
                        errorMsg = "Set a master Vault PIN in Security before locking a space."
                    } else {
                        errorMsg = null
                        isLocked = next
                    }
                }
            )

            if (!isEdit) {
                SheetToggleRow(
                    icon = Icons.Rounded.PushPin,
                    title = "Pin shortcut to Home Screen",
                    subtitle = "Uses your chosen disguise label & icon",
                    checked = pinAfterSave,
                    accentColor = accentColor,
                    onCheckedChange = { pinAfterSave = it }
                )
            }

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        state.editingSpace,
                        state.spaceType,
                        state.packageName,
                        state.workUserSerial,
                        state.templateKey,
                        name,
                        url,
                        category,
                        iconKey,
                        customIconPath,
                        accentHex,
                        isDesktopMode,
                        isLocked,
                        pinAfterSave
                    ) { msg -> errorMsg = msg }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_space_button")
            ) {
                Text(
                    text = if (isEdit) stringResource(R.string.action_save) else stringResource(R.string.action_create),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SheetToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = accentColor
            )
        )
    }
}
