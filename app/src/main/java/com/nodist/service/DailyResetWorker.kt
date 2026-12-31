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
import java.time.ZoneId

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
        const val RAW_EVENT_RETENTION_DAYS = 90L

        fun schedule(context: Context) {
            DailyResetScheduler.schedule(context)
        }

        suspend fun consolidateDate(
            date: LocalDate,
            monitoredAppRepository: MonitoredAppRepository,
            usageHistoryRepository: UsageHistoryRepository,
            usageStatsProvider: UsageStatsProvider,
            zoneId: ZoneId = ZoneId.systemDefault()
        ) {
            val activePackages = monitoredAppRepository.getEnabledPackageNames()
            val blockedPackages = usageHistoryRepository.getDistinctBlockedPackagesForDate(date, zoneId)
            val allPackages = (activePackages + blockedPackages).toSet()

            if (allPackages.isNotEmpty()) {
                val usageByPackage = usageStatsProvider.getUsageMinutesForDate(allPackages, date)
                val dateIso = date.toString()

                val summaries = allPackages.map { pkg ->
                    val attempts = usageHistoryRepository.countBlockEventsForDate(pkg, date, zoneId)
                    DailyUsageSummaryEntity(
                        date = dateIso,
                        packageName = pkg,
                        totalUsageMinutes = (usageByPackage[pkg] ?: 0).coerceAtLeast(0),
                        blockedAttempts = attempts.coerceAtLeast(0)
                    )
                }

                usageHistoryRepository.upsertDailySummaries(summaries)
            }

            // Light retention cleanup (SPEC 03 Section 5): runs ONLY after upsertAll succeeds.
            val cutoffDate = date.plusDays(1).minusDays(RAW_EVENT_RETENTION_DAYS)
            val cutoffMillis = cutoffDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            usageHistoryRepository.pruneBlockEventsOlderThan(cutoffMillis)
        }
    }
}
