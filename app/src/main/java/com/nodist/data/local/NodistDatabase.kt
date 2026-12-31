package com.nodist.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nodist.data.local.converter.NodistTypeConverters
import com.nodist.data.local.dao.BlockEventDao
import com.nodist.data.local.dao.BlockScheduleDao
import com.nodist.data.local.dao.DailyUsageSummaryDao
import com.nodist.data.local.dao.ManagedAppDao
import com.nodist.data.local.entity.BlockEventEntity
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.DailyUsageSummaryEntity
import com.nodist.data.local.entity.ManagedAppEntity

@Database(
    entities = [
        ManagedAppEntity::class,
        BlockScheduleEntity::class,
        BlockEventEntity::class,
        DailyUsageSummaryEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(NodistTypeConverters::class)
abstract class NodistDatabase : RoomDatabase() {
    abstract fun managedAppDao(): ManagedAppDao
    abstract fun blockScheduleDao(): BlockScheduleDao
    abstract fun blockEventDao(): BlockEventDao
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
