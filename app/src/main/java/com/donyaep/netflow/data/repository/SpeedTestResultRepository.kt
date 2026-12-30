package com.donyaep.netflow.data.repository

import com.donyaep.netflow.data.local.SpeedTestResultDao
import com.donyaep.netflow.data.local.toEntity
import com.donyaep.netflow.data.local.toExternalModel
import com.donyaep.netflow.data.model.SpeedTestResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

interface SpeedTestResultRepository {
    /** Del más reciente al más antiguo; `null` solo antes de la primera lectura. */
    val results: StateFlow<List<SpeedTestResult>?>
    suspend fun save(result: SpeedTestResult)
}

class DefaultSpeedTestResultRepository(
    private val dao: SpeedTestResultDao,
) : SpeedTestResultRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val results: StateFlow<List<SpeedTestResult>?> =
        dao.observeAll()
            .map { entities -> entities.map { it.toExternalModel() } }
            .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    override suspend fun save(result: SpeedTestResult) = dao.insert(result.toEntity())
}
