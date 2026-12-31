package com.nodist.di

import android.content.Context
import com.nodist.data.local.NodistDatabase
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.repository.UsageHistoryRepository
import com.nodist.data.system.AndroidInstalledAppsProvider
import com.nodist.data.system.AndroidPermissionChecker
import com.nodist.data.system.AndroidUsageStatsProvider
import com.nodist.data.system.InstalledAppsProvider
import com.nodist.data.system.PermissionChecker
import com.nodist.data.system.UsageStatsProvider
import com.nodist.domain.evaluator.DefaultRuleEvaluator
import com.nodist.domain.evaluator.RuleEvaluator
import com.nodist.service.BlockDebounceTracker

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: NodistDatabase by lazy {
        NodistDatabase.create(appContext)
    }

    val monitoredAppRepository: MonitoredAppRepository by lazy {
        MonitoredAppRepository(
            monitoredAppDao = database.monitoredAppDao(),
            blockScheduleDao = database.blockScheduleDao(),
            selfPackageName = appContext.packageName
        )
    }

    val usageHistoryRepository: UsageHistoryRepository by lazy {
        UsageHistoryRepository(
            blockEventDao = database.blockEventDao(),
            dailyUsageSummaryDao = database.dailyUsageSummaryDao()
        )
    }

    val permissionChecker: PermissionChecker by lazy {
        AndroidPermissionChecker(appContext)
    }

    val installedAppsProvider: InstalledAppsProvider by lazy {
        AndroidInstalledAppsProvider(appContext)
    }

    val usageStatsProvider: UsageStatsProvider by lazy {
        AndroidUsageStatsProvider(appContext)
    }

    val ruleEvaluator: RuleEvaluator by lazy {
        DefaultRuleEvaluator()
    }

    val blockDebounceTracker: BlockDebounceTracker by lazy {
        BlockDebounceTracker()
    }
}
