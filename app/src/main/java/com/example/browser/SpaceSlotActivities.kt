package com.example.browser

import android.content.Context
import android.content.Intent
import com.example.data.ClonedSpace

class SpaceSlot1Activity : BaseSpaceActivity()
class SpaceSlot2Activity : BaseSpaceActivity()
class SpaceSlot3Activity : BaseSpaceActivity()
class SpaceSlot4Activity : BaseSpaceActivity()
class SpaceSlot5Activity : BaseSpaceActivity()
class SpaceSlot6Activity : BaseSpaceActivity()
class SpaceSlot7Activity : BaseSpaceActivity()
class SpaceSlot8Activity : BaseSpaceActivity()
class SpaceSlot9Activity : BaseSpaceActivity()
class SpaceSlot10Activity : BaseSpaceActivity()
class SpaceSlot11Activity : BaseSpaceActivity()
class SpaceSlot12Activity : BaseSpaceActivity()

object SpaceSlotLauncher {

    fun activityClassForSlot(slotIndex: Int): Class<out BaseSpaceActivity> {
        return when (slotIndex) {
            1 -> SpaceSlot1Activity::class.java
            2 -> SpaceSlot2Activity::class.java
            3 -> SpaceSlot3Activity::class.java
            4 -> SpaceSlot4Activity::class.java
            5 -> SpaceSlot5Activity::class.java
            6 -> SpaceSlot6Activity::class.java
            7 -> SpaceSlot7Activity::class.java
            8 -> SpaceSlot8Activity::class.java
            9 -> SpaceSlot9Activity::class.java
            10 -> SpaceSlot10Activity::class.java
            11 -> SpaceSlot11Activity::class.java
            12 -> SpaceSlot12Activity::class.java
            else -> SpaceSlot1Activity::class.java
        }
    }

    fun launchSpace(
        context: Context,
        space: ClonedSpace,
        flagSecure: Boolean
    ) {
        val intent = Intent(context, activityClassForSlot(space.slotIndex)).apply {
            putExtra(BaseSpaceActivity.EXTRA_SPACE_ID, space.id)
            putExtra(BaseSpaceActivity.EXTRA_SLOT_INDEX, space.slotIndex)
            putExtra(BaseSpaceActivity.EXTRA_NAME, space.name)
            putExtra(BaseSpaceActivity.EXTRA_URL, space.url)
            putExtra(BaseSpaceActivity.EXTRA_ICON_KEY, space.disguiseIconKey)
            putExtra(BaseSpaceActivity.EXTRA_CUSTOM_ICON_PATH, space.customIconPath)
            putExtra(BaseSpaceActivity.EXTRA_ACCENT_HEX, space.accentHex)
            putExtra(BaseSpaceActivity.EXTRA_DESKTOP_MODE, space.isDesktopMode)
            putExtra(BaseSpaceActivity.EXTRA_IS_LOCKED, space.isLocked)
            putExtra(BaseSpaceActivity.EXTRA_PENDING_CLEAR, space.pendingClearData)
            putExtra(BaseSpaceActivity.EXTRA_FLAG_SECURE, flagSecure)
            addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        }
        context.startActivity(intent)
    }
}
