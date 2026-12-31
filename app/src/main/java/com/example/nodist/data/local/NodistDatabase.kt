package com.example.nodist.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.nodist.data.local.dao.BlockedAttemptDao
import com.example.nodist.data.local.dao.DailyUsageSummaryDao
import com.example.nodist.data.local.dao.MonitoredAppDao
import com.example.nodist.data.local.dao.ScheduleRuleDao
import com.example.nodist.data.local.entity.BlockedAttemptEntity
import com.example.nodist.data.local.entity.DailyUsageSummaryEntity
import com.example.nodist.data.local.entity.MonitoredAppEntity
import com.example.nodist.data.local.entity.ScheduleRuleEntity

@Database(
    entities = [
        MonitoredAppEntity::class,
        ScheduleRuleEntity::class,
        BlockedAttemptEntity::class,
        DailyUsageSummaryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NodistDatabase : RoomDatabase() {
    abstract fun monitoredAppDao(): MonitoredAppDao
    abstract fun scheduleRuleDao(): ScheduleRuleDao
    abstract fun blockedAttemptDao(): BlockedAttemptDao
    abstract fun dailyUsageSummaryDao(): DailyUsageSummaryDao

    companion object {
        private const val DATABASE_NAME = "nodist.db"

        fun create(context: Context): NodistDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NodistDatabase::class.java,
                DATABASE_NAME
            ).build()
        }
    }
}
