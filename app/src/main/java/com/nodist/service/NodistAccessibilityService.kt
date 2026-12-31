package com.nodist.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.nodist.NodistApplication
import com.nodist.domain.model.BlockDecision
import com.nodist.domain.model.ManagedApp
import com.nodist.ui.blocker.BlockScreenArgs
import com.nodist.ui.blocker.BlockingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class NodistAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null

    @Volatile
    private var activeRulesCache: Map<String, ManagedApp> = emptyMap()

    @Volatile
    private var lastForegroundPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serviceScope = scope

        val container = (application as NodistApplication).container
        scope.launch {
            container.monitoredAppRepository
                .observeActiveAppsForProtection()
                .collect { enabledApps ->
                    activeRulesCache = enabledApps.associateBy { it.packageName }
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        // Fast-path filter (Main Thread, O(1)): ignore self, SystemUI overlays, and active blocker.
        val targetPackage = event.packageName?.toString()
        if (targetPackage.isNullOrBlank() ||
            targetPackage == applicationContext.packageName ||
            targetPackage == SYSTEM_UI_PACKAGE ||
            BlockingActivity.isVisible
        ) {
            return
        }

        // Update latest foreground package BEFORE cache lookup so exiting to Home/another app
        // immediately invalidates any in-flight asynchronous evaluation (anti-ghost block).
        lastForegroundPackage = targetPackage

        val managedApp = activeRulesCache[targetPackage] ?: return
        val scope = serviceScope ?: return
        val container = (application as NodistApplication).container

        scope.launch {
            val now = ZonedDateTime.now()
            val nowEpochMs = now.toInstant().toEpochMilli()
            val currentMinuteOfDay = now.hour * 60 + now.minute

            val usedMinutesToday = if (managedApp.dailyLimitMinutes != null) {
                container.usageStatsProvider.getTodayUsageMinutes(targetPackage, nowEpochMs)
            } else {
                0
            }

            val decision = container.ruleEvaluator.evaluate(
                app = managedApp,
                usedMinutesToday = usedMinutesToday,
                dayOfWeek = now.dayOfWeek,
                currentMinuteOfDay = currentMinuteOfDay
            )

            if (decision is BlockDecision.Blocked) {
                // Ghost-block prevention: abort if user already left the monitored app.
                if (lastForegroundPackage != targetPackage) return@launch

                val args = BlockScreenArgs(
                    packageName = managedApp.packageName,
                    appName = managedApp.appName,
                    reason = decision.reason,
                    limitMinutes = decision.limitMinutes,
                    unblockMinuteOfDay = decision.unblockMinuteOfDay
                )
                startActivity(BlockingActivity.createIntent(applicationContext, args))

                if (container.blockDebounceTracker.shouldRecord(targetPackage)) {
                    container.usageHistoryRepository.recordBlockEvent(
                        packageName = targetPackage,
                        reason = decision.reason,
                        timestampEpochMs = nowEpochMs
                    )
                }
            }
        }
    }

    override fun onInterrupt() {
        // Passive event-driven service: no polling loop to interrupt.
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        activeRulesCache = emptyMap()
        lastForegroundPackage = null
        super.onDestroy()
    }

    companion object {
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
    }
}
