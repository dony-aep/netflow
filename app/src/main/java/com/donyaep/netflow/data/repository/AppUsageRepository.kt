package com.donyaep.netflow.data.repository

import android.os.SystemClock
import com.donyaep.netflow.core.usage.AppSpeedMeter
import com.donyaep.netflow.data.local.AppUsageLocalDataSource
import com.donyaep.netflow.data.model.AppTraffic
import com.donyaep.netflow.data.model.AppUsage
import com.donyaep.netflow.data.model.LiveAppUsage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

interface AppUsageRepository {
    fun hasAccess(): Boolean

    /** Consumo de cada app en un día, de mayor a menor, según el registro de Android. */
    suspend fun getUsageOn(date: LocalDate): List<AppUsage>

    /**
     * Apps que están usando la red. La velocidad tarda unos 15 segundos en llegar, lo que
     * Android tarda en refrescar los contadores. La medición es única y sigue en marcha
     * mientras alguna pantalla la observe, así que pasar de una a otra no la reinicia.
     */
    val liveUsage: SharedFlow<LiveAppUsage>
}

class DefaultAppUsageRepository(
    private val localDataSource: AppUsageLocalDataSource,
) : AppUsageRepository {
    override fun hasAccess(): Boolean = localDataSource.hasAccess()

    override suspend fun getUsageOn(date: LocalDate): List<AppUsage> = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        localDataSource.readTraffic(
            startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli(),
            endMillis = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
        ).values.toUsage()
    }

    override val liveUsage: SharedFlow<LiveAppUsage> = flow {
        val meter = AppSpeedMeter()
        // Android guarda el consumo en tramos de dos horas y reparte en proporción los que el
        // intervalo corta. Con un inicio fijo dentro de un tramo ya cerrado, esa parte no varía
        // y la diferencia entre dos lecturas es solo el tráfico nuevo.
        val windowStart = System.currentTimeMillis() - CLOSED_BUCKET_MS
        while (true) {
            awaitFreshCounters()
            val totals = localDataSource.readTraffic(
                startMillis = windowStart,
                // Un final futuro incluye entero el tramo en curso.
                endMillis = System.currentTimeMillis() + CLOSED_BUCKET_MS,
            )
            val speeds = meter.onSample(totals, localDataSource.lastQueryElapsedMs)
            // El consumo de hoy se pide después de la primera lectura: si fuera antes, reiniciaría
            // la espera de los contadores.
            emit(speeds?.let { LiveAppUsage.Speeds(it.toUsage()) } ?: LiveAppUsage.Measuring(getUsageOn(LocalDate.now())))
        }
    }.flowOn(Dispatchers.IO).shareIn(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        started = SharingStarted.WhileSubscribed(
            stopTimeoutMillis = KEEP_MEASURING_MS,
            // Al parar se olvida el último valor, que ya no sería el de «ahora».
            replayExpirationMillis = 0L,
        ),
        replay = 1,
    )

    // El sistema no refresca los contadores hasta 15 segundos después de la última consulta de
    // cualquier app, y cada consulta reinicia la espera: preguntar antes solo la alarga.
    private suspend fun awaitFreshCounters() {
        while (true) {
            val last = localDataSource.lastQueryElapsedMs
            val remaining = last + REFRESH_INTERVAL_MS - SystemClock.elapsedRealtime()
            if (last == 0L || remaining <= 0L) return
            delay(remaining)
        }
    }

    private fun Collection<AppTraffic>.toUsage(): List<AppUsage> =
        groupBy { localDataSource.identify(it.uid) }
            .map { (app, traffic) ->
                AppUsage(
                    app = app,
                    wifiBytes = traffic.sumOf { it.wifiBytes },
                    mobileBytes = traffic.sumOf { it.mobileBytes },
                )
            }
            .filter { it.totalBytes > 0L }
            .sortedByDescending { it.totalBytes }

    private companion object {
        // Margen para salir un momento a otra app y volver sin medir desde cero.
        const val KEEP_MEASURING_MS = 30_000L
        const val REFRESH_INTERVAL_MS = 15_500L
        const val CLOSED_BUCKET_MS = 3 * 60 * 60 * 1000L
    }
}
