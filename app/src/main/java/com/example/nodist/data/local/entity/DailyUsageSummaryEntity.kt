package com.example.nodist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "daily_usage_summaries",
    primaryKeys = ["date_iso", "package_name"]
)
data class DailyUsageSummaryEntity(
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "total_usage_minutes")
    val totalUsageMinutes: Int,
    @ColumnInfo(name = "blocked_attempts_count")
    val blockedAttemptsCount: Int
)
