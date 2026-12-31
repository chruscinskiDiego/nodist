package com.nodist.data.repository

import com.nodist.data.local.dao.BlockScheduleDao
import com.nodist.data.local.dao.MonitoredAppDao
import com.nodist.data.local.dao.MonitoredAppWithSchedules
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.MonitoredAppEntity
import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.evaluator.ValidationResult
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.ManagedApp
import com.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MonitoredAppRepository(
    private val monitoredAppDao: MonitoredAppDao,
    private val blockScheduleDao: BlockScheduleDao,
    private val selfPackageName: String
) {

    fun observeEnabledApps(): Flow<List<ManagedApp>> =
        monitoredAppDao.observeEnabledAppsWithSchedules().map { list ->
            list.map { it.toDomain() }
        }

    fun observeAllApps(): Flow<List<ManagedApp>> =
        monitoredAppDao.observeAllAppsWithSchedules().map { list ->
            list.map { it.toDomain() }
        }

    fun observeApp(packageName: String): Flow<ManagedApp?> =
        monitoredAppDao.observeAppWithSchedules(packageName).map { it?.toDomain() }

    suspend fun getEnabledPackageNames(): List<String> =
        monitoredAppDao.getEnabledPackageNames()

    suspend fun setMonitoringEnabled(
        packageName: String,
        appName: String,
        enabled: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        if (packageName.isBlank() || packageName == selfPackageName) return

        val existing = monitoredAppDao.getByPackageName(packageName)
        if (existing == null) {
            if (enabled) {
                monitoredAppDao.upsert(
                    MonitoredAppEntity(
                        packageName = packageName,
                        appName = appName,
                        isMonitoringEnabled = true,
                        dailyLimitMinutes = null,
                        createdAtEpochMs = nowEpochMs,
                        updatedAtEpochMs = nowEpochMs
                    )
                )
            }
        } else {
            monitoredAppDao.upsert(
                existing.copy(
                    appName = appName.ifBlank { existing.appName },
                    isMonitoringEnabled = enabled,
                    updatedAtEpochMs = nowEpochMs
                )
            )
        }
    }

    suspend fun setDailyLimit(
        packageName: String,
        dailyLimitMinutes: Int?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ValidationResult {
        val validation = RuleValidator.validateDailyLimit(dailyLimitMinutes)
        if (validation is ValidationResult.Invalid) return validation

        monitoredAppDao.updateDailyLimit(packageName, dailyLimitMinutes, nowEpochMs)
        return ValidationResult.Valid
    }

    suspend fun addSchedule(
        packageName: String,
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        daysOfWeek: WeekdayMask,
        isEnabled: Boolean = true
    ): ValidationResult {
        val validation = RuleValidator.validateSchedule(startMinuteOfDay, endMinuteOfDay, daysOfWeek)
        if (validation is ValidationResult.Invalid) return validation

        blockScheduleDao.insert(
            BlockScheduleEntity(
                packageName = packageName,
                startMinuteOfDay = startMinuteOfDay,
                endMinuteOfDay = endMinuteOfDay,
                daysOfWeekMask = daysOfWeek.bits,
                isEnabled = isEnabled
            )
        )
        return ValidationResult.Valid
    }

    suspend fun updateSchedule(
        packageName: String,
        schedule: BlockSchedule
    ): ValidationResult {
        val validation = RuleValidator.validateSchedule(
            schedule.startMinuteOfDay,
            schedule.endMinuteOfDay,
            schedule.daysOfWeek
        )
        if (validation is ValidationResult.Invalid) return validation

        blockScheduleDao.update(
            BlockScheduleEntity(
                id = schedule.id,
                packageName = packageName,
                startMinuteOfDay = schedule.startMinuteOfDay,
                endMinuteOfDay = schedule.endMinuteOfDay,
                daysOfWeekMask = schedule.daysOfWeek.bits,
                isEnabled = schedule.isEnabled
            )
        )
        return ValidationResult.Valid
    }

    suspend fun setScheduleEnabled(scheduleId: Long, enabled: Boolean) {
        blockScheduleDao.setEnabled(scheduleId, enabled)
    }

    suspend fun deleteSchedule(scheduleId: Long) {
        blockScheduleDao.deleteById(scheduleId)
    }

    private fun MonitoredAppWithSchedules.toDomain(): ManagedApp = ManagedApp(
        packageName = app.packageName,
        appName = app.appName,
        isMonitoringEnabled = app.isMonitoringEnabled,
        dailyLimitMinutes = app.dailyLimitMinutes,
        schedules = schedules.map { entity ->
            BlockSchedule(
                id = entity.id,
                startMinuteOfDay = entity.startMinuteOfDay,
                endMinuteOfDay = entity.endMinuteOfDay,
                daysOfWeek = WeekdayMask(entity.daysOfWeekMask),
                isEnabled = entity.isEnabled
            )
        }
    )
}
