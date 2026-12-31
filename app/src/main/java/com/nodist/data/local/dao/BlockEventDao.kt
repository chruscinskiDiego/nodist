package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.nodist.data.local.entity.BlockEventEntity
import com.nodist.data.local.model.PackageBlockCount
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockEventDao {

    @Insert
    suspend fun insert(event: BlockEventEntity): Long

    @Query(
        """
        SELECT COUNT(*) FROM block_events
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        """
    )
    fun observeCountInRange(startMillis: Long, endMillis: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM block_events
        WHERE package_name = :packageName
          AND timestamp >= :startMillis AND timestamp < :endMillis
        """
    )
    fun observeCountByPackageInRange(
        packageName: String,
        startMillis: Long,
        endMillis: Long
    ): Flow<Int>

    @Query(
        """
        SELECT package_name, COUNT(*) AS blocked_count
        FROM block_events
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        GROUP BY package_name
        """
    )
    fun observeCountsGroupedByPackageInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<PackageBlockCount>>

    @Query(
        """
        SELECT DISTINCT package_name FROM block_events
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        """
    )
    suspend fun getPackagesWithEventsInRange(startMillis: Long, endMillis: Long): List<String>

    @Query(
        """
        SELECT COUNT(*) FROM block_events
        WHERE package_name = :packageName
          AND timestamp >= :startMillis AND timestamp < :endMillis
        """
    )
    suspend fun getCountByPackageInRange(
        packageName: String,
        startMillis: Long,
        endMillis: Long
    ): Int

    @Query("DELETE FROM block_events WHERE timestamp < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long): Int
}
