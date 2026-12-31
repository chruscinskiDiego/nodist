package com.nodist.data.system

enum class UsageEventType {
    RESUMED,
    PAUSED,
    STOPPED,
    SCREEN_OFF
}

data class RawUsageEvent(
    val packageName: String?,
    val className: String?,
    val timestampMillis: Long,
    val type: UsageEventType
)

/**
 * Pure Kotlin usage session pairing algorithm (zero android.* imports) for JVM unit testing.
 */
object UsageSessionCalculator {

    private const val MILLIS_PER_MINUTE = 60_000L

    private data class OpenSession(
        val sessionStartMillis: Long,
        val currentClassName: String?
    )

    fun calculateUsageMinutes(
        events: Iterable<RawUsageEvent>,
        targetPackages: Set<String>,
        windowStartMillis: Long,
        windowEndMillis: Long,
        closeOpenSessionsAtMillis: Long? = windowEndMillis
    ): Map<String, Int> {
        if (targetPackages.isEmpty()) return emptyMap()
        if (windowEndMillis <= windowStartMillis) {
            return targetPackages.associateWith { 0 }
        }

        val openSessions = HashMap<String, OpenSession>()
        val totalMillisByPackage = HashMap<String, Long>()

        for (event in events) {
            when (event.type) {
                UsageEventType.RESUMED -> {
                    val pkg = event.packageName ?: continue
                    if (pkg !in targetPackages) continue
                    val existing = openSessions[pkg]
                    if (existing == null) {
                        openSessions[pkg] = OpenSession(
                            sessionStartMillis = event.timestampMillis,
                            currentClassName = event.className
                        )
                    } else {
                        // Internal Activity transition within the same app: preserve session start.
                        openSessions[pkg] = existing.copy(currentClassName = event.className)
                    }
                }

                UsageEventType.PAUSED,
                UsageEventType.STOPPED -> {
                    val pkg = event.packageName ?: continue
                    if (pkg !in targetPackages) continue
                    val existing = openSessions[pkg] ?: continue
                    val matchesCurrentClass =
                        event.className == null ||
                            existing.currentClassName == null ||
                            event.className == existing.currentClassName
                    if (matchesCurrentClass) {
                        openSessions.remove(pkg)
                        accumulateClamped(
                            totals = totalMillisByPackage,
                            pkg = pkg,
                            rawStartMs = existing.sessionStartMillis,
                            rawEndMs = event.timestampMillis,
                            windowStartMs = windowStartMillis,
                            windowEndMs = windowEndMillis
                        )
                    }
                }

                UsageEventType.SCREEN_OFF -> {
                    for ((pkg, session) in openSessions) {
                        accumulateClamped(
                            totals = totalMillisByPackage,
                            pkg = pkg,
                            rawStartMs = session.sessionStartMillis,
                            rawEndMs = event.timestampMillis,
                            windowStartMs = windowStartMillis,
                            windowEndMs = windowEndMillis
                        )
                    }
                    openSessions.clear()
                }
            }
        }

        if (closeOpenSessionsAtMillis != null) {
            val closeAt = minOf(closeOpenSessionsAtMillis, windowEndMillis)
            for ((pkg, session) in openSessions) {
                accumulateClamped(
                    totals = totalMillisByPackage,
                    pkg = pkg,
                    rawStartMs = session.sessionStartMillis,
                    rawEndMs = closeAt,
                    windowStartMs = windowStartMillis,
                    windowEndMs = windowEndMillis
                )
            }
        }

        return targetPackages.associateWith { pkg ->
            val totalMs = totalMillisByPackage[pkg] ?: 0L
            (totalMs / MILLIS_PER_MINUTE).toInt()
        }
    }

    private fun accumulateClamped(
        totals: MutableMap<String, Long>,
        pkg: String,
        rawStartMs: Long,
        rawEndMs: Long,
        windowStartMs: Long,
        windowEndMs: Long
    ) {
        if (rawEndMs <= rawStartMs) return
        val clampedStart = maxOf(rawStartMs, windowStartMs)
        val clampedEnd = minOf(rawEndMs, windowEndMs)
        if (clampedEnd > clampedStart) {
            totals[pkg] = (totals[pkg] ?: 0L) + (clampedEnd - clampedStart)
        }
    }
}
