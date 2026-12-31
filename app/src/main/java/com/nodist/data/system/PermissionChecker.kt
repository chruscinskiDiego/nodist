package com.nodist.data.system

import android.Manifest
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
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

    override fun createUsageAccessSettingsIntent(): Intent {
        val packageSpecific = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        return if (canResolve(packageSpecific)) {
            packageSpecific
        } else {
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        }
    }

    override fun createOverlaySettingsIntent(): Intent {
        val packageSpecific = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        return if (canResolve(packageSpecific)) {
            packageSpecific
        } else {
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        }
    }

    private fun canResolve(intent: Intent): Boolean {
        val pm = context.packageManager
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, 0)
        }
        return resolved != null
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (accessibilityManager == null || !accessibilityManager.isEnabled) {
            return false
        }

        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(context, NodistAccessibilityService::class.java)
        return enabledServices.split(':').any { entry ->
            val parsed = ComponentName.unflattenFromString(entry.trim())
            parsed == expectedComponent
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
        return when (mode) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT -> {
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            }

            else -> false
        }
    }
}
