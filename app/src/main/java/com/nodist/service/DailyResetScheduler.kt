package com.nodist.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object DailyResetScheduler {
    const val UNIQUE_WORK_NAME = "nodist_daily_reset_worker"
    private const val TARGET_MINUTE_AFTER_MIDNIGHT = 5

    fun schedule(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val initialDelayMs = computeInitialDelayMillis(now)
        val request = PeriodicWorkRequestBuilder<DailyResetWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.NONE)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    internal fun computeInitialDelayMillis(now: ZonedDateTime): Long {
        var nextRun = now.toLocalDate()
            .atTime(0, TARGET_MINUTE_AFTER_MIDNIGHT)
            .atZone(now.zone)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        return Duration.between(now, nextRun).toMillis().coerceAtLeast(0L)
    }
}
