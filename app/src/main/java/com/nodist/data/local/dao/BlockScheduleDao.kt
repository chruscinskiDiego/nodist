package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nodist.data.local.entity.BlockScheduleEntity

@Dao
interface BlockScheduleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: BlockScheduleEntity): Long

    @Update
    suspend fun update(schedule: BlockScheduleEntity)

    @Query("UPDATE block_schedules SET is_enabled = :enabled WHERE id = :scheduleId")
    suspend fun setEnabled(scheduleId: Long, enabled: Boolean)

    @Query("DELETE FROM block_schedules WHERE id = :scheduleId")
    suspend fun deleteById(scheduleId: Long)

    @Query("SELECT * FROM block_schedules WHERE package_name = :packageName ORDER BY start_minute_of_day ASC")
    suspend fun getForPackage(packageName: String): List<BlockScheduleEntity>
}
