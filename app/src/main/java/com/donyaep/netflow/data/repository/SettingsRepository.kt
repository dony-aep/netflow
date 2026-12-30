package com.donyaep.netflow.data.repository

import com.donyaep.netflow.data.local.SettingsLocalDataSource
import com.donyaep.netflow.data.model.AppSettings
import com.donyaep.netflow.data.model.DataLimitUnit
import com.donyaep.netflow.data.model.SpeedUnit
import com.donyaep.netflow.data.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

interface SettingsRepository {
    /** Ajustes ya en memoria; `null` solo antes de la primera lectura. */
    val settings: StateFlow<AppSettings?>
    fun observeSettings(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun updateSpeedUnit(speedUnit: SpeedUnit)
    suspend fun updateHideOnLockscreen(hideOnLockscreen: Boolean)
    suspend fun updateRestoreMonitoringAfterBoot(restoreAfterBoot: Boolean)
    suspend fun updateDataLimitEnabled(enabled: Boolean)
    suspend fun updateDataLimitValue(dataLimitValue: Double)
    suspend fun updateDataLimitUnit(dataLimitUnit: DataLimitUnit)
    suspend fun updateBillingCycleDay(day: Int)
    suspend fun updateSpeedTestConsent(consent: Boolean)
}

class DefaultSettingsRepository(
    private val localDataSource: SettingsLocalDataSource,
) : SettingsRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // El tema elegido se publica antes de guardarlo: esperar a la escritura en disco retrasaba
    // el cambio en pantalla.
    private val chosenTheme = MutableStateFlow<ThemeMode?>(null)

    override val settings: StateFlow<AppSettings?> =
        combine(localDataSource.settings, chosenTheme) { stored, chosen ->
            if (chosen == null) stored else stored.copy(themeMode = chosen)
        }.stateIn(scope, SharingStarted.Eagerly, null)

    override fun observeSettings(): Flow<AppSettings> = localDataSource.settings

    override suspend fun getSettings(): AppSettings = localDataSource.getSettings()

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        chosenTheme.value = themeMode
        localDataSource.updateThemeMode(themeMode)
    }

    override suspend fun updateSpeedUnit(speedUnit: SpeedUnit) {
        localDataSource.updateSpeedUnit(speedUnit)
    }

    override suspend fun updateHideOnLockscreen(hideOnLockscreen: Boolean) {
        localDataSource.updateHideOnLockscreen(hideOnLockscreen)
    }

    override suspend fun updateRestoreMonitoringAfterBoot(restoreAfterBoot: Boolean) {
        localDataSource.updateRestoreMonitoringAfterBoot(restoreAfterBoot)
    }

    override suspend fun updateDataLimitEnabled(enabled: Boolean) {
        localDataSource.updateDataLimitEnabled(enabled)
    }

    override suspend fun updateDataLimitValue(dataLimitValue: Double) {
        localDataSource.updateDataLimitValue(dataLimitValue)
    }

    override suspend fun updateDataLimitUnit(dataLimitUnit: DataLimitUnit) {
        localDataSource.updateDataLimitUnit(dataLimitUnit)
    }

    override suspend fun updateBillingCycleDay(day: Int) {
        localDataSource.updateBillingCycleDay(day)
    }

    override suspend fun updateSpeedTestConsent(consent: Boolean) {
        localDataSource.updateSpeedTestConsent(consent)
    }
}