package com.nodist.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.ManagedAppEntity

data class ManagedAppWithSchedules(
    @Embedded
    val app: ManagedAppEntity,
    @Relation(
        parentColumn = "package_name",
        entityColumn = "package_name"
    )
    val schedules: List<BlockScheduleEntity>
)
