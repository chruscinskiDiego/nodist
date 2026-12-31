package com.nodist.data.repository

import com.nodist.data.local.dao.BlockScheduleDao
import com.nodist.data.local.dao.ManagedAppDao
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.ManagedAppEntity
import com.nodist.data.local.model.ManagedAppWithSchedules
import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.evaluator.ValidationResult
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.ManagedApp
import com.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MonitoredAppRepository(
    private val managedAppDao: ManagedAppDao,
    private val blockScheduleDao: BlockScheduleDao,
    private val selfPackageName: String
) {

    /**
     * Reactive stream for NodistAccessibilityService in-memory cache (SPEC 03 Section 6.1):
     * includes only active managed apps and filters schedules to isEnabled == true.
     */
    fun observeActiveAppsForProtection(): Flow<List<ManagedApp>> =
        managedAppDao.observeActiveAppsWithSchedules().map { list ->
            list.map { it.toDomain(onlyEnabledSchedules = true) }
        }

    fun observeEnabledApps(): Flow<List<ManagedApp>> =
        managedAppDao.observeActiveAppsWithSchedules().map { list ->
            list.map { it.toDomain(onlyEnabledSchedules = false) }
        }

    fun observeApp(packageName: String): Flow<ManagedApp?> = combine(
        managedAppDao.observeByPackage(packageName),
        blockScheduleDao.observeByPackage(packageName)
    ) { app, schedules ->
        app?.let { entity ->
            ManagedApp(
                packageName = entity.packageName,
                appName = entity.appName,
                isMonitoringEnabled = entity.isActive,
                dailyLimitMinutes = entity.dailyLimitMinutes,
                schedules = schedules.map { it.toDomain() }
            )
        }
    }

    suspend fun getEnabledPackageNames(): List<String> =
        managedAppDao.getActiveApps().map { it.packageName }

    suspend fun setMonitoringEnabled(
        packageName: String,
        appName: String,
        enabled: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        if (RuleValidator.validatePackageName(packageName, selfPackageName) is ValidationResult.Invalid) {
            return
        }

        val existing = managedAppDao.getByPackage(packageName)
        if (existing == null) {
            if (enabled) {
                managedAppDao.upsert(
                    ManagedAppEntity(
                        packageName = packageName,
                        appName = appName,
                        dailyLimitMinutes = null,
                        isActive = true,
                        createdAt = nowEpochMs
                    )
                )
            }
        } else {
            // Non-destructive deactivation preserves rules and history (SPEC 03 Section 5).
            if (!enabled) {
                managedAppDao.setActive(packageName, isActive = false)
            } else {
                managedAppDao.upsert(
                    existing.copy(
                        appName = appName.ifBlank { existing.appName },
                        isActive = true
                    )
                )
            }
        }
    }

    suspend fun setDailyLimit(
        packageName: String,
        dailyLimitMinutes: Int?
    ): ValidationResult {
        val validation = RuleValidator.validateDailyLimit(dailyLimitMinutes)
        if (validation is ValidationResult.Invalid) return validation

        managedAppDao.updateDailyLimit(packageName, dailyLimitMinutes)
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

        blockScheduleDao.upsert(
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

        blockScheduleDao.upsert(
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

    /**
     * Permanent deletion cascading across block_schedules, block_events, and daily_usage_summary.
     */
    suspend fun deleteManagedApp(packageName: String) {
        managedAppDao.deleteByPackage(packageName)
    }

    private fun ManagedAppWithSchedules.toDomain(onlyEnabledSchedules: Boolean): ManagedApp =
        ManagedApp(
            packageName = app.packageName,
            appName = app.appName,
            isMonitoringEnabled = app.isActive,
            dailyLimitMinutes = app.dailyLimitMinutes,
            schedules = schedules
                .let { list -> if (onlyEnabledSchedules) list.filter { it.isEnabled } else list }
                .map { it.toDomain() }
        )

    private fun BlockScheduleEntity.toDomain(): BlockSchedule = BlockSchedule(
        id = id,
        startMinuteOfDay = startMinuteOfDay,
        endMinuteOfDay = endMinuteOfDay,
        daysOfWeek = WeekdayMask(daysOfWeekMask),
        isEnabled = isEnabled
    )
}
