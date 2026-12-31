package com.nodist.data.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface UsageStatsProvider {
    suspend fun getUsageMinutesForPackage(
        packageName: String,
        startMillis: Long,
        endMillis: Long
    ): Int = getUsageMinutesByPackage(setOf(packageName), startMillis, endMillis)[packageName] ?: 0

    suspend fun getUsageMinutesByPackage(
        packageNames: Set<String>,
        startMillis: Long,
        endMillis: Long
    ): Map<String, Int> = emptyMap()

    suspend fun getTodayUsageMinutes(
        packageName: String,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Int

    suspend fun getTodayUsageMinutesBatch(
        packageNames: Set<String>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): Map<String, Int>

    suspend fun getUsageMinutesForDate(
        packageNames: Set<String>,
        date: LocalDate
    ): Map<String, Int>
}

class AndroidUsageStatsProvider(
    private val context: Context,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : UsageStatsProvider {

    override suspend fun getUsageMinutesForPackage(
        packageName: String,
        startMillis: Long,
        endMillis: Long
    ): Int = getUsageMinutesByPackage(setOf(packageName), startMillis, endMillis)[packageName] ?: 0

    override suspend fun getUsageMinutesByPackage(
        packageNames: Set<String>,
        startMillis: Long,
        endMillis: Long
    ): Map<String, Int> = queryUsageMinutesInWindow(
        packageNames = packageNames,
        windowStartMs = startMillis,
        windowEndMs = endMillis
    )

    override suspend fun getTodayUsageMinutes(
        packageName: String,
        nowEpochMillis: Long
    ): Int = getTodayUsageMinutesBatch(setOf(packageName), nowEpochMillis)[packageName] ?: 0

    override suspend fun getTodayUsageMinutesBatch(
        packageNames: Set<String>,
        nowEpochMillis: Long
    ): Map<String, Int> {
        if (packageNames.isEmpty()) return emptyMap()
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val startOfDayMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return queryUsageMinutesInWindow(
            packageNames = packageNames,
            windowStartMs = startOfDayMs,
            windowEndMs = nowEpochMillis
        )
    }

    override suspend fun getUsageMinutesForDate(
        packageNames: Set<String>,
        date: LocalDate
    ): Map<String, Int> {
        if (packageNames.isEmpty()) return emptyMap()
        val startOfDayMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endOfDayMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return queryUsageMinutesInWindow(
            packageNames = packageNames,
            windowStartMs = startOfDayMs,
            windowEndMs = endOfDayMs
        )
    }

    private suspend fun queryUsageMinutesInWindow(
        packageNames: Set<String>,
        windowStartMs: Long,
        windowEndMs: Long
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        if (packageNames.isEmpty()) return@withContext emptyMap()
        if (windowEndMs <= windowStartMs) {
            return@withContext packageNames.associateWith { 0 }
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@withContext packageNames.associateWith { 0 }

        val queryStartMs = (windowStartMs - PRE_MIDNIGHT_LOOKBACK_MS).coerceAtLeast(0L)
        val usageEvents = try {
            usageStatsManager.queryEvents(queryStartMs, windowEndMs)
        } catch (_: SecurityException) {
            return@withContext emptyMap()
        } ?: return@withContext emptyMap()

        val rawEvents = ArrayList<RawUsageEvent>()
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val mappedType = mapEventType(event.eventType) ?: continue
            val pkg = event.packageName
            if (mappedType != UsageEventType.SCREEN_OFF && (pkg == null || pkg !in packageNames)) {
                continue
            }
            rawEvents.add(
                RawUsageEvent(
                    packageName = pkg,
                    className = event.className,
                    timestampMillis = event.timeStamp,
                    type = mappedType
                )
            )
        }

        UsageSessionCalculator.calculateUsageMinutes(
            events = rawEvents,
            targetPackages = packageNames,
            windowStartMillis = windowStartMs,
            windowEndMillis = windowEndMs,
            closeOpenSessionsAtMillis = windowEndMs
        )
    }

    private fun mapEventType(eventType: Int): UsageEventType? {
        if (eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE ||
            eventType == UsageEvents.Event.DEVICE_SHUTDOWN
        ) {
            return UsageEventType.SCREEN_OFF
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.PAUSED
                UsageEvents.Event.ACTIVITY_STOPPED -> UsageEventType.STOPPED
                else -> null
            }
        } else {
            @Suppress("DEPRECATION")
            when (eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEventType.RESUMED
                UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEventType.PAUSED
                else -> null
            }
        }
    }

    companion object {
        private const val PRE_MIDNIGHT_LOOKBACK_MS = 6L * 60L * 60L * 1000L
    }
}
