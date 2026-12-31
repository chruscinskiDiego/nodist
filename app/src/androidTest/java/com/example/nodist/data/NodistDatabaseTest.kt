package com.example.nodist.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.nodist.data.local.NodistDatabase
import com.example.nodist.data.local.entity.BlockedAttemptEntity
import com.example.nodist.data.local.entity.DailyUsageSummaryEntity
import com.example.nodist.data.local.entity.MonitoredAppEntity
import com.example.nodist.data.local.entity.ScheduleRuleEntity
import com.example.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NodistDatabaseTest {

    private lateinit var database: NodistDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NodistDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun deletingMonitoredAppCascadesScheduleRulesButKeepsBlockedAttempts() = runTest {
        val pkg = "com.instagram.android"
        database.monitoredAppDao().upsert(
            MonitoredAppEntity(
                packageName = pkg,
                appName = "Instagram",
                isMonitoringEnabled = true,
                dailyLimitMinutes = 30,
                createdAtEpochMs = 1_000L,
                updatedAtEpochMs = 1_000L
            )
        )
        database.scheduleRuleDao().insert(
            ScheduleRuleEntity(
                packageName = pkg,
                startMinuteOfDay = 480,
                endMinuteOfDay = 1080,
                daysOfWeekMask = WeekdayMask.WEEKDAYS,
                isEnabled = true
            )
        )
        database.blockedAttemptDao().insert(
            BlockedAttemptEntity(
                packageName = pkg,
                timestampEpochMs = 5_000L,
                reason = "DAILY_LIMIT"
            )
        )

        database.monitoredAppDao().deleteByPackageName(pkg)

        assertTrue(database.scheduleRuleDao().getForPackage(pkg).isEmpty())
        val remainingAttempts = database.blockedAttemptDao().observeCountInRange(0L, 10_000L).first()
        assertEquals(1, remainingAttempts)
    }

    @Test
    fun upsertDailySummaryPreventsDuplicatesOnCompositeKey() = runTest {
        val dateIso = "2026-12-30"
        val pkg = "com.zhiliaoapp.musically"

        database.dailyUsageSummaryDao().upsert(
            DailyUsageSummaryEntity(
                dateIso = dateIso,
                packageName = pkg,
                totalUsageMinutes = 42,
                blockedAttemptsCount = 3
            )
        )
        database.dailyUsageSummaryDao().upsert(
            DailyUsageSummaryEntity(
                dateIso = dateIso,
                packageName = pkg,
                totalUsageMinutes = 45,
                blockedAttemptsCount = 4
            )
        )

        val summaries = database.dailyUsageSummaryDao().getForDate(dateIso)
        assertEquals(1, summaries.size)
        assertEquals(45, summaries.first().totalUsageMinutes)
        assertEquals(4, summaries.first().blockedAttemptsCount)
    }
}
