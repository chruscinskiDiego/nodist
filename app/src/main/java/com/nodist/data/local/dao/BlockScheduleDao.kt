package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nodist.data.local.entity.BlockScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockScheduleDao {

    @Query(
        """
        SELECT * FROM block_schedules
        WHERE package_name = :packageName
        ORDER BY start_minute_of_day ASC, end_minute_of_day ASC
        """
    )
    fun observeByPackage(packageName: String): Flow<List<BlockScheduleEntity>>

    @Query(
        """
        SELECT * FROM block_schedules
        WHERE package_name = :packageName AND is_enabled = 1
        """
    )
    suspend fun getEnabledByPackage(packageName: String): List<BlockScheduleEntity>

    @Upsert
    suspend fun upsert(schedule: BlockScheduleEntity): Long

    @Query("UPDATE block_schedules SET is_enabled = :isEnabled WHERE id = :scheduleId")
    suspend fun setEnabled(scheduleId: Long, isEnabled: Boolean)

    @Query("DELETE FROM block_schedules WHERE id = :scheduleId")
    suspend fun deleteById(scheduleId: Long)
}
