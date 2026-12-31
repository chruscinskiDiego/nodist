package com.nodist.service

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.nodist.data.local.NodistDatabase
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.repository.UsageHistoryRepository
import com.nodist.data.system.UsageStatsProvider
import com.nodist.domain.model.BlockReason
import kotlinx.coroutines.flow.first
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
            managedAppDao = database.managedAppDao(),
            blockScheduleDao = database.blockScheduleDao(),
            selfPackageName = "com.nodist"
        )
        usageHistoryRepository = UsageHistoryRepository(
            blockEventDao = database.blockEventDao(),
            dailyUsageSummaryDao = database.dailyUsageSummaryDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun consolidateDateRunsIdempotentlyForActiveAndDeactivatedAppsAndPrunesEventsOlderThan90Days() = runTest {
        val targetDate = LocalDate.of(2026, 12, 30)
        val zone = ZoneId.systemDefault()
        val noonMs = targetDate.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val oldEventMs = targetDate.minusDays(95).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val activePkg = "com.instagram.android"
        val deactivatedPkg = "com.zhiliaoapp.musically"

        monitoredAppRepository.setMonitoringEnabled(activePkg, "Instagram", enabled = true, nowEpochMs = oldEventMs)
        monitoredAppRepository.setMonitoringEnabled(deactivatedPkg, "TikTok", enabled = true, nowEpochMs = noonMs)

        // Old event (> 90 days) + yesterday events
        usageHistoryRepository.recordBlockEvent(activePkg, BlockReason.DAILY_LIMIT, oldEventMs)
        usageHistoryRepository.recordBlockEvent(activePkg, BlockReason.DAILY_LIMIT, noonMs)
        usageHistoryRepository.recordBlockEvent(activePkg, BlockReason.SCHEDULE, noonMs + 10_000L)
        usageHistoryRepository.recordBlockEvent(deactivatedPkg, BlockReason.SCHEDULE, noonMs)

        // Deactivate TikTok before midnight (must still be consolidated because it had events yesterday)
        monitoredAppRepository.setMonitoringEnabled(deactivatedPkg, "TikTok", enabled = false)

        val fakeUsageProvider = object : UsageStatsProvider {
            override suspend fun getTodayUsageMinutes(packageName: String, nowEpochMillis: Long) = 35
            override suspend fun getTodayUsageMinutesBatch(packageNames: Set<String>, nowEpochMillis: Long) =
                packageNames.associateWith { 35 }
            override suspend fun getUsageMinutesForDate(packageNames: Set<String>, date: LocalDate) =
                packageNames.associateWith { if (it == activePkg) 35 else 15 }
        }

        // Run consolidation twice for idempotency check
        DailyResetWorker.consolidateDate(
            date = targetDate,
            monitoredAppRepository = monitoredAppRepository,
            usageHistoryRepository = usageHistoryRepository,
            usageStatsProvider = fakeUsageProvider,
            zoneId = zone
        )
        DailyResetWorker.consolidateDate(
            date = targetDate,
            monitoredAppRepository = monitoredAppRepository,
            usageHistoryRepository = usageHistoryRepository,
            usageStatsProvider = fakeUsageProvider,
            zoneId = zone
        )

        val summaries = usageHistoryRepository.getSummariesForDate(targetDate).associateBy { it.packageName }
        assertEquals(2, summaries.size)
        assertEquals(35, summaries[activePkg]?.totalUsageMinutes)
        assertEquals(2, summaries[activePkg]?.blockedAttempts)
        assertEquals(15, summaries[deactivatedPkg]?.totalUsageMinutes)
        assertEquals(1, summaries[deactivatedPkg]?.blockedAttempts)

        // Old event (> 90 days) must be pruned, while the 3 recent events remain
        val remainingEvents = database.blockEventDao().observeCountInRange(0L, Long.MAX_VALUE).first()
        assertEquals(3, remainingEvents)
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
