package com.nodist.ui.rules

import com.nodist.data.local.dao.BlockScheduleDao
import com.nodist.data.local.dao.ManagedAppDao
import com.nodist.data.local.entity.BlockScheduleEntity
import com.nodist.data.local.entity.ManagedAppEntity
import com.nodist.data.local.model.ManagedAppWithSchedules
import com.nodist.data.repository.MonitoredAppRepository
import com.nodist.data.system.InstalledAppInfo
import com.nodist.data.system.InstalledAppsProvider
import com.nodist.data.system.UsageStatsProvider
import com.nodist.domain.model.WeekdayMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AppRulesViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var appDao: FakeManagedAppDao
    private lateinit var scheduleDao: FakeBlockScheduleDao
    private lateinit var repository: MonitoredAppRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appDao = FakeManagedAppDao(
            initial = listOf(
                ManagedAppEntity(
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    dailyLimitMinutes = 45,
                    isActive = true,
                    createdAt = 1_000L
                )
            )
        )
        scheduleDao = FakeBlockScheduleDao()
        repository = MonitoredAppRepository(
            managedAppDao = appDao,
            blockScheduleDao = scheduleDao,
            selfPackageName = "com.nodist"
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun draftDailyLimitTracksUnsavedChanges_preservesDraftWhenEditingSchedules_andWarnsImmediateBlock() =
        runTest {
            val viewModel = createViewModel(usedMinutesToday = 35)

            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(45, viewModel.uiState.value.persistedDailyLimitMinutes)
            assertEquals(45, viewModel.uiState.value.draftDailyLimitMinutes)
            assertFalse(viewModel.uiState.value.hasUnsavedLimitChanges)
            assertFalse(viewModel.uiState.value.willBlockImmediatelyOnSave)

            // Reduce draft limit below today's usage -> unsaved + immediate block warning
            viewModel.onDraftDailyLimitChanged(30)
            assertTrue(viewModel.uiState.value.hasUnsavedLimitChanges)
            assertTrue(viewModel.uiState.value.willBlockImmediatelyOnSave)

            // Add a schedule while draft limit is unsaved -> draft limit must NOT be overwritten
            viewModel.onOpenNewSchedule()
            viewModel.onEditorStartMinuteChanged(1320) // 22:00
            viewModel.onEditorEndMinuteChanged(420) // 07:00
            assertTrue(viewModel.uiState.value.editorState.crossesMidnight)
            viewModel.onEditorSetDaysMask(WeekdayMask.ALL_DAYS)
            viewModel.onSaveSchedule()

            assertEquals(1, viewModel.uiState.value.schedules.size)
            assertEquals(30, viewModel.uiState.value.draftDailyLimitMinutes)
            assertTrue(viewModel.uiState.value.hasUnsavedLimitChanges)

            // Save draft limit -> persisted updates and unsaved flag clears
            viewModel.onSaveDailyLimit()
            assertEquals(30, viewModel.uiState.value.persistedDailyLimitMinutes)
            assertFalse(viewModel.uiState.value.hasUnsavedLimitChanges)
        }

    @Test
    fun scheduleValidationBlocksSameStartEndAndEmptyDaysMask() = runTest {
        val viewModel = createViewModel(usedMinutesToday = 10)

        viewModel.onOpenNewSchedule()
        viewModel.onEditorStartMinuteChanged(600)
        viewModel.onEditorEndMinuteChanged(600)
        assertEquals(
            ScheduleValidationError.SAME_START_AND_END,
            viewModel.uiState.value.editorState.inlineError
        )
        assertFalse(viewModel.uiState.value.editorState.canSave)
        viewModel.onSaveSchedule()
        assertTrue(viewModel.uiState.value.editorState.isOpen)
        assertTrue(viewModel.uiState.value.schedules.isEmpty())

        viewModel.onEditorEndMinuteChanged(720)
        viewModel.onEditorSetDaysMask(0)
        assertEquals(
            ScheduleValidationError.NO_DAYS_SELECTED,
            viewModel.uiState.value.editorState.inlineError
        )
        assertFalse(viewModel.uiState.value.editorState.canSave)
        viewModel.onSaveSchedule()
        assertTrue(viewModel.uiState.value.editorState.isOpen)
        assertTrue(viewModel.uiState.value.schedules.isEmpty())
    }

    @Test
    fun deactivatePreservesEntity_whileDeleteRemovesManagedAppAndCallsCallback() = runTest {
        val viewModel = createViewModel(usedMinutesToday = 0)
        var callbackCount = 0

        viewModel.onDeactivateMonitoring { callbackCount++ }
        assertEquals(1, callbackCount)
        assertEquals(false, appDao.getByPackage("com.instagram.android")?.isActive)

        viewModel.onDeleteAppAndHistory { callbackCount++ }
        assertEquals(2, callbackCount)
        assertNull(appDao.getByPackage("com.instagram.android"))
    }

    private fun createViewModel(usedMinutesToday: Int): AppRulesViewModel = AppRulesViewModel(
        packageName = "com.instagram.android",
        monitoredAppRepository = repository,
        usageStatsProvider = object : UsageStatsProvider {
            override suspend fun getTodayUsageMinutes(packageName: String, nowEpochMillis: Long) =
                usedMinutesToday

            override suspend fun getTodayUsageMinutesBatch(
                packageNames: Set<String>,
                nowEpochMillis: Long
            ) = packageNames.associateWith { usedMinutesToday }

            override suspend fun getUsageMinutesForDate(
                packageNames: Set<String>,
                date: LocalDate
            ) = packageNames.associateWith { usedMinutesToday }
        },
        installedAppsProvider = object : InstalledAppsProvider {
            override suspend fun getLaunchableApps(): List<InstalledAppInfo> = emptyList()
            override fun isAppInstalled(packageName: String): Boolean = true
        }
    )

    private class FakeManagedAppDao(initial: List<ManagedAppEntity>) : ManagedAppDao {
        private val apps = MutableStateFlow(initial.associateBy { it.packageName })

        override fun observeAll(): Flow<List<ManagedAppEntity>> =
            apps.map { it.values.sortedBy { app -> app.appName.lowercase() } }

        override fun observeActiveApps(): Flow<List<ManagedAppEntity>> =
            apps.map { it.values.filter { app -> app.isActive } }

        override fun observeActiveAppsWithSchedules(): Flow<List<ManagedAppWithSchedules>> =
            apps.map { map ->
                map.values.filter { it.isActive }.map { ManagedAppWithSchedules(it, emptyList()) }
            }

        override fun observeByPackage(packageName: String): Flow<ManagedAppEntity?> =
            apps.map { it[packageName] }

        override suspend fun getByPackage(packageName: String): ManagedAppEntity? =
            apps.value[packageName]

        override suspend fun getActiveApps(): List<ManagedAppEntity> =
            apps.value.values.filter { it.isActive }

        override suspend fun getAll(): List<ManagedAppEntity> = apps.value.values.toList()

        override suspend fun upsert(app: ManagedAppEntity) {
            apps.value = apps.value + (app.packageName to app)
        }

        override suspend fun setActive(packageName: String, isActive: Boolean) {
            val current = apps.value[packageName] ?: return
            apps.value = apps.value + (packageName to current.copy(isActive = isActive))
        }

        override suspend fun updateDailyLimit(packageName: String, limitMinutes: Int?) {
            val current = apps.value[packageName] ?: return
            apps.value = apps.value + (packageName to current.copy(dailyLimitMinutes = limitMinutes))
        }

        override suspend fun deleteByPackage(packageName: String) {
            apps.value = apps.value - packageName
        }
    }

    private class FakeBlockScheduleDao : BlockScheduleDao {
        private var nextId = 1L
        private val schedules = MutableStateFlow<List<BlockScheduleEntity>>(emptyList())

        override fun observeByPackage(packageName: String): Flow<List<BlockScheduleEntity>> =
            schedules.map { list ->
                list.filter { it.packageName == packageName }
                    .sortedWith(compareBy({ it.startMinuteOfDay }, { it.endMinuteOfDay }))
            }

        override suspend fun getEnabledByPackage(packageName: String): List<BlockScheduleEntity> =
            schedules.value.filter { it.packageName == packageName && it.isEnabled }

        override suspend fun upsert(schedule: BlockScheduleEntity): Long {
            val id = if (schedule.id == 0L) nextId++ else schedule.id
            val stored = schedule.copy(id = id)
            schedules.value = schedules.value.filterNot { it.id == id } + stored
            return id
        }

        override suspend fun setEnabled(scheduleId: Long, isEnabled: Boolean) {
            schedules.value = schedules.value.map {
                if (it.id == scheduleId) it.copy(isEnabled = isEnabled) else it
            }
        }

        override suspend fun deleteById(scheduleId: Long) {
            schedules.value = schedules.value.filterNot { it.id == scheduleId }
        }
    }
}
