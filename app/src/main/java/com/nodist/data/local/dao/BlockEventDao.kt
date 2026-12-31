package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nodist.data.local.entity.BlockEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockEventDao {

    @Insert
    suspend fun insert(event: BlockEventEntity): Long

    @Query(
        "SELECT COUNT(*) FROM block_events " +
            "WHERE timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    fun observeCountInRange(startEpochMs: Long, endEpochMs: Long): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM block_events " +
            "WHERE package_name = :packageName " +
            "AND timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    suspend fun countForPackageInRange(
        packageName: String,
        startEpochMs: Long,
        endEpochMs: Long
    ): Int

    @Query(
        "SELECT DISTINCT package_name FROM block_events " +
            "WHERE timestamp_epoch_ms >= :startEpochMs AND timestamp_epoch_ms < :endEpochMs"
    )
    suspend fun getDistinctPackagesInRange(startEpochMs: Long, endEpochMs: Long): List<String>
}
