package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DualVaultApp
import com.example.data.AutoLockOption
import com.example.data.ClonedSpace
import com.example.data.ClonedSpaceRepository
import com.example.data.PinVerifyResult
import com.example.data.SecuritySettings
import com.example.data.SpaceCategory
import com.example.data.SpaceTemplate
import com.example.data.SpaceType
import com.example.util.InstalledAppInfo
import com.example.util.InstalledAppsHelper
import com.example.util.ShortcutHelper
import com.example.util.WorkProfileStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class VaultTab(val label: String) {
    SPACES("Spaces"),
    PHONE_APPS("Apps"),
    CATALOG("Web"),
    SECURITY("Security")
}

enum class SpaceFilter(val label: String) {
    ALL("All"),
    WEB_CLONES("Web Clones"),
    WORK_CLONES("Work Clones"),
    VAULT_APPS("Vault Apps"),
    PINNED("Pinned"),
    LOCKED("Locked")
}

sealed interface PinModalMode {
    data object UnlockVault : PinModalMode
    data class UnlockSpace(val space: ClonedSpace) : PinModalMode
    data class CreatePin(val pinLength: Int = 4, val enableAfter: Boolean = true) : PinModalMode
    data object VerifyToChangePin : PinModalMode
    data object VerifyToDisablePin : PinModalMode
}

data class ConfigureSheetState(
    val editingSpace: ClonedSpace? = null,
    val spaceType: String = SpaceType.WEB_CLONE,
    val packageName: String? = null,
    val workUserSerial: Long? = null,
    val templateKey: String? = null,
    val initialName: String = "",
    val initialUrl: String = "",
    val initialCategory: String = SpaceCategory.CUSTOM.label,
    val initialIconKey: String = "shield",
    val initialCustomIconPath: String? = null,
    val initialAccentHex: Long = 0xFF22D3EE,
    val initialDesktopMode: Boolean = false,
    val initialLocked: Boolean = false,
    val pinAfterCreate: Boolean = false
)

sealed interface VaultEvent {
    data class ShowMessage(val message: String) : VaultEvent
    data class LaunchIsolatedSpace(val space: ClonedSpace, val flagSecure: Boolean) : VaultEvent
    data class LaunchInstalledApp(val packageName: String, val workUserSerial: Long?) : VaultEvent
    data class PinShortcut(val space: ClonedSpace) : VaultEvent
    data object RequestWorkProfileProvision : VaultEvent
    data object OpenSystemDualApps : VaultEvent
    data class OpenPlayStore(val packageName: String) : VaultEvent
}

data class VaultUiState(
    val spaces: List<ClonedSpace> = emptyList(),
    val filteredSpaces: List<ClonedSpace> = emptyList(),
    val webCloneCount: Int = 0,
    val workCloneCount: Int = 0,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingInstalledApps: Boolean = false,
    val workProfileStatus: WorkProfileStatus = WorkProfileStatus.UNAVAILABLE,
    val security: SecuritySettings = SecuritySettings(),
    val isVaultUnlocked: Boolean = false,
    val isInitialCheckDone: Boolean = false,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val activeFilter: SpaceFilter = SpaceFilter.ALL,
    val activeTab: VaultTab = VaultTab.SPACES,
    val pinModal: PinModalMode? = null,
    val configureSheet: ConfigureSheetState? = null,
    val pendingSpaceToDelete: ClonedSpace? = null,
    val pendingSpaceToClear: ClonedSpace? = null,
    val showWipeAllConfirm: Boolean = false,
    val maxSlots: Int = ClonedSpaceRepository.MAX_SLOTS
)

