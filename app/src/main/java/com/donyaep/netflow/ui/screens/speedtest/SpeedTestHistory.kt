package com.donyaep.netflow.ui.screens.speedtest

import android.app.Application
import android.text.format.DateFormat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.donyaep.netflow.NetFlowApplication
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.core.monitoring.TrafficFormatter
import com.donyaep.netflow.core.speedtest.ConnectionIssue
import com.donyaep.netflow.core.speedtest.connectionIssue
import com.donyaep.netflow.data.model.AppSettings
import com.donyaep.netflow.data.model.SpeedTestResult
import com.donyaep.netflow.data.model.SpeedUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/** Media de las pruebas hechas por una misma red. */
data class NetworkAverage(
    val networkLabel: String,
    val count: Int,
    val downloadLabel: String,
    val uploadLabel: String,
)

data class SpeedTestHistoryItem(
    val timeLabel: String,
    val detailLabel: String,
    val downloadLabel: String,
    val uploadLabel: String,
    val issueLabel: String?,
)

data class SpeedTestHistoryDay(val label: String, val items: List<SpeedTestHistoryItem>)

data class SpeedTestHistoryUiState(
    val averages: List<NetworkAverage> = emptyList(),
    val days: List<SpeedTestHistoryDay> = emptyList(),
)

class SpeedTestHistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val appContainer = (application as NetFlowApplication).appContainer
    private val results = appContainer.speedTestResultRepository.results
    private val settings = appContainer.settingsRepository.settings
    private val timeFormat = DateFormat.getTimeFormat(application)

    val uiState: StateFlow<SpeedTestHistoryUiState> = combine(results, settings, ::buildState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), buildState(results.value, settings.value))

    private fun buildState(results: List<SpeedTestResult>?, settings: AppSettings?): SpeedTestHistoryUiState {
        if (results == null || settings == null) return SpeedTestHistoryUiState()
        return speedTestHistory(
            results = results,
            useBits = settings.speedUnit == SpeedUnit.BitsPerSecond,
            today = LocalDate.now(),
            zone = ZoneId.systemDefault(),
            formatTime = { timeFormat.format(Date.from(it)) },
        )
    }
}

/** [results] llega del más reciente al más antiguo y ese orden se conserva. */
internal fun speedTestHistory(
    results: List<SpeedTestResult>,
    useBits: Boolean,
    today: LocalDate,
    zone: ZoneId,
    formatTime: (Instant) -> String,
): SpeedTestHistoryUiState = SpeedTestHistoryUiState(
    // Con una sola prueba la media repetiría su cifra.
    averages = results.groupBy { it.networkType }
        .filterValues { it.size >= 2 }
        .toSortedMap()
        .map { (networkType, group) ->
            NetworkAverage(
                networkLabel = networkType.label(),
                count = group.size,
                downloadLabel = TrafficFormatter.formatSpeed(group.map { it.downloadBytesPerSecond }.average().toLong(), useBits),
                uploadLabel = TrafficFormatter.formatSpeed(group.map { it.uploadBytesPerSecond }.average().toLong(), useBits),
            )
        },
    days = results.groupBy { it.finishedAt.atZone(zone).toLocalDate() }
        .map { (date, group) ->
            SpeedTestHistoryDay(
                label = dayLabel(date, today),
                items = group.map { result ->
                    SpeedTestHistoryItem(
                        timeLabel = formatTime(result.finishedAt),
                        detailLabel = listOfNotNull(
                            result.networkType.label(),
                            result.latencyMs?.let { "$it ms" },
                        ).joinToString(" · "),
                        downloadLabel = TrafficFormatter.formatSpeed(result.downloadBytesPerSecond, useBits),
                        uploadLabel = TrafficFormatter.formatSpeed(result.uploadBytesPerSecond, useBits),
                        issueLabel = result.connectionIssue()?.label(),
                    )
                },
            )
        },
)

private fun NetworkType.label(): String = if (this == NetworkType.Mobile) "Datos móviles" else "WiFi"

private fun ConnectionIssue.label(): String = when (this) {
    ConnectionIssue.SlowDownload -> "Conexión lenta"
    ConnectionIssue.Unstable -> "Conexión inestable"
    ConnectionIssue.HighLatency -> "Latencia alta"
    ConnectionIssue.SlowUpload -> "Subida lenta"
}

private val spanish: Locale = Locale.forLanguageTag("es-ES")
private val dayFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", spanish)
private val dayWithYearFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", spanish)

private fun dayLabel(date: LocalDate, today: LocalDate): String = when {
    date == today -> "Hoy"
    date == today.minusDays(1) -> "Ayer"
    date.year == today.year -> date.format(dayFormatter).replaceFirstChar { it.titlecase(spanish) }
    else -> date.format(dayWithYearFormatter)
}
