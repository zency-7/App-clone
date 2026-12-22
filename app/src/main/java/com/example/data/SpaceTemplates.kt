package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.ui.graphics.vector.ImageVector

enum class SpaceCategory(val label: String) {
    MESSAGING("Messaging"),
    SOCIAL("Social"),
    WORK("Work"),
    MEDIA("Media"),
    CUSTOM("Custom")
}

data class SpaceTemplate(
    val key: String,
    val name: String,
    val subtitle: String,
    val url: String,
    val category: SpaceCategory,
    val defaultIconKey: String,
    val accentHex: Long,
    val defaultDesktopMode: Boolean = false
)

data class DisguiseIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val isDisguise: Boolean = false
)

object SpaceCatalog {
    val templates: List<SpaceTemplate> = listOf(
        SpaceTemplate(
            key = "whatsapp_web",
            name = "WhatsApp Web",
            subtitle = "Secondary chat via desktop mode",
            url = "https://web.whatsapp.com",
            category = SpaceCategory.MESSAGING,
            defaultIconKey = "chat",
            accentHex = 0xFF34D399,
            defaultDesktopMode = true
        ),
        SpaceTemplate(
            key = "facebook",
            name = "Facebook",
            subtitle = "Separate feed & marketplace account",
            url = "https://m.facebook.com",
            category = SpaceCategory.SOCIAL,
            defaultIconKey = "public",
            accentHex = 0xFF60A5FA
        ),
        SpaceTemplate(
            key = "instagram",
            name = "Instagram",
            subtitle = "Creator or business profile",
            url = "https://www.instagram.com",
            category = SpaceCategory.SOCIAL,
            defaultIconKey = "camera",
            accentHex = 0xFFFB7185
        ),
        SpaceTemplate(
            key = "telegram_web",
            name = "Telegram Web",
            subtitle = "Dual messaging & channels",
            url = "https://web.telegram.org/k/",
            category = SpaceCategory.MESSAGING,
            defaultIconKey = "send",
            accentHex = 0xFF22D3EE
        ),
        SpaceTemplate(
            key = "messenger",
            name = "Messenger",
            subtitle = "Isolated inbox for work chats",
            url = "https://www.messenger.com",
            category = SpaceCategory.MESSAGING,
            defaultIconKey = "forum",
            accentHex = 0xFF818CF8,
            defaultDesktopMode = true
        ),
        SpaceTemplate(
            key = "x_web",
            name = "X",
            subtitle = "Alt timeline & bookmarks",
            url = "https://x.com",
            category = SpaceCategory.SOCIAL,
            defaultIconKey = "tag",
            accentHex = 0xFF94A3B8
        ),
        SpaceTemplate(
            key = "gmail",
            name = "Gmail",
            subtitle = "Separate inbox & workspace mail",
            url = "https://mail.google.com",
            category = SpaceCategory.WORK,
            defaultIconKey = "mail",
            accentHex = 0xFFF87171
        ),
        SpaceTemplate(
            key = "youtube",
            name = "YouTube",
            subtitle = "Dedicated subscriptions & history",
            url = "https://m.youtube.com",
            category = SpaceCategory.MEDIA,
            defaultIconKey = "play",
            accentHex = 0xFFEF4444
        ),
        SpaceTemplate(
            key = "linkedin",
            name = "LinkedIn",
            subtitle = "Networking & career profile",
            url = "https://www.linkedin.com",
            category = SpaceCategory.WORK,
            defaultIconKey = "briefcase",
            accentHex = 0xFF38BDF8
        ),
        SpaceTemplate(
            key = "discord",
            name = "Discord",
            subtitle = "Community & gaming server login",
            url = "https://discord.com/app",
            category = SpaceCategory.MESSAGING,
            defaultIconKey = "headset",
            accentHex = 0xFFA78BFA,
            defaultDesktopMode = true
        ),
        SpaceTemplate(
            key = "reddit",
            name = "Reddit",
            subtitle = "Dedicated interest account",
            url = "https://www.reddit.com",
            category = SpaceCategory.SOCIAL,
            defaultIconKey = "groups",
            accentHex = 0xFFF59E0B
        ),
        SpaceTemplate(
            key = "tiktok",
            name = "TikTok",
            subtitle = "Second creator feed",
            url = "https://www.tiktok.com",
            category = SpaceCategory.MEDIA,
            defaultIconKey = "music",
            accentHex = 0xFF2DD4BF
        )
    )

    val accentSwatches: List<Pair<String, Long>> = listOf(
        "Cyan" to 0xFF22D3EE,
        "Emerald" to 0xFF34D399,
        "Blue" to 0xFF60A5FA,
        "Violet" to 0xFFA78BFA,
        "Amber" to 0xFFF59E0B,
        "Rose" to 0xFFFB7185
    )

    val iconOptions: List<DisguiseIconOption> = listOf(
        DisguiseIconOption("shield", "Shield", Icons.Rounded.Shield, isDisguise = false),
        DisguiseIconOption("calculator", "Calculator", Icons.Rounded.Calculate, isDisguise = true),
        DisguiseIconOption("notes", "Notes", Icons.Rounded.Description, isDisguise = true),
        DisguiseIconOption("clock", "Clock", Icons.Rounded.Schedule, isDisguise = true),
        DisguiseIconOption("weather", "Weather", Icons.Rounded.Cloud, isDisguise = true),
        DisguiseIconOption("calendar", "Calendar", Icons.Rounded.CalendarMonth, isDisguise = true),
        DisguiseIconOption("music", "Music", Icons.Rounded.MusicNote, isDisguise = true),
        DisguiseIconOption("briefcase", "Briefcase", Icons.Rounded.BusinessCenter, isDisguise = true),
        DisguiseIconOption("globe", "Browser", Icons.Rounded.Language, isDisguise = false),
        DisguiseIconOption("chat", "Chat", Icons.Rounded.ChatBubble, isDisguise = false),
        DisguiseIconOption("send", "Send", Icons.Rounded.Send, isDisguise = false),
        DisguiseIconOption("forum", "Forum", Icons.Rounded.Forum, isDisguise = false),
        DisguiseIconOption("public", "Social", Icons.Rounded.Public, isDisguise = false),
        DisguiseIconOption("camera", "Camera", Icons.Rounded.PhotoCamera, isDisguise = false),
        DisguiseIconOption("mail", "Mail", Icons.Rounded.AlternateEmail, isDisguise = false),
        DisguiseIconOption("play", "Media", Icons.Rounded.PlayCircle, isDisguise = false),
        DisguiseIconOption("headset", "Audio", Icons.Rounded.HeadsetMic, isDisguise = false),
        DisguiseIconOption("groups", "Groups", Icons.Rounded.Groups, isDisguise = false),
        DisguiseIconOption("tag", "Feed", Icons.Rounded.Tag, isDisguise = false),
        DisguiseIconOption("workspaces", "Spaces", Icons.Rounded.Workspaces, isDisguise = false)
    )

    fun iconForKey(key: String): ImageVector {
        return iconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Shield
    }
}
