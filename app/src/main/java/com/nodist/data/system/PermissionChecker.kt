package com.nodist.data.system

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.nodist.domain.model.PermissionStatus
import com.nodist.service.NodistAccessibilityService

interface PermissionChecker {
    fun getCurrentStatus(): PermissionStatus
    fun createAccessibilitySettingsIntent(): Intent
    fun createUsageAccessSettingsIntent(): Intent
    fun createOverlaySettingsIntent(): Intent
}

class AndroidPermissionChecker(
    private val context: Context
) : PermissionChecker {

    override fun getCurrentStatus(): PermissionStatus = PermissionStatus(
        accessibilityEnabled = isAccessibilityServiceEnabled(),
        usageStatsEnabled = isUsageAccessGranted(),
        overlayEnabled = Settings.canDrawOverlays(context)
    )

    override fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    override fun createUsageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    override fun createOverlaySettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )

    private fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityEnabled = try {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                0
            )
        } catch (_: Exception) {
            0
        }
        if (accessibilityEnabled != 1) return false

        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(context, NodistAccessibilityService::class.java)
        val fullName = expectedComponent.flattenToString()
        val shortName = expectedComponent.flattenToShortString()

        return enabledServices.split(':').any { entry ->
            entry.equals(fullName, ignoreCase = true) ||
                entry.equals(shortName, ignoreCase = true)
        }
    }

    @Suppress("DEPRECATION")
    private fun isUsageAccessGranted(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
