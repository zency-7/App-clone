package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cloned_spaces",
    indices = [Index(value = ["slotIndex"], unique = true)]
)
data class ClonedSpace(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val slotIndex: Int,
    val name: String,
    val url: String,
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
