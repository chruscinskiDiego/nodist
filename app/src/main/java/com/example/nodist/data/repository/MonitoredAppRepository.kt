package com.example.nodist.data.repository

import com.example.nodist.data.local.dao.MonitoredAppDao
import com.example.nodist.data.local.dao.MonitoredAppWithSchedules
import com.example.nodist.data.local.dao.ScheduleRuleDao
import com.example.nodist.data.local.entity.MonitoredAppEntity
import com.example.nodist.data.local.entity.ScheduleRuleEntity
import com.example.nodist.domain.RuleValidator
import com.example.nodist.domain.ValidationResult
import com.example.nodist.domain.model.MonitoredAppRules
import com.example.nodist.domain.model.ScheduleRule
import com.example.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MonitoredAppRepository(
    private val monitoredAppDao: MonitoredAppDao,
    private val scheduleRuleDao: ScheduleRuleDao,
    private val selfPackageName: String
) {

    fun observeEnabledAppsWithRules(): Flow<List<MonitoredAppRules>> =
        monitoredAppDao.observeEnabledAppsWithSchedules().map { list ->
            list.map { it.toDomain() }
        }

    fun observeAllAppsWithRules(): Flow<List<MonitoredAppRules>> =
        monitoredAppDao.observeAllAppsWithSchedules().map { list ->
            list.map { it.toDomain() }
        }

    fun observeAppRules(packageName: String): Flow<MonitoredAppRules?> =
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

        scheduleRuleDao.insert(
            ScheduleRuleEntity(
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
        rule: ScheduleRule
    ): ValidationResult {
        val validation = RuleValidator.validateSchedule(
            rule.startMinuteOfDay,
            rule.endMinuteOfDay,
            rule.daysOfWeek
        )
        if (validation is ValidationResult.Invalid) return validation

        scheduleRuleDao.update(
            ScheduleRuleEntity(
                id = rule.id,
                packageName = packageName,
                startMinuteOfDay = rule.startMinuteOfDay,
                endMinuteOfDay = rule.endMinuteOfDay,
                daysOfWeekMask = rule.daysOfWeek.bits,
                isEnabled = rule.isEnabled
            )
        )
        return ValidationResult.Valid
    }

    suspend fun setScheduleEnabled(ruleId: Long, enabled: Boolean) {
        scheduleRuleDao.setEnabled(ruleId, enabled)
    }

    suspend fun deleteSchedule(ruleId: Long) {
        scheduleRuleDao.deleteById(ruleId)
    }

    private fun MonitoredAppWithSchedules.toDomain(): MonitoredAppRules = MonitoredAppRules(
        packageName = app.packageName,
        appName = app.appName,
        isMonitoringEnabled = app.isMonitoringEnabled,
        dailyLimitMinutes = app.dailyLimitMinutes,
        schedules = schedules.map { entity ->
            ScheduleRule(
                id = entity.id,
                startMinuteOfDay = entity.startMinuteOfDay,
                endMinuteOfDay = entity.endMinuteOfDay,
                daysOfWeek = WeekdayMask(entity.daysOfWeekMask),
                isEnabled = entity.isEnabled
            )
        }
    )
}
