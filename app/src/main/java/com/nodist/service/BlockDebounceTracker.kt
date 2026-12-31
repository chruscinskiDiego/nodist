package com.nodist.service

import android.os.SystemClock

class BlockDebounceTracker(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS,
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime
) {
    private val lastRecordedByPackage = HashMap<String, Long>()

    @Synchronized
    fun shouldRecord(packageName: String): Boolean {
        val now = nowMillis()
        val previous = lastRecordedByPackage[packageName]
        return if (previous == null || (now - previous) >= windowMillis) {
            lastRecordedByPackage[packageName] = now
            true
        } else {
            false
        }
    }

    @Synchronized
    fun clear() {
        lastRecordedByPackage.clear()
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 5_000L
    }
}
