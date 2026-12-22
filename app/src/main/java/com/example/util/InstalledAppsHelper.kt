package com.example.util

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import com.example.data.SpaceCatalog
import com.example.data.SpaceTemplate
import com.example.work.VaultDeviceAdminReceiver

enum class WorkProfileStatus {
    ACTIVE,
    AVAILABLE_TO_CREATE,
    UNAVAILABLE
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isWorkProfileApp: Boolean,
    val workUserSerial: Long? = null,
    val hasWorkCloneAvailable: Boolean = false,
    val matchedTemplate: SpaceTemplate? = null
)

object InstalledAppsHelper {

    // Fast in-memory icon cache so scrolling Phone Apps & Spaces stays at 60/120fps
    private val iconCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    private val packageTemplateMap: Map<String, String> = mapOf(
        "com.whatsapp" to "whatsapp_web",
        "com.whatsapp.w4b" to "whatsapp_web",
        "com.facebook.katana" to "facebook",
        "com.facebook.lite" to "facebook",
        "com.instagram.android" to "instagram",
        "org.telegram.messenger" to "telegram_web",
        "org.thunderdog.challegram" to "telegram_web",
        "com.facebook.orca" to "messenger",
        "com.facebook.mlite" to "messenger",
        "com.twitter.android" to "x_web",
        "com.google.android.gm" to "gmail",
        "com.google.android.youtube" to "youtube",
        "com.linkedin.android" to "linkedin",
        "com.discord" to "discord",
        "com.reddit.frontpage" to "reddit",
        "com.zhiliaoapp.musically" to "tiktok",
        "com.ss.android.ugc.trill" to "tiktok"
    )

    fun matchWebTemplateForPackage(packageName: String): SpaceTemplate? {
        val key = packageTemplateMap[packageName] ?: return null
        return SpaceCatalog.templates.firstOrNull { it.key == key }
    }

    private fun cacheKey(packageName: String, workUserSerial: Long?): String {
        return "${packageName}_${workUserSerial ?: -1L}"
    }

    fun getCachedAppIcon(packageName: String, workUserSerial: Long? = null): Bitmap? {
        return iconCache.get(cacheKey(packageName, workUserSerial))
    }

    fun loadAndCacheAppIcon(
        context: Context,
        packageName: String,
        workUserSerial: Long? = null,
        sizePx: Int = 96
    ): Bitmap? {
        val key = cacheKey(packageName, workUserSerial)
        iconCache.get(key)?.let { return it }
        val drawable = loadAppIconDrawable(context, packageName, workUserSerial) ?: return null
        val bitmap = drawableToBitmap(drawable, sizePx)
        iconCache.put(key, bitmap)
        return bitmap
    }

