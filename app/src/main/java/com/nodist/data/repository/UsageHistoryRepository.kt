package com.nodist.data.repository

import com.nodist.data.local.dao.BlockEventDao
import com.nodist.data.local.dao.DailyUsageSummaryDao
import com.nodist.data.local.entity.BlockEventEntity
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import com.nodist.domain.model.BlockReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

class UsageHistoryRepository(
    private val blockEventDao: BlockEventDao,
    private val dailyUsageSummaryDao: DailyUsageSummaryDao
) {

    suspend fun recordBlockEvent(
        packageName: String,
        reason: BlockReason,
        timestampEpochMs: Long = System.currentTimeMillis()
    ) {
        blockEventDao.insert(
            BlockEventEntity(
                packageName = packageName,
                timestamp = timestampEpochMs,
                reason = reason
            )
        )
    }

    fun observeAvoidedAttemptsForDate(
        date: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<Int> {
        val (startMs, endMs) = dayRangeMillis(date, zoneId)
        return blockEventDao.observeCountInRange(startMs, endMs)
    }

    fun observeAvoidedAttemptsForPackageOnDate(
        packageName: String,
        date: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<Int> {
        val (startMs, endMs) = dayRangeMillis(date, zoneId)
        return blockEventDao.observeCountByPackageInRange(packageName, startMs, endMs)
    }

    fun observeAvoidedAttemptsGroupedForDate(
        date: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<Map<String, Int>> {
        val (startMs, endMs) = dayRangeMillis(date, zoneId)
        return blockEventDao.observeCountsGroupedByPackageInRange(startMs, endMs)
            .map { counts -> counts.associate { it.packageName to it.blockedCount } }
    }

    suspend fun countBlockEventsForDate(
        packageName: String,
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val (startMs, endMs) = dayRangeMillis(date, zoneId)
        return blockEventDao.getCountByPackageInRange(packageName, startMs, endMs)
    }

    suspend fun getDistinctBlockedPackagesForDate(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> {
        val (startMs, endMs) = dayRangeMillis(date, zoneId)
        return blockEventDao.getPackagesWithEventsInRange(startMs, endMs)
    }

    suspend fun upsertDailySummaries(summaries: List<DailyUsageSummaryEntity>) {
        if (summaries.isEmpty()) return
        // Pre-persistence invariant checks (SPEC 03 Section 11).
        summaries.forEach { summary ->
            require(runCatching { LocalDate.parse(summary.date) }.isSuccess) {
                "Invalid ISO date format: ${summary.date}"
            }
            require(summary.totalUsageMinutes >= 0) {
                "totalUsageMinutes must be >= 0"
            }
            require(summary.blockedAttempts >= 0) {
                "blockedAttempts must be >= 0"
            }
        }
        dailyUsageSummaryDao.upsertAll(summaries)
    }

    fun observeSummariesByDateRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<DailyUsageSummaryEntity>> =
        dailyUsageSummaryDao.observeByDateRange(startDate.toString(), endDate.toString())

    fun observeSummariesByPackageInRange(
        packageName: String,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<DailyUsageSummaryEntity>> =
        dailyUsageSummaryDao.observeByPackageInRange(
            packageName = packageName,
            startDate = startDate.toString(),
            endDate = endDate.toString()
        )

    suspend fun getSummariesForDate(date: LocalDate): List<DailyUsageSummaryEntity> =
        dailyUsageSummaryDao.getByDate(date.toString())

    suspend fun pruneBlockEventsOlderThan(cutoffMillis: Long): Int =
        blockEventDao.deleteOlderThan(cutoffMillis)

    private fun dayRangeMillis(date: LocalDate, zoneId: ZoneId): Pair<Long, Long> {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return startMs to endMs
    }
}
