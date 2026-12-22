package com.example

import android.app.ActivityManager
import android.app.Application
import android.os.Build
import android.os.Process
import android.webkit.WebView
import com.example.data.ClonedSpaceRepository
import com.example.data.DualVaultDatabase
import com.example.data.SecurityRepository

class DualVaultApp : Application() {

    val isMainProcess: Boolean by lazy {
        val processName = currentProcessName()
        processName == packageName || !processName.contains(":space")
    }

    val database: DualVaultDatabase by lazy {
        DualVaultDatabase.getInstance(this)
    }

    val spaceRepository: ClonedSpaceRepository by lazy {
        ClonedSpaceRepository(database.clonedSpaceDao(), this)
    }

    val securityRepository: SecurityRepository by lazy {
        SecurityRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = currentProcessName()
            val marker = ":space"
            val idx = processName.indexOf(marker)
            if (idx >= 0) {
                val suffixNumber = processName.substring(idx + marker.length).trim()
                if (suffixNumber.isNotEmpty() && suffixNumber.all { it.isDigit() }) {
                    runCatching {
                        WebView.setDataDirectorySuffix("space_slot_$suffixNumber")
                    }
                }
            }
        }
    }

    private fun currentProcessName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return getProcessName() ?: packageName
        }
        val pid = Process.myPid()
        val am = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
        return am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName ?: packageName
    }
}
