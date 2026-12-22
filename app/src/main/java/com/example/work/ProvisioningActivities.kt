package com.example.work

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle

/**
 * Required on Android 12+ (API 31+) by com.android.managedprovisioning.
 * Without this activity, ACTION_PROVISION_MANAGED_PROFILE immediately fails with
 * "Can't set up device — Contact your IT admin for help".
 */
class GetProvisioningModeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val resultIntent = Intent()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resultIntent.putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_MODE,
                DevicePolicyManager.PROVISIONING_MODE_MANAGED_PROFILE
            )
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}

/**
 * Required on Android 12+ (API 31+) after managed profile provisioning completes
 * to confirm policy compliance and enable the newly created Work Profile.
 */
class AdminPolicyComplianceActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val component = ComponentName(this, VaultDeviceAdminReceiver::class.java)
        runCatching {
            dpm?.setProfileName(component, "DualVault Work")
            dpm?.setProfileEnabled(component)
        }
        setResult(RESULT_OK, Intent())
        finish()
    }
}
