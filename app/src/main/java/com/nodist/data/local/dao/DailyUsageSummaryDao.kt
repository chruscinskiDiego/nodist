package com.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyUsageSummaryDao {

    @Upsert
    suspend fun upsert(summary: DailyUsageSummaryEntity)

    @Upsert
    suspend fun upsertAll(summaries: List<DailyUsageSummaryEntity>)

    @Query(
        """
        SELECT * FROM daily_usage_summary
        WHERE date >= :startDate AND date <= :endDate
        ORDER BY date ASC, package_name ASC
        """
    )
    fun observeByDateRange(
        startDate: String,
        endDate: String
    ): Flow<List<DailyUsageSummaryEntity>>

    @Query(
        """
        SELECT * FROM daily_usage_summary
        WHERE package_name = :packageName
          AND date >= :startDate AND date <= :endDate
        ORDER BY date ASC
        """
    )
    fun observeByPackageInRange(
        packageName: String,
        startDate: String,
        endDate: String
    ): Flow<List<DailyUsageSummaryEntity>>

    @Query("SELECT * FROM daily_usage_summary WHERE date = :date ORDER BY package_name ASC")
    suspend fun getByDate(date: String): List<DailyUsageSummaryEntity>
}
