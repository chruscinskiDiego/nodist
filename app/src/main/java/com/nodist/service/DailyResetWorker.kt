package com.nodist.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nodist.NodistApplication
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.repository.UsageHistoryRepository
import com.nodist.data.system.UsageStatsProvider
import java.time.LocalDate

class DailyResetWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? NodistApplication)?.container
            ?: return Result.failure()

        val targetDate = inputData.getString(KEY_TARGET_DATE_ISO)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now().minusDays(1)

        return try {
            consolidateDate(
                date = targetDate,
                monitoredAppRepository = container.monitoredAppRepository,
                usageHistoryRepository = container.usageHistoryRepository,
                usageStatsProvider = container.usageStatsProvider
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_TARGET_DATE_ISO = "key_target_date_iso"

        suspend fun consolidateDate(
            date: LocalDate,
            monitoredAppRepository: MonitoredAppRepository,
            usageHistoryRepository: UsageHistoryRepository,
            usageStatsProvider: UsageStatsProvider
        ) {
            val enabledPackages = monitoredAppRepository.getEnabledPackageNames()
            val blockedPackages = usageHistoryRepository.getDistinctBlockedPackagesForDate(date)
            val allPackages = (enabledPackages + blockedPackages).toSet()
            if (allPackages.isEmpty()) return

            val usageByPackage = usageStatsProvider.getUsageMinutesForDate(allPackages, date)
            val dateIso = date.toString()

            val summaries = allPackages.map { pkg ->
                val attempts = usageHistoryRepository.countBlockEventsForDate(pkg, date)
                DailyUsageSummaryEntity(
                    dateIso = dateIso,
                    packageName = pkg,
                    totalUsageMinutes = (usageByPackage[pkg] ?: 0).coerceAtLeast(0),
                    blockedAttemptsCount = attempts.coerceAtLeast(0)
                )
            }

            usageHistoryRepository.upsertDailySummaries(summaries)
        }
    }
}
