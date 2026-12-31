package com.example.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.nodist.data.local.entity.BlockedAttemptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedAttemptDao {

    @Insert
    suspend fun insert(attempt: BlockedAttemptEntity): Long

    @Query(
        "SELECT COUNT(*) FROM blocked_attempts " +
            "WHERE timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    fun observeCountInRange(startEpochMs: Long, endEpochMs: Long): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM blocked_attempts " +
            "WHERE package_name = :packageName " +
            "AND timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    suspend fun countForPackageInRange(
        packageName: String,
        startEpochMs: Long,
        endEpochMs: Long
    ): Int

    @Query(
        "SELECT DISTINCT package_name FROM blocked_attempts " +
            "WHERE timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    suspend fun getDistinctPackagesInRange(startEpochMs: Long, endEpochMs: Long): List<String>
}
