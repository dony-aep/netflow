package com.donyaep.netflow.ui.screens.speedtest

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.donyaep.netflow.NetFlowApplication
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.core.monitoring.toNetworkType
import com.donyaep.netflow.core.speedtest.NoServerAvailableException
import com.donyaep.netflow.core.speedtest.SpeedTestPhase
import com.donyaep.netflow.core.speedtest.SpeedTestProgress
import com.donyaep.netflow.data.model.SpeedTestResult
import com.donyaep.netflow.data.model.SpeedUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Instant

data class SpeedTestUiState(
    val networkType: NetworkType = NetworkType.None,
    val useBits: Boolean = false,
    val hasConsent: Boolean = false,
    val hasHistory: Boolean = false,
    /** `null` antes de la primera prueba y al detenerla a medias. */
    val progress: SpeedTestProgress? = null,
    val error: String? = null,
) {
    val isRunning: Boolean get() = progress != null && progress.phase != SpeedTestPhase.Done
    val isDone: Boolean get() = progress?.phase == SpeedTestPhase.Done
}

class SpeedTestViewModel(application: Application) : AndroidViewModel(application) {
    private val appContainer = (application as NetFlowApplication).appContainer
    private val settingsRepository = appContainer.settingsRepository
    private val resultRepository = appContainer.speedTestResultRepository

    private class Run(val progress: SpeedTestProgress? = null, val error: String? = null)

    private val run = MutableStateFlow(Run())
    private var testJob: Job? = null

    val uiState: StateFlow<SpeedTestUiState> = combine(
        run,
        observeNetworkType(application.getSystemService(ConnectivityManager::class.java)),
        settingsRepository.settings.filterNotNull(),
        resultRepository.results,
    ) { run, networkType, settings, results ->
        SpeedTestUiState(
            networkType = networkType,
            useBits = settings.speedUnit == SpeedUnit.BitsPerSecond,
            hasConsent = settings.speedTestConsent,
            hasHistory = !results.isNullOrEmpty(),
            progress = run.progress,
            error = run.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpeedTestUiState())

    fun acceptAndStart() {
        viewModelScope.launch { settingsRepository.updateSpeedTestConsent(true) }
        start()
    }

    fun start() {
        testJob?.cancel()
        val networkType = uiState.value.networkType
        testJob = viewModelScope.launch {
            try {
                appContainer.speedTest.run().collect { progress ->
                    run.value = Run(progress = progress)
                    if (progress.phase == SpeedTestPhase.Done) save(progress, networkType)
                }
            } catch (_: NoServerAvailableException) {
                run.value = Run(error = "M-Lab no admite más pruebas por ahora. Su máximo es de 40 al día")
            } catch (_: IOException) {
                val phase = run.value.progress?.phase
                run.value = Run(
                    error = if (phase == SpeedTestPhase.Download || phase == SpeedTestPhase.Upload) {
                        "Se perdió la conexión a mitad de la prueba"
                    } else {
                        "No se pudo conectar con el servidor"
                    },
                )
            }
        }
    }

    private suspend fun save(progress: SpeedTestProgress, networkType: NetworkType) {
        resultRepository.save(
            SpeedTestResult(
                finishedAt = Instant.now(),
                networkType = networkType,
                downloadBytesPerSecond = progress.downloadBytesPerSecond ?: return,
                uploadBytesPerSecond = progress.uploadBytesPerSecond ?: return,
                latencyMs = progress.latencyMs,
                isUnstable = progress.isUnstable,
            ),
        )
    }

    fun stop() {
        testJob?.cancel()
        run.value = Run()
    }

    private fun observeNetworkType(connectivityManager: ConnectivityManager): Flow<NetworkType> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.toNetworkType())
            }

            override fun onLost(network: Network) {
                trySend(NetworkType.None)
            }
        }
        val current = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        trySend(current?.toNetworkType() ?: NetworkType.None)
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
