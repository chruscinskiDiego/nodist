package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.nodist.data.local.entity.ManagedAppEntity
import com.nodist.data.local.model.ManagedAppWithSchedules
import kotlinx.coroutines.flow.Flow

@Dao
interface ManagedAppDao {

    @Query("SELECT * FROM managed_apps ORDER BY app_name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ManagedAppEntity>>

    @Query("SELECT * FROM managed_apps WHERE is_active = 1 ORDER BY app_name COLLATE NOCASE ASC")
    fun observeActiveApps(): Flow<List<ManagedAppEntity>>

    @Transaction
    @Query("SELECT * FROM managed_apps WHERE is_active = 1 ORDER BY app_name COLLATE NOCASE ASC")
    fun observeActiveAppsWithSchedules(): Flow<List<ManagedAppWithSchedules>>

    @Query("SELECT * FROM managed_apps WHERE package_name = :packageName LIMIT 1")
    fun observeByPackage(packageName: String): Flow<ManagedAppEntity?>

    @Query("SELECT * FROM managed_apps WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): ManagedAppEntity?

    @Query("SELECT * FROM managed_apps WHERE is_active = 1")
    suspend fun getActiveApps(): List<ManagedAppEntity>

    @Query("SELECT * FROM managed_apps")
    suspend fun getAll(): List<ManagedAppEntity>

    @Upsert
    suspend fun upsert(app: ManagedAppEntity)

    @Query("UPDATE managed_apps SET is_active = :isActive WHERE package_name = :packageName")
    suspend fun setActive(packageName: String, isActive: Boolean)

    @Query("UPDATE managed_apps SET daily_limit_minutes = :limitMinutes WHERE package_name = :packageName")
    suspend fun updateDailyLimit(packageName: String, limitMinutes: Int?)

    @Query("DELETE FROM managed_apps WHERE package_name = :packageName")
    suspend fun deleteByPackage(packageName: String)
}
