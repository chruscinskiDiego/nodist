package com.example.nodist.data.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface UsageStatsReader {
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

class AndroidUsageStatsReader(
    private val context: Context,
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : UsageStatsReader {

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
            return@withContext packageNames.associateWith { 0 }
        } ?: return@withContext packageNames.associateWith { 0 }

        val foregroundStartByPackage = HashMap<String, Long>()
        val totalMillisByPackage = HashMap<String, Long>()
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg !in packageNames) continue

            val eventTime = event.timeStamp
            when {
                isForegroundEvent(event.eventType) -> {
                    foregroundStartByPackage[pkg] = eventTime
                }

                isBackgroundEvent(event.eventType) -> {
                    val startTime = foregroundStartByPackage.remove(pkg)
                    if (startTime != null && eventTime > windowStartMs) {
                        val clampedStart = maxOf(startTime, windowStartMs)
                        val clampedEnd = minOf(eventTime, windowEndMs)
                        if (clampedEnd > clampedStart) {
                            totalMillisByPackage[pkg] =
                                (totalMillisByPackage[pkg] ?: 0L) + (clampedEnd - clampedStart)
                        }
                    }
                }
            }
        }

        // Close any session still active at windowEndMs
        for ((pkg, startTime) in foregroundStartByPackage) {
            val clampedStart = maxOf(startTime, windowStartMs)
            if (windowEndMs > clampedStart) {
                totalMillisByPackage[pkg] =
                    (totalMillisByPackage[pkg] ?: 0L) + (windowEndMs - clampedStart)
            }
        }

        packageNames.associateWith { pkg ->
            val totalMs = totalMillisByPackage[pkg] ?: 0L
            (totalMs / MILLIS_PER_MINUTE).toInt()
        }
    }

    private fun isForegroundEvent(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
        }
    }

    private fun isBackgroundEvent(eventType: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                eventType == UsageEvents.Event.ACTIVITY_STOPPED
        } else {
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
        }
    }

    companion object {
        private const val PRE_MIDNIGHT_LOOKBACK_MS = 6L * 60L * 60L * 1000L
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
