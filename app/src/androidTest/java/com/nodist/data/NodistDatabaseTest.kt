package com.nodist.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nodist.data.local.NodistDatabase
import com.nodist.data.local.converter.NodistTypeConverters
import com.nodist.data.local.entity.BlockEventEntity
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import com.nodist.data.local.entity.ManagedAppEntity
import com.nodist.domain.model.BlockReason
import com.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun insertAndUpdateManagedAppWithNullAndIntDailyLimit() = runTest {
        val pkg = "com.instagram.android"
        database.managedAppDao().upsert(
            ManagedAppEntity(
                packageName = pkg,
                appName = "Instagram",
                dailyLimitMinutes = null,
                isActive = true,
                createdAt = 1_000L
            )
        )
        assertNull(database.managedAppDao().getByPackage(pkg)?.dailyLimitMinutes)

        database.managedAppDao().updateDailyLimit(pkg, 30)
        assertEquals(30, database.managedAppDao().getByPackage(pkg)?.dailyLimitMinutes)
    }

    @Test
    fun observeActiveAppsWithSchedulesExcludesInactiveApps() = runTest {
        database.managedAppDao().upsert(
            ManagedAppEntity("com.active.app", "Active", 30, isActive = true, createdAt = 1_000L)
        )
        database.managedAppDao().upsert(
            ManagedAppEntity("com.inactive.app", "Inactive", 30, isActive = false, createdAt = 1_000L)
        )

        val active = database.managedAppDao().observeActiveAppsWithSchedules().first()
        assertEquals(1, active.size)
        assertEquals("com.active.app", active.first().app.packageName)
    }

    @Test
    fun deletingManagedAppCascadesToSchedulesEventsAndSummaries() = runTest {
        val pkg = "com.instagram.android"
        database.managedAppDao().upsert(
            ManagedAppEntity(pkg, "Instagram", 30, isActive = true, createdAt = 1_000L)
        )
        database.blockScheduleDao().upsert(
            BlockScheduleEntity(
                packageName = pkg,
                startMinuteOfDay = 480,
                endMinuteOfDay = 1080,
                daysOfWeekMask = WeekdayMask.WEEKDAYS,
                isEnabled = true
            )
        )
        database.blockEventDao().insert(
            BlockEventEntity(packageName = pkg, timestamp = 5_000L, reason = BlockReason.DAILY_LIMIT)
        )
        database.dailyUsageSummaryDao().upsert(
            DailyUsageSummaryEntity(
                date = "2026-12-30",
                packageName = pkg,
                totalUsageMinutes = 30,
                blockedAttempts = 1
            )
        )

        database.managedAppDao().deleteByPackage(pkg)

        assertTrue(database.blockScheduleDao().getEnabledByPackage(pkg).isEmpty())
        assertEquals(0, database.blockEventDao().observeCountInRange(0L, 10_000L).first())
        assertTrue(database.dailyUsageSummaryDao().getByDate("2026-12-30").isEmpty())
    }

    @Test
    fun observeCountInRangeRespectsSemiOpenIntervalBoundaries() = runTest {
        val pkg = "com.instagram.android"
        database.managedAppDao().upsert(
            ManagedAppEntity(pkg, "Instagram", 30, isActive = true, createdAt = 1_000L)
        )
        val startMillis = 10_000L
        val endMillis = 20_000L

        // Before start -> excluded
        database.blockEventDao().insert(BlockEventEntity(packageName = pkg, timestamp = 9_999L, reason = BlockReason.SCHEDULE))
        // Exactly at start -> included
        database.blockEventDao().insert(BlockEventEntity(packageName = pkg, timestamp = startMillis, reason = BlockReason.DAILY_LIMIT))
        // Inside range -> included
        database.blockEventDao().insert(BlockEventEntity(packageName = pkg, timestamp = 15_000L, reason = BlockReason.SCHEDULE))
        // Exactly at end -> excluded
        database.blockEventDao().insert(BlockEventEntity(packageName = pkg, timestamp = endMillis, reason = BlockReason.DAILY_LIMIT))

        val count = database.blockEventDao().observeCountInRange(startMillis, endMillis).first()
        assertEquals(2, count)
    }

    @Test
    fun observeCountsGroupedByPackageInRangeAggregatesWithoutNPlusOne() = runTest {
        val insta = "com.instagram.android"
        val tiktok = "com.zhiliaoapp.musically"
        database.managedAppDao().upsert(ManagedAppEntity(insta, "Instagram", 30, true, 1_000L))
        database.managedAppDao().upsert(ManagedAppEntity(tiktok, "TikTok", 45, true, 1_000L))

        database.blockEventDao().insert(BlockEventEntity(packageName = insta, timestamp = 1_100L, reason = BlockReason.DAILY_LIMIT))
        database.blockEventDao().insert(BlockEventEntity(packageName = insta, timestamp = 1_200L, reason = BlockReason.DAILY_LIMIT))
        database.blockEventDao().insert(BlockEventEntity(packageName = tiktok, timestamp = 1_300L, reason = BlockReason.SCHEDULE))

        val grouped = database.blockEventDao()
            .observeCountsGroupedByPackageInRange(1_000L, 2_000L)
            .first()
            .associate { it.packageName to it.blockedCount }

        assertEquals(2, grouped[insta])
        assertEquals(1, grouped[tiktok])
    }

    @Test
    fun upsertAllDailyUsageSummaryIsIdempotentOnCompositeKey() = runTest {
        val pkg = "com.zhiliaoapp.musically"
        val date = "2026-12-30"
        database.managedAppDao().upsert(ManagedAppEntity(pkg, "TikTok", 45, true, 1_000L))

        database.dailyUsageSummaryDao().upsertAll(
            listOf(DailyUsageSummaryEntity(date = date, packageName = pkg, totalUsageMinutes = 40, blockedAttempts = 2))
        )
        database.dailyUsageSummaryDao().upsertAll(
            listOf(DailyUsageSummaryEntity(date = date, packageName = pkg, totalUsageMinutes = 45, blockedAttempts = 4))
        )

        val summaries = database.dailyUsageSummaryDao().getByDate(date)
        assertEquals(1, summaries.size)
        assertEquals(45, summaries.first().totalUsageMinutes)
        assertEquals(4, summaries.first().blockedAttempts)
    }

    @Test
    fun typeConvertersRoundTripBlockReason() {
        val converter = NodistTypeConverters()
        BlockReason.entries.forEach { reason ->
            val serialized = converter.fromBlockReason(reason)
            assertEquals(reason.name, serialized)
            assertEquals(reason, converter.toBlockReason(serialized))
        }
    }
}
