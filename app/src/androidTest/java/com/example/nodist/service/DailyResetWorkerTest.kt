package com.example.nodist.service

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.nodist.data.local.NodistDatabase
import com.example.nodist.data.repository.MonitoredAppRepository
import com.example.nodist.data.repository.UsageHistoryRepository
import com.example.nodist.data.system.UsageStatsReader
import com.example.nodist.domain.model.BlockReason
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class DailyResetWorkerTest {

    private lateinit var database: NodistDatabase
    private lateinit var monitoredAppRepository: MonitoredAppRepository
    private lateinit var usageHistoryRepository: UsageHistoryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NodistDatabase::class.java
        ).allowMainThreadQueries().build()

        monitoredAppRepository = MonitoredAppRepository(
            monitoredAppDao = database.monitoredAppDao(),
            scheduleRuleDao = database.scheduleRuleDao(),
            selfPackageName = "com.example.nodist"
        )
        usageHistoryRepository = UsageHistoryRepository(
            blockedAttemptDao = database.blockedAttemptDao(),
            dailyUsageSummaryDao = database.dailyUsageSummaryDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun consolidateDateRunsIdempotentlyWithoutDuplicates() = runTest {
        val targetDate = LocalDate.of(2026, 12, 30)
        val zone = ZoneId.systemDefault()
        val noonMs = targetDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val pkg = "com.instagram.android"

        monitoredAppRepository.setMonitoringEnabled(pkg, "Instagram", enabled = true, nowEpochMs = noonMs)
        usageHistoryRepository.recordBlockedAttempt(pkg, BlockReason.DAILY_LIMIT, noonMs)
        usageHistoryRepository.recordBlockedAttempt(pkg, BlockReason.SCHEDULE, noonMs + 10_000L)

        val fakeUsageReader = object : UsageStatsReader {
            override suspend fun getTodayUsageMinutes(packageName: String, nowEpochMillis: Long) = 35
            override suspend fun getTodayUsageMinutesBatch(packageNames: Set<String>, nowEpochMillis: Long) =
                packageNames.associateWith { 35 }
            override suspend fun getUsageMinutesForDate(packageNames: Set<String>, date: LocalDate) =
                packageNames.associateWith { 35 }
        }

        // Execute consolidation twice for the same date
        DailyResetWorker.consolidateDate(
            date = targetDate,
            monitoredAppRepository = monitoredAppRepository,
            usageHistoryRepository = usageHistoryRepository,
            usageStatsReader = fakeUsageReader
        )
        DailyResetWorker.consolidateDate(
            date = targetDate,
            monitoredAppRepository = monitoredAppRepository,
            usageHistoryRepository = usageHistoryRepository,
            usageStatsReader = fakeUsageReader
        )

        val summaries = usageHistoryRepository.getSummariesForDate(targetDate)
        assertEquals(1, summaries.size)
        assertEquals(pkg, summaries.first().packageName)
        assertEquals(35, summaries.first().totalUsageMinutes)
        assertEquals(2, summaries.first().blockedAttemptsCount)
    }

    @Test
    fun workerBuilderExecutesSuccessfully() = runTest {
        val worker = TestListenableWorkerBuilder<DailyResetWorker>(
            context = ApplicationProvider.getApplicationContext()
        ).setInputData(
            workDataOf(DailyResetWorker.KEY_TARGET_DATE_ISO to "2026-12-30")
        ).build()

        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)
    }
}
