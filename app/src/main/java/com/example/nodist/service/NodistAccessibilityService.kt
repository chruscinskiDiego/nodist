package com.example.nodist.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.nodist.NodistApplication
import com.example.nodist.domain.model.EvaluationResult
import com.example.nodist.domain.model.MonitoredAppRules
import com.example.nodist.ui.block.BlockActivity
import com.example.nodist.ui.block.BlockScreenArgs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicReference

class NodistAccessibilityService : AccessibilityService() {

    private var serviceScope: CoroutineScope? = null
    private val cachedRulesByPackage = AtomicReference<Map<String, MonitoredAppRules>>(emptyMap())

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        serviceScope = scope

        val container = (application as NodistApplication).container
        scope.launch {
            container.monitoredAppRepository
                .observeEnabledAppsWithRules()
                .collect { enabledApps ->
                    cachedRulesByPackage.set(enabledApps.associateBy { it.packageName })
                }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val targetPackage = event.packageName?.toString()
        if (targetPackage.isNullOrBlank() || targetPackage == applicationContext.packageName) {
            return
        }

        val rules = cachedRulesByPackage.get()[targetPackage] ?: return
        val scope = serviceScope ?: return
        val container = (application as NodistApplication).container

        scope.launch {
            val now = ZonedDateTime.now()
            val nowEpochMs = now.toInstant().toEpochMilli()
            val currentMinuteOfDay = now.hour * 60 + now.minute

            val usageMinutesToday = if (rules.dailyLimitMinutes != null) {
                container.usageStatsReader.getTodayUsageMinutes(targetPackage, nowEpochMs)
            } else {
                0
            }

            val evaluation = container.ruleEvaluator.evaluate(
                rules = rules,
                usageMinutesToday = usageMinutesToday,
                dayOfWeek = now.dayOfWeek,
                currentMinuteOfDay = currentMinuteOfDay
            )

            if (evaluation is EvaluationResult.Blocked) {
                val args = BlockScreenArgs(
                    packageName = rules.packageName,
                    appName = rules.appName,
                    reason = evaluation.reason,
                    dailyLimitMinutes = evaluation.dailyLimitMinutes,
                    blockedUntilMinuteOfDay = evaluation.blockedUntilMinuteOfDay
                )
                startActivity(BlockActivity.createIntent(applicationContext, args))

                if (container.blockAttemptDebouncer.shouldRecord(targetPackage, nowEpochMs)) {
                    launch(Dispatchers.IO) {
                        container.usageHistoryRepository.recordBlockedAttempt(
                            packageName = targetPackage,
                            reason = evaluation.reason,
                            timestampEpochMs = nowEpochMs
                        )
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // Event-driven service: no ongoing polling or active stream to pause.
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        cachedRulesByPackage.set(emptyMap())
        super.onDestroy()
    }
}
