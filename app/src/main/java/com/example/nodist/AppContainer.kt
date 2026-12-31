package com.example.nodist

import android.content.Context
import com.example.nodist.data.local.NodistDatabase
import com.example.nodist.data.repository.MonitoredAppRepository
import com.example.nodist.data.repository.UsageHistoryRepository
import com.example.nodist.data.system.AndroidInstalledAppsProvider
import com.example.nodist.data.system.AndroidPermissionMonitor
import com.example.nodist.data.system.AndroidUsageStatsReader
import com.example.nodist.data.system.InstalledAppsProvider
import com.example.nodist.data.system.PermissionMonitor
import com.example.nodist.data.system.UsageStatsReader
import com.example.nodist.domain.BlockAttemptDebouncer
import com.example.nodist.domain.DefaultRuleEvaluator
import com.example.nodist.domain.RuleEvaluator

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: NodistDatabase by lazy {
        NodistDatabase.create(appContext)
    }

    val monitoredAppRepository: MonitoredAppRepository by lazy {
        MonitoredAppRepository(
            monitoredAppDao = database.monitoredAppDao(),
            scheduleRuleDao = database.scheduleRuleDao(),
            selfPackageName = appContext.packageName
        )
    }

    val usageHistoryRepository: UsageHistoryRepository by lazy {
        UsageHistoryRepository(
            blockedAttemptDao = database.blockedAttemptDao(),
            dailyUsageSummaryDao = database.dailyUsageSummaryDao()
        )
    }

    val permissionMonitor: PermissionMonitor by lazy {
        AndroidPermissionMonitor(appContext)
    }

    val installedAppsProvider: InstalledAppsProvider by lazy {
        AndroidInstalledAppsProvider(appContext)
    }

    val usageStatsReader: UsageStatsReader by lazy {
        AndroidUsageStatsReader(appContext)
    }

    val ruleEvaluator: RuleEvaluator by lazy {
        DefaultRuleEvaluator()
    }

    val blockAttemptDebouncer: BlockAttemptDebouncer by lazy {
        BlockAttemptDebouncer()
    }
}
