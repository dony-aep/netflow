package com.donyaep.netflow.core.speedtest

import com.donyaep.netflow.data.model.SpeedTestResult

/** Lo que va mal en una conexión, de lo que más se nota a lo que menos. */
enum class ConnectionIssue {
    SlowDownload,
    Unstable,
    HighLatency,
    SlowUpload,
}

/** El problema principal de una prueba terminada, o `null` si la conexión va bien. */
fun SpeedTestProgress.connectionIssue(): ConnectionIssue? =
    if (phase == SpeedTestPhase.Done) {
        connectionIssue(downloadBytesPerSecond, uploadBytesPerSecond, latencyMs, isUnstable)
    } else {
        null
    }

fun SpeedTestResult.connectionIssue(): ConnectionIssue? =
    connectionIssue(downloadBytesPerSecond, uploadBytesPerSecond, latencyMs, isUnstable)

private fun connectionIssue(
    downloadBytesPerSecond: Long?,
    uploadBytesPerSecond: Long?,
    latencyMs: Int?,
    isUnstable: Boolean,
): ConnectionIssue? = when {
    megabits(downloadBytesPerSecond) < MIN_DOWNLOAD_MEGABITS -> ConnectionIssue.SlowDownload
    isUnstable -> ConnectionIssue.Unstable
    (latencyMs ?: 0) > MAX_LATENCY_MS -> ConnectionIssue.HighLatency
    megabits(uploadBytesPerSecond) < MIN_UPLOAD_MEGABITS -> ConnectionIssue.SlowUpload
    else -> null
}

private fun megabits(bytesPerSecond: Long?): Double = (bytesPerSecond ?: 0L) * 8 / 1_000_000.0

// Lo que recomienda Netflix para vídeo en 720p: https://help.netflix.com/node/306
private const val MIN_DOWNLOAD_MEGABITS = 3.0

// Criterio propio: a partir de aquí se nota en videollamadas y juegos.
private const val MAX_LATENCY_MS = 150
private const val MIN_UPLOAD_MEGABITS = 1.0

/**
 * Detecta caídas de velocidad dentro de una prueba. La media las esconde: una conexión que se
 * para dos segundos de diez puede dar una cifra alta.
 */
internal class StabilityMeter {
    private var firstMicros = 0L
    private var firstBytes = 0L
    private var windowMicros = 0L
    private var windowBytes = 0L
    private var lowestRate = Double.MAX_VALUE
    private var started = false

    var isUnstable = false
        private set

    fun add(elapsedMicros: Long, totalBytes: Long) {
        // TCP tarda en alcanzar su velocidad: el arranque no cuenta como caída.
        if (elapsedMicros < WARM_UP_MICROS) return
        if (!started) {
            started = true
            firstMicros = elapsedMicros
            firstBytes = totalBytes
            windowMicros = elapsedMicros
            windowBytes = totalBytes
            return
        }
        val span = elapsedMicros - windowMicros
        if (span < WINDOW_MICROS) return
        lowestRate = minOf(lowestRate, (totalBytes - windowBytes).toDouble() / span)
        windowMicros = elapsedMicros
        windowBytes = totalBytes
        val average = (totalBytes - firstBytes).toDouble() / (elapsedMicros - firstMicros)
        isUnstable = lowestRate < average * DROP_RATIO
    }

    private companion object {
        const val WARM_UP_MICROS = 2_000_000L
        const val WINDOW_MICROS = 1_000_000L
        const val DROP_RATIO = 0.3
    }
}