private data class LocalTransientState(
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingInstalledApps: Boolean = false,
    val workProfileStatus: WorkProfileStatus = WorkProfileStatus.UNAVAILABLE,
    val isVaultUnlocked: Boolean = false,
    val isInitialCheckDone: Boolean = false,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val activeFilter: SpaceFilter = SpaceFilter.ALL,
    val activeTab: VaultTab = VaultTab.SPACES,
    val pinModal: PinModalMode? = null,
    val configureSheet: ConfigureSheetState? = null,
    val pendingSpaceToDelete: ClonedSpace? = null,
    val pendingSpaceToClear: ClonedSpace? = null,
    val showWipeAllConfirm: Boolean = false
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DualVaultApp
    private val spaceRepository = app.spaceRepository
    private val securityRepository = app.securityRepository

    private val transient = MutableStateFlow(LocalTransientState())
    private val _events = MutableSharedFlow<VaultEvent>()
    val events = _events.asSharedFlow()

    private var pendingShortcutSpaceId: Long? = null

    val uiState: StateFlow<VaultUiState> = combine(
        spaceRepository.spaces,
        securityRepository.settingsFlow,
        transient
    ) { spaces, security, local ->
        val filtered = applyFilters(spaces, local.searchQuery, local.activeFilter)
        VaultUiState(
            spaces = spaces,
            filteredSpaces = filtered,
            webCloneCount = spaces.count { it.spaceType == SpaceType.WEB_CLONE },
            workCloneCount = spaces.count { it.spaceType == SpaceType.WORK_CLONE },
            installedApps = local.installedApps,
            isLoadingInstalledApps = local.isLoadingInstalledApps,
            workProfileStatus = local.workProfileStatus,
            security = security,
            isVaultUnlocked = local.isVaultUnlocked || !security.pinEnabled,
            isInitialCheckDone = local.isInitialCheckDone,
            searchQuery = local.searchQuery,
            isSearchActive = local.isSearchActive,
            activeFilter = local.activeFilter,
            activeTab = local.activeTab,
            pinModal = local.pinModal,
            configureSheet = local.configureSheet,
            pendingSpaceToDelete = local.pendingSpaceToDelete,
            pendingSpaceToClear = local.pendingSpaceToClear,
            showWipeAllConfirm = local.showWipeAllConfirm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    init {
        viewModelScope.launch {
            val settings = securityRepository.getSettings()
            transient.update { current ->
                if (settings.pinEnabled) {
                    current.copy(
                        isVaultUnlocked = false,
                        isInitialCheckDone = true,
                        pinModal = PinModalMode.UnlockVault
                    )
                } else {
                    current.copy(
                        isVaultUnlocked = true,
                        isInitialCheckDone = true,
                        pinModal = null
                    )
                }
            }
            consumePendingShortcutIfReady()
        }
        refreshInstalledApps()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            transient.update { it.copy(isLoadingInstalledApps = true) }
            val result = withContext(Dispatchers.IO) {
                val status = InstalledAppsHelper.getWorkProfileStatus(app)
                val list = InstalledAppsHelper.loadInstalledApps(app)
                status to list
            }
            transient.update {
                it.copy(
                    workProfileStatus = result.first,
                    installedApps = result.second,
                    isLoadingInstalledApps = false
                )
            }
        }
    }

    fun selectTab(tab: VaultTab) {
        transient.update { it.copy(activeTab = tab) }
        if (tab == VaultTab.PHONE_APPS && transient.value.installedApps.isEmpty()) {
            refreshInstalledApps()
        }
    }

    fun setSearchActive(active: Boolean) {
        transient.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (active) it.searchQuery else ""
            )
        }
    }

    fun updateSearchQuery(query: String) {
        transient.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: SpaceFilter) {
        transient.update { it.copy(activeFilter = filter) }
    }

    fun toggleGridLayout() {
        viewModelScope.launch {
            val current = securityRepository.getSettings().gridLayout
            securityRepository.setGridLayout(!current)
        }
    }

    fun onAppBackgrounded() {
        viewModelScope.launch {
            val settings = securityRepository.getSettings()
            if (settings.pinEnabled) {
                securityRepository.recordBackgroundedAt(System.currentTimeMillis())
            }
        }
    }

    fun onAppForegrounded() {
        viewModelScope.launch {
            val settings = securityRepository.getSettings()
            if (!settings.pinEnabled) {
                transient.update {
                    it.copy(
                        isVaultUnlocked = true,
                        pinModal = if (it.pinModal is PinModalMode.UnlockVault) null else it.pinModal
                    )
                }
                return@launch
            }
            val now = System.currentTimeMillis()
            val lastBg = settings.lastBackgroundedAtMs
            val shouldLock = settings.autoLockTimeoutMs != AutoLockOption.ON_EXIT.timeoutMs &&
                lastBg > 0L &&
                (now - lastBg) >= settings.autoLockTimeoutMs
            if (shouldLock && transient.value.pinModal !is PinModalMode.UnlockVault) {
                transient.update {
                    it.copy(
                        isVaultUnlocked = false,
                        pinModal = PinModalMode.UnlockVault
                    )
                }
            }
        }
    }

    fun lockVaultNow() {
        viewModelScope.launch {
            val settings = securityRepository.getSettings()
            if (!settings.pinEnabled) {
                transient.update {
                    it.copy(
                        activeTab = VaultTab.SECURITY,
                        pinModal = PinModalMode.CreatePin(pinLength = settings.pinLength)
                    )
                }
                _events.emit(VaultEvent.ShowMessage("Set a Vault PIN to enable instant locking."))
            } else {
                transient.update {
                    it.copy(isVaultUnlocked = false, pinModal = PinModalMode.UnlockVault)
                }
            }
        }
    }

    fun handleShortcutIntent(spaceId: Long) {
        if (spaceId <= 0L) return
        pendingShortcutSpaceId = spaceId
        viewModelScope.launch {
            if (!transient.value.isInitialCheckDone) return@launch
            consumePendingShortcutIfReady()
        }
    }

    private suspend fun consumePendingShortcutIfReady() {
        val targetId = pendingShortcutSpaceId ?: return
        val settings = securityRepository.getSettings()
        if (settings.pinEnabled && !transient.value.isVaultUnlocked) {
            transient.update { it.copy(pinModal = PinModalMode.UnlockVault) }
            return
        }
        pendingShortcutSpaceId = null
        val space = spaceRepository.getById(targetId)
        if (space == null) {
            _events.emit(VaultEvent.ShowMessage("That shortcut space no longer exists."))
            return
        }
        requestLaunchSpace(space, skipSingleLockIfVaultJustUnlocked = false)
    }

    fun requestLaunchSpace(space: ClonedSpace, skipSingleLockIfVaultJustUnlocked: Boolean = false) {
        viewModelScope.launch {
            val settings = securityRepository.getSettings()
            if (space.isLocked && settings.pinEnabled && !skipSingleLockIfVaultJustUnlocked) {
                transient.update { it.copy(pinModal = PinModalMode.UnlockSpace(space)) }
                return@launch
            }
            launchSpaceConfirmed(space, settings.flagSecureEnabled)
        }
    }

    private suspend fun launchSpaceConfirmed(space: ClonedSpace, flagSecure: Boolean) {
        spaceRepository.recordLaunchAndConsumeClearFlag(space.id)
        if (space.spaceType == SpaceType.WEB_CLONE) {
            _events.emit(VaultEvent.LaunchIsolatedSpace(space, flagSecure))
        } else {
            val pkg = space.packageName.orEmpty()
            _events.emit(VaultEvent.LaunchInstalledApp(pkg, space.workUserSerial))
        }
    }

    fun requestWorkProfileProvision() {
        viewModelScope.launch {
            _events.emit(VaultEvent.RequestWorkProfileProvision)
        }
    }

    fun openSystemDualApps() {
        viewModelScope.launch {
            _events.emit(VaultEvent.OpenSystemDualApps)
        }
    }

    fun openPlayStoreForApp(appInfo: InstalledAppInfo) {
        viewModelScope.launch {
            _events.emit(VaultEvent.OpenPlayStore(appInfo.packageName))
        }
    }

    fun openAddWorkCloneSheet(appInfo: InstalledAppInfo) {
        transient.update {
            it.copy(
                configureSheet = ConfigureSheetState(
                    spaceType = SpaceType.WORK_CLONE,
                    packageName = appInfo.packageName,
                    workUserSerial = appInfo.workUserSerial,
                    initialName = "${appInfo.label} (Work)".take(30),
                    initialCategory = SpaceCategory.WORK.label,
                    initialIconKey = "app_real",
                    initialAccentHex = 0xFF34D399
                )
            )
        }
    }

    fun openAddVaultShortcutSheet(appInfo: InstalledAppInfo) {
        transient.update {
            it.copy(
                configureSheet = ConfigureSheetState(
                    spaceType = SpaceType.VAULT_SHORTCUT,
                    packageName = appInfo.packageName,
                    initialName = appInfo.label.take(30),
                    initialCategory = appInfo.matchedTemplate?.category?.label ?: SpaceCategory.CUSTOM.label,
                    initialIconKey = "app_real",
                    initialAccentHex = appInfo.matchedTemplate?.accentHex ?: 0xFF60A5FA
                )
            )
        }
    }

    fun openCreateWebCloneFromApp(appInfo: InstalledAppInfo) {
        val template = appInfo.matchedTemplate ?: return
        openCreateFromTemplate(template)
    }

    fun openCreateCustomSheet() {
        viewModelScope.launch {
            if (spaceRepository.findNextAvailableSlot() == null) {
                _events.emit(VaultEvent.ShowMessage("All 12 isolated web slots are full. Delete a web clone first."))
                return@launch
            }
            transient.update {
                it.copy(configureSheet = ConfigureSheetState(spaceType = SpaceType.WEB_CLONE))
            }
        }
    }

    fun openCreateFromTemplate(template: SpaceTemplate) {
        viewModelScope.launch {
            if (spaceRepository.findNextAvailableSlot() == null) {
                _events.emit(VaultEvent.ShowMessage("All 12 isolated web slots are full. Delete a web clone first."))
                return@launch
            }
            transient.update {
                it.copy(
                    configureSheet = ConfigureSheetState(
                        spaceType = SpaceType.WEB_CLONE,
                        templateKey = template.key,
                        initialName = template.name,
                        initialUrl = template.url,
                        initialCategory = template.category.label,
                        initialIconKey = template.defaultIconKey,
                        initialAccentHex = template.accentHex,
                        initialDesktopMode = template.defaultDesktopMode,
                        initialLocked = false
                    )
                )
            }
        }
    }

    fun openEditSpaceSheet(space: ClonedSpace) {
        transient.update {
            it.copy(
                configureSheet = ConfigureSheetState(
                    editingSpace = space,
                    spaceType = space.spaceType,
                    packageName = space.packageName,
                    workUserSerial = space.workUserSerial,
                    templateKey = space.templateKey,
                    initialName = space.name,
                    initialUrl = space.url,
                    initialCategory = space.category,
                    initialIconKey = space.disguiseIconKey,
                    initialCustomIconPath = space.customIconPath,
                    initialAccentHex = space.accentHex,
                    initialDesktopMode = space.isDesktopMode,
                    initialLocked = space.isLocked
                )
            )
        }
    }

    fun dismissConfigureSheet() {
        transient.update { it.copy(configureSheet = null) }
    }

    suspend fun importPickedIcon(uri: Uri): String? = withContext(Dispatchers.IO) {
        ShortcutHelper.copyPickedIconToPrivateStorage(app, uri)
    }

    fun saveConfiguredSpace(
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
    ) {
        viewModelScope.launch {
            if (isLocked && !securityRepository.getSettings().pinEnabled) {
                onValidationError("Set a master Vault PIN in Security before locking individual spaces.")
                return@launch
            }
            val result = if (editingSpace != null) {
                spaceRepository.updateSpace(
                    editingSpace.copy(
                        name = name,
                        url = url,
                        category = category,
                        disguiseIconKey = iconKey,
                        customIconPath = customIconPath,
                        accentHex = accentHex,
                        isDesktopMode = isDesktopMode,
                        isLocked = isLocked
                    )
                )
            } else if (spaceType == SpaceType.WEB_CLONE) {
                spaceRepository.createWebSpace(
                    name = name,
                    url = url,
                    templateKey = templateKey,
                    category = category,
                    disguiseIconKey = iconKey,
                    customIconPath = customIconPath,
                    accentHex = accentHex,
                    isDesktopMode = isDesktopMode,
                    isLocked = isLocked
                )
            } else {
                spaceRepository.createAppSpace(
                    name = name,
                    packageName = packageName.orEmpty(),
                    isWorkClone = spaceType == SpaceType.WORK_CLONE,
                    workUserSerial = workUserSerial,
                    category = category,
                    disguiseIconKey = iconKey,
                    customIconPath = customIconPath,
                    accentHex = accentHex,
                    isLocked = isLocked
                )
            }

            result.onSuccess { saved ->
                transient.update { it.copy(configureSheet = null, activeTab = VaultTab.SPACES) }
                val verb = when {
                    editingSpace != null -> "Updated ${saved.name}"
                    saved.spaceType == SpaceType.WEB_CLONE -> "Web clone created in Slot S${saved.slotIndex}"
                    saved.spaceType == SpaceType.WORK_CLONE -> "Work clone added: ${saved.name}"
                    else -> "Added Vault App: ${saved.name}"
                }
                _events.emit(VaultEvent.ShowMessage(verb))
                if (pinShortcutAfter) {
                    _events.emit(VaultEvent.PinShortcut(saved))
                }
            }.onFailure { err ->
                onValidationError(err.message ?: "Could not save space.")
            }
        }
    }

    fun toggleFavorite(space: ClonedSpace) {
        viewModelScope.launch {
            spaceRepository.toggleFavorite(space)
        }
    }

    fun pinShortcut(space: ClonedSpace) {
        viewModelScope.launch {
            _events.emit(VaultEvent.PinShortcut(space))
        }
    }

    fun promptDeleteSpace(space: ClonedSpace?) {
        transient.update { it.copy(pendingSpaceToDelete = space) }
    }

    fun confirmDeleteSpace() {
        val target = transient.value.pendingSpaceToDelete ?: return
        transient.update { it.copy(pendingSpaceToDelete = null) }
        viewModelScope.launch {
            spaceRepository.deleteSpace(target)
            val detail = if (target.spaceType == SpaceType.WEB_CLONE) {
                " and freed Slot S${target.slotIndex}"
            } else ""
            _events.emit(VaultEvent.ShowMessage("Removed \"${target.name}\"$detail."))
        }
    }

    fun promptClearSession(space: ClonedSpace?) {
        transient.update { it.copy(pendingSpaceToClear = space) }
    }

    fun confirmClearSession() {
        val target = transient.value.pendingSpaceToClear ?: return
        transient.update { it.copy(pendingSpaceToClear = null) }
        viewModelScope.launch {
            spaceRepository.markClearDataPending(target.id)
            _events.emit(VaultEvent.ShowMessage("Slot S${target.slotIndex} session wipe queued for next launch."))
        }
    }

    fun promptWipeAllSessions(show: Boolean) {
        transient.update { it.copy(showWipeAllConfirm = show) }
    }

    fun confirmWipeAllSessions() {
        transient.update { it.copy(showWipeAllConfirm = false) }
        viewModelScope.launch {
            spaceRepository.markAllClearDataPending()
            _events.emit(VaultEvent.ShowMessage("All web clone sessions queued to wipe on next open."))
        }
    }

    // Security controls
    fun openCreatePinModal(pinLength: Int = 4) {
        transient.update { it.copy(pinModal = PinModalMode.CreatePin(pinLength = pinLength)) }
    }

    fun openChangePinModal() {
        transient.update { it.copy(pinModal = PinModalMode.VerifyToChangePin) }
    }

    fun openDisablePinModal() {
        transient.update { it.copy(pinModal = PinModalMode.VerifyToDisablePin) }
    }

    fun dismissPinModal() {
        val current = transient.value.pinModal
        if (current is PinModalMode.UnlockVault) return
        transient.update { it.copy(pinModal = null) }
    }

    suspend fun verifyPinForModal(pin: String): PinVerifyResult {
        return securityRepository.verifyPin(pin)
    }

    fun onPinVerified(mode: PinModalMode) {
        viewModelScope.launch {
            when (mode) {
                is PinModalMode.UnlockVault -> {
                    transient.update { it.copy(isVaultUnlocked = true, pinModal = null) }
                    consumePendingShortcutIfReady()
                }
                is PinModalMode.UnlockSpace -> {
                    transient.update { it.copy(pinModal = null) }
                    val flagSecure = securityRepository.getSettings().flagSecureEnabled
                    launchSpaceConfirmed(mode.space, flagSecure)
                }
                is PinModalMode.VerifyToChangePin -> {
                    val len = securityRepository.getSettings().pinLength
                    transient.update { it.copy(pinModal = PinModalMode.CreatePin(pinLength = len)) }
                }
                is PinModalMode.VerifyToDisablePin -> {
                    securityRepository.removePin()
                    transient.update { it.copy(pinModal = null, isVaultUnlocked = true) }
                    _events.emit(VaultEvent.ShowMessage("Vault PIN lock disabled."))
                }
                is PinModalMode.CreatePin -> Unit
            }
        }
    }

    fun saveNewPin(pin: String) {
        viewModelScope.launch {
            securityRepository.setPin(pin)
            transient.update { it.copy(pinModal = null, isVaultUnlocked = true) }
            _events.emit(VaultEvent.ShowMessage("Vault PIN updated and armed."))
        }
    }

    fun setAutoLockOption(option: AutoLockOption) {
        viewModelScope.launch {
            securityRepository.setAutoLockTimeout(option.timeoutMs)
        }
    }

    fun setFlagSecure(enabled: Boolean) {
        viewModelScope.launch {
            securityRepository.setFlagSecure(enabled)
        }
    }

    fun notifyMessage(message: String) {
        viewModelScope.launch {
            _events.emit(VaultEvent.ShowMessage(message))
        }
    }

    private fun applyFilters(
        spaces: List<ClonedSpace>,
        query: String,
        filter: SpaceFilter
    ): List<ClonedSpace> {
        val q = query.trim().lowercase()
        return spaces.filter { space ->
            val matchesFilter = when (filter) {
                SpaceFilter.ALL -> true
                SpaceFilter.WEB_CLONES -> space.spaceType == SpaceType.WEB_CLONE
                SpaceFilter.WORK_CLONES -> space.spaceType == SpaceType.WORK_CLONE
                SpaceFilter.VAULT_APPS -> space.spaceType == SpaceType.VAULT_SHORTCUT
                SpaceFilter.PINNED -> space.isPinnedFavorite
                SpaceFilter.LOCKED -> space.isLocked
            }
            val matchesQuery = q.isEmpty() ||
                space.name.lowercase().contains(q) ||
                space.url.lowercase().contains(q) ||
                space.packageName.orEmpty().lowercase().contains(q) ||
                space.category.lowercase().contains(q) ||
                (space.slotIndex > 0 && "s${space.slotIndex}".contains(q))
            matchesFilter && matchesQuery
        }
    }
}
