package com.example.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.nodist.data.local.entity.ScheduleRuleEntity

@Dao
interface ScheduleRuleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ScheduleRuleEntity): Long

    @Update
    suspend fun update(rule: ScheduleRuleEntity)

    @Query("UPDATE schedule_rules SET is_enabled = :enabled WHERE id = :ruleId")
    suspend fun setEnabled(ruleId: Long, enabled: Boolean)

    @Query("DELETE FROM schedule_rules WHERE id = :ruleId")
    suspend fun deleteById(ruleId: Long)

    @Query("SELECT * FROM schedule_rules WHERE package_name = :packageName ORDER BY start_minute_of_day ASC")
    suspend fun getForPackage(packageName: String): List<ScheduleRuleEntity>
}
