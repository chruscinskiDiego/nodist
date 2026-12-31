package com.example.nodist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "blocked_attempts",
    indices = [
        Index(value = ["timestamp_epoch_ms"]),
        Index(value = ["package_name", "timestamp_epoch_ms"])
    ]
)
data class BlockedAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "timestamp_epoch_ms")
    val timestampEpochMs: Long,
    @ColumnInfo(name = "reason")
    val reason: String
)