    fun getWorkProfileStatus(context: Context): WorkProfileStatus {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

        val mySerial = userManager?.getSerialNumberForUser(android.os.Process.myUserHandle()) ?: -1L
        val profiles = launcherApps?.profiles.orEmpty()
        val hasSeparateProfile = profiles.any { handle ->
            (userManager?.getSerialNumberForUser(handle) ?: mySerial) != mySerial
        }
        if (hasSeparateProfile) return WorkProfileStatus.ACTIVE

        if (dpm == null) return WorkProfileStatus.UNAVAILABLE
        val component = ComponentName(context, VaultDeviceAdminReceiver::class.java)
        val hasFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        if (!hasFeature) return WorkProfileStatus.UNAVAILABLE

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val canProvision = runCatching {
                dpm.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)
            }.getOrDefault(false)
            if (canProvision) WorkProfileStatus.AVAILABLE_TO_CREATE else WorkProfileStatus.UNAVAILABLE
        } else {
            val intent = buildProvisionWorkProfileIntent(context, component)
            if (intent.resolveActivity(context.packageManager) != null) {
                WorkProfileStatus.AVAILABLE_TO_CREATE
            } else {
                WorkProfileStatus.UNAVAILABLE
            }
        }
    }

    fun buildProvisionWorkProfileIntent(
        context: Context,
        component: ComponentName = ComponentName(context, VaultDeviceAdminReceiver::class.java)
    ): Intent {
        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME, component)
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DevicePolicyManager.EXTRA_PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED, true)
            }
        }
    }

    fun openSystemDualAppsOrSettings(context: Context): Boolean {
        val candidates = listOf(
            // Xiaomi / POCO / Redmi Dual Apps
            Intent().setClassName("com.miui.securitycore", "com.miui.securityspace.ui.activity.XSpaceSettingActivity"),
            Intent("miui.intent.action.APP_XSPACE"),
            // Samsung Dual Messenger
            Intent().setClassName("com.samsung.android.da.daagent", "com.samsung.android.da.daagent.ui.MainActivity"),
            // OnePlus / OPPO / Realme App Cloner
            Intent().setClassName("com.oplus.multiapp", "com.oplus.multiapp.ui.MultiAppMainActivity"),
            Intent().setClassName("com.coloros.oppomultiapp", "com.coloros.oppomultiapp.ui.MultiAppMainActivity"),
            // Vivo App Clone
            Intent().setClassName("com.vivo.appclone", "com.vivo.appclone.ui.AppCloneMainActivity"),
            // Fallback to Android Settings -> Apps
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun loadInstalledApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val ownPackage = context.packageName
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val myHandle = android.os.Process.myUserHandle()
        val mySerial = userManager?.getSerialNumberForUser(myHandle) ?: -1L

        val workProfileApps = mutableListOf<InstalledAppInfo>()
        val workPackageSet = mutableSetOf<String>()

        launcherApps?.profiles?.forEach { profile ->
            val serial = userManager?.getSerialNumberForUser(profile) ?: mySerial
            if (serial != mySerial) {
                runCatching {
                    launcherApps.getActivityList(null, profile).forEach { activityInfo ->
                        val pkg = activityInfo.applicationInfo.packageName
                        if (pkg != ownPackage) {
                            workPackageSet.add(pkg)
                            workProfileApps.add(
                                InstalledAppInfo(
                                    packageName = pkg,
                                    label = activityInfo.label?.toString().orEmpty().ifBlank { pkg },
                                    isWorkProfileApp = true,
                                    workUserSerial = serial,
                                    hasWorkCloneAvailable = true,
                                    matchedTemplate = matchWebTemplateForPackage(pkg)
                                )
                            )
                        }
                    }
                }
            }
        }

        val personalIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val personalApps = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    personalIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(personalIntent, 0)
            }
        }.getOrDefault(emptyList())
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPackage) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isWorkProfileApp = false,
                    workUserSerial = null,
                    hasWorkCloneAvailable = pkg in workPackageSet,
                    matchedTemplate = matchWebTemplateForPackage(pkg)
                )
            }
            .distinctBy { it.packageName }

        val merged = (workProfileApps.distinctBy { "${it.packageName}_${it.workUserSerial}" } + personalApps)
        return merged.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isWorkProfileApp }
                .thenByDescending { it.matchedTemplate != null }
                .thenBy { it.label.lowercase() }
        )
    }

    fun loadAppIconDrawable(
        context: Context,
        packageName: String,
        workUserSerial: Long? = null
    ): Drawable? {
        if (workUserSerial != null) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val targetHandle = userManager?.getUserForSerialNumber(workUserSerial)
            if (launcherApps != null && targetHandle != null) {
                val info = runCatching {
                    launcherApps.getActivityList(packageName, targetHandle).firstOrNull()
                }.getOrNull()
                if (info != null) {
                    return runCatching { info.getBadgedIcon(0) }.getOrNull()
                }
            }
        }
        return runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width == sizePx && src.height == sizePx) src
            else Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun launchInstalledApp(
        context: Context,
        packageName: String,
        workUserSerial: Long? = null
    ): Boolean {
        if (workUserSerial != null) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val targetHandle: UserHandle? = userManager?.getUserForSerialNumber(workUserSerial)
            if (launcherApps != null && targetHandle != null) {
                val component = runCatching {
                    launcherApps.getActivityList(packageName, targetHandle).firstOrNull()?.componentName
                }.getOrNull()
                if (component != null) {
                    return runCatching {
                        launcherApps.startMainActivity(component, targetHandle, null, null)
                        true
                    }.getOrDefault(false)
                }
            }
        }

        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openPlayStoreForApp(context: Context, packageName: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(marketIntent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(webIntent) }
        }
    }
}
