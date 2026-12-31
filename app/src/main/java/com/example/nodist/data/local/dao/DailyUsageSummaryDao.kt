package com.example.nodist.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.nodist.data.local.entity.DailyUsageSummaryEntity

@Dao
interface DailyUsageSummaryDao {

    @Upsert
    suspend fun upsertAll(summaries: List<DailyUsageSummaryEntity>)

    @Upsert
    suspend fun upsert(summary: DailyUsageSummaryEntity)

    @Query("SELECT * FROM daily_usage_summaries WHERE date_iso = :dateIso ORDER BY package_name ASC")
    suspend fun getForDate(dateIso: String): List<DailyUsageSummaryEntity>

    @Query("SELECT * FROM daily_usage_summaries WHERE date_iso = :dateIso AND package_name = :packageName LIMIT 1")
    suspend fun getForDateAndPackage(dateIso: String, packageName: String): DailyUsageSummaryEntity?
}
