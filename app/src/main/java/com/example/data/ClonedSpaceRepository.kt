package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import java.io.File

class ClonedSpaceRepository(
    private val dao: ClonedSpaceDao,
    private val context: Context
) {
    val spaces: Flow<List<ClonedSpace>> = dao.observeAllSpaces()

    suspend fun getById(id: Long): ClonedSpace? = dao.getById(id)

    suspend fun findNextAvailableSlot(): Int? {
        val used = dao.getUsedSlotIndices().toSet()
        return (1..MAX_SLOTS).firstOrNull { it !in used }
    }

    suspend fun createSpace(
        name: String,
        url: String,
        templateKey: String?,
        category: String,
        disguiseIconKey: String,
        customIconPath: String?,
        accentHex: Long,
        isDesktopMode: Boolean,
        isLocked: Boolean
    ): Result<ClonedSpace> {
        val cleanedName = name.trim().take(30)
        if (cleanedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a display label."))
        }
        val normalizedUrl = normalizeAndValidateUrl(url)
            ?: return Result.failure(IllegalArgumentException("Enter a valid https:// or domain URL."))
        val freeSlot = findNextAvailableSlot()
            ?: return Result.failure(IllegalStateException("All 12 isolated slots are in use. Delete a space to free a slot."))

        val entity = ClonedSpace(
            slotIndex = freeSlot,
            name = cleanedName,
            url = normalizedUrl,
            templateKey = templateKey,
            category = category,
            disguiseIconKey = disguiseIconKey,
            customIconPath = customIconPath,
            accentHex = accentHex,
            isDesktopMode = isDesktopMode,
            isLocked = isLocked
        )
        val id = dao.insert(entity)
        return Result.success(entity.copy(id = id))
    }

    suspend fun updateSpace(updated: ClonedSpace): Result<ClonedSpace> {
        val cleanedName = updated.name.trim().take(30)
        if (cleanedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a display label."))
        }
        val normalizedUrl = normalizeAndValidateUrl(updated.url)
            ?: return Result.failure(IllegalArgumentException("Enter a valid https:// or domain URL."))

        val previous = dao.getById(updated.id)
        if (previous != null && previous.customIconPath != null && previous.customIconPath != updated.customIconPath) {
            deleteIconFileSafely(previous.customIconPath)
        }

        val finalSpace = updated.copy(name = cleanedName, url = normalizedUrl)
        dao.update(finalSpace)
        return Result.success(finalSpace)
    }

    suspend fun toggleFavorite(space: ClonedSpace) {
        dao.update(space.copy(isPinnedFavorite = !space.isPinnedFavorite))
    }

    suspend fun recordLaunchAndConsumeClearFlag(spaceId: Long) {
        dao.recordLaunchAndConsumeClearFlag(spaceId, System.currentTimeMillis())
    }

    suspend fun markClearDataPending(spaceId: Long) {
        dao.markClearDataPending(spaceId)
    }

    suspend fun markAllClearDataPending() {
        dao.markAllClearDataPending()
    }

    suspend fun deleteSpace(space: ClonedSpace) {
        space.customIconPath?.let { deleteIconFileSafely(it) }
        dao.deleteById(space.id)
    }

    private fun deleteIconFileSafely(path: String) {
        val file = File(path)
        val iconsRoot = File(context.filesDir, "icons").canonicalPath
        runCatching {
            if (file.exists() && file.canonicalPath.startsWith(iconsRoot)) {
                file.delete()
            }
        }
    }

    companion object {
        const val MAX_SLOTS = 12

        fun normalizeAndValidateUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.contains(" ")) return null
            val candidate = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
                else -> "https://$trimmed"
            }
            val parsed = runCatching { Uri.parse(candidate) }.getOrNull() ?: return null
            val host = parsed.host?.trim().orEmpty()
            if (parsed.scheme?.lowercase() != "https") return null
            if (host.isEmpty() || !host.contains(".") || host.startsWith(".") || host.endsWith(".")) {
                return null
            }
            return parsed.toString()
        }
    }
}
