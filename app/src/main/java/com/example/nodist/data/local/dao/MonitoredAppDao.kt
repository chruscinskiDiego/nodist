package com.example.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.nodist.data.local.entity.MonitoredAppEntity
import com.example.nodist.data.local.entity.ScheduleRuleEntity
import kotlinx.coroutines.flow.Flow

data class MonitoredAppWithSchedules(
    @Embedded
    val app: MonitoredAppEntity,
    @Relation(
        parentColumn = "package_name",
        entityColumn = "package_name"
    )
    val schedules: List<ScheduleRuleEntity>
)

@Dao
interface MonitoredAppDao {

    @Transaction
    @Query("SELECT * FROM monitored_apps WHERE is_monitoring_enabled = 1 ORDER BY app_name COLLATE NOCASE ASC")
    fun observeEnabledAppsWithSchedules(): Flow<List<MonitoredAppWithSchedules>>

    @Transaction
    @Query("SELECT * FROM monitored_apps ORDER BY app_name COLLATE NOCASE ASC")
    fun observeAllAppsWithSchedules(): Flow<List<MonitoredAppWithSchedules>>

    @Transaction
    @Query("SELECT * FROM monitored_apps WHERE package_name = :packageName LIMIT 1")
    fun observeAppWithSchedules(packageName: String): Flow<MonitoredAppWithSchedules?>

    @Query("SELECT * FROM monitored_apps WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackageName(packageName: String): MonitoredAppEntity?

    @Query("SELECT package_name FROM monitored_apps WHERE is_monitoring_enabled = 1")
    suspend fun getEnabledPackageNames(): List<String>

    @Upsert
    suspend fun upsert(entity: MonitoredAppEntity)

    @Query("UPDATE monitored_apps SET is_monitoring_enabled = :enabled, updated_at_epoch_ms = :updatedAt WHERE package_name = :packageName")
    suspend fun updateMonitoringEnabled(packageName: String, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE monitored_apps SET daily_limit_minutes = :dailyLimitMinutes, updated_at_epoch_ms = :updatedAt WHERE package_name = :packageName")
    suspend fun updateDailyLimit(packageName: String, dailyLimitMinutes: Int?, updatedAt: Long)

    @Query("DELETE FROM monitored_apps WHERE package_name = :packageName")
    suspend fun deleteByPackageName(packageName: String)
}
