package com.nodist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "daily_usage_summary",
    primaryKeys = ["date", "package_name"],
    foreignKeys = [
        ForeignKey(
            entity = ManagedAppEntity::class,
            parentColumns = ["package_name"],
            childColumns = ["package_name"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["package_name"],
            name = "index_daily_usage_summary_package_name"
        )
    ]
)
data class DailyUsageSummaryEntity(
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "total_usage_minutes")
    val totalUsageMinutes: Int,
    @ColumnInfo(name = "blocked_attempts")
    val blockedAttempts: Int
)
