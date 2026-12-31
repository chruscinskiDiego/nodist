package com.nodist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "block_schedules",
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
            value = ["package_name", "is_enabled"],
            name = "index_block_schedules_package_name_is_enabled"
        )
    ]
)
data class BlockScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "start_minute_of_day")
    val startMinuteOfDay: Int,
    @ColumnInfo(name = "end_minute_of_day")
    val endMinuteOfDay: Int,
    @ColumnInfo(name = "days_of_week_mask")
    val daysOfWeekMask: Int,
    @ColumnInfo(name = "is_enabled", defaultValue = "1")
    val isEnabled: Boolean = true
)
