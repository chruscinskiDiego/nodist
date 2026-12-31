package com.nodist.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nodist.domain.model.BlockReason

@Entity(
    tableName = "block_events",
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
            value = ["package_name", "timestamp"],
            name = "index_block_events_package_name_timestamp"
        ),
        Index(
            value = ["timestamp"],
            name = "index_block_events_timestamp"
        )
    ]
)
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long,
    @ColumnInfo(name = "reason")
    val reason: BlockReason
)
