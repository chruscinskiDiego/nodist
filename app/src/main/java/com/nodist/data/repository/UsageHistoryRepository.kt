package com.nodist.data.repository

import com.nodist.data.local.dao.BlockEventDao
import com.nodist.data.local.dao.DailyUsageSummaryDao
import com.nodist.data.local.entity.BlockEventEntity
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import com.nodist.domain.model.BlockReason
import kotlinx.coroutines.flow.Flow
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
                timestampEpochMs = timestampEpochMs,
                reason = reason.name
            )
        )
    }

    fun observeAvoidedAttemptsForDate(
        date: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<Int> {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return blockEventDao.observeCountInRange(startMs, endMs)
    }

    suspend fun countBlockEventsForDate(
        packageName: String,
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return blockEventDao.countForPackageInRange(packageName, startMs, endMs)
    }

    suspend fun getDistinctBlockedPackagesForDate(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return blockEventDao.getDistinctPackagesInRange(startMs, endMs)
    }

    suspend fun upsertDailySummaries(summaries: List<DailyUsageSummaryEntity>) {
        if (summaries.isNotEmpty()) {
            dailyUsageSummaryDao.upsertAll(summaries)
        }
    }

    suspend fun getSummariesForDate(date: LocalDate): List<DailyUsageSummaryEntity> =
        dailyUsageSummaryDao.getForDate(date.toString())
}
