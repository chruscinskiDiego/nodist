package com.example.nodist.domain

import java.util.concurrent.ConcurrentHashMap

class BlockAttemptDebouncer(
    private val windowMillis: Long = DEFAULT_WINDOW_MILLIS
) {
    private val lastRecordedByPackage = ConcurrentHashMap<String, Long>()

    fun shouldRecord(packageName: String, nowEpochMillis: Long): Boolean {
        var recorded = false
        lastRecordedByPackage.compute(packageName) { _, previous ->
            if (previous == null || (nowEpochMillis - previous) >= windowMillis) {
                recorded = true
                nowEpochMillis
            } else {
                recorded = false
                previous
            }
        }
        return recorded
    }

    fun clear() {
        lastRecordedByPackage.clear()
    }

    companion object {
        const val DEFAULT_WINDOW_MILLIS = 5_000L
    }
}
