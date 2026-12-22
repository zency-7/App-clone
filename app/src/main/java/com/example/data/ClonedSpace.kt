package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object SpaceType {
    const val WEB_CLONE = "WEB_CLONE"
    const val WORK_CLONE = "WORK_CLONE"
    const val VAULT_SHORTCUT = "VAULT_SHORTCUT"
}

@Entity(tableName = "cloned_spaces")
data class ClonedSpace(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val slotIndex: Int = 0, // 1..12 for WEB_CLONE, 0 for WORK_CLONE / VAULT_SHORTCUT
    val spaceType: String = SpaceType.WEB_CLONE,
    val packageName: String? = null,
    val workUserSerial: Long? = null,
    val name: String,
    val url: String = "",
    val templateKey: String? = null,
    val category: String = SpaceCategory.CUSTOM.label,
    val disguiseIconKey: String = "shield",
    val customIconPath: String? = null,
    val accentHex: Long = 0xFF22D3EE,
    val isDesktopMode: Boolean = false,
    val isLocked: Boolean = false,
    val isPinnedFavorite: Boolean = false,
    val pendingClearData: Boolean = false,
    val launchCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L
)
