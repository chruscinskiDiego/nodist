package com.example.nodist.data.repository

import com.example.nodist.data.local.dao.BlockedAttemptDao
import com.example.nodist.data.local.dao.DailyUsageSummaryDao
import com.example.nodist.data.local.entity.BlockedAttemptEntity
import com.example.nodist.data.local.entity.DailyUsageSummaryEntity
import com.example.nodist.domain.model.BlockReason
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

class UsageHistoryRepository(
    private val blockedAttemptDao: BlockedAttemptDao,
    private val dailyUsageSummaryDao: DailyUsageSummaryDao
) {

    suspend fun recordBlockedAttempt(
        packageName: String,
        reason: BlockReason,
        timestampEpochMs: Long = System.currentTimeMillis()
    ) {
        blockedAttemptDao.insert(
            BlockedAttemptEntity(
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
        return blockedAttemptDao.observeCountInRange(startMs, endMs)
    }

    suspend fun countBlockedAttemptsForDate(
        packageName: String,
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return blockedAttemptDao.countForPackageInRange(packageName, startMs, endMs)
    }

    suspend fun getDistinctBlockedPackagesForDate(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> {
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return blockedAttemptDao.getDistinctPackagesInRange(startMs, endMs)
    }

    suspend fun upsertDailySummaries(summaries: List<DailyUsageSummaryEntity>) {
        if (summaries.isNotEmpty()) {
            dailyUsageSummaryDao.upsertAll(summaries)
        }
    }

    suspend fun getSummariesForDate(date: LocalDate): List<DailyUsageSummaryEntity> =
        dailyUsageSummaryDao.getForDate(date.toString())
}
