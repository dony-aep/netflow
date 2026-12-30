package com.donyaep.netflow.core.usage

import com.donyaep.netflow.data.model.AppTraffic

/**
 * Convierte lecturas acumuladas por app en bytes por segundo. No depende de Android,
 * para poder probarla.
 */
class AppSpeedMeter {
    private var previous: Map<Int, AppTraffic>? = null
    private var previousElapsedMs = 0L

    /** Devuelve `null` en la primera lectura, porque aún no hay con qué comparar. */
    fun onSample(totals: Map<Int, AppTraffic>, elapsedMs: Long): List<AppTraffic>? {
        val before = previous
        // Sin cambios la base se queda donde estaba: el sistema puede haber devuelto los mismos
        // contadores sin refrescarlos, y lo que llegue después corresponde a todo ese tiempo.
        if (before == totals) return emptyList()

        val intervalMs = elapsedMs - previousElapsedMs
        previous = totals
        previousElapsedMs = elapsedMs
        if (before == null || intervalMs <= 0L) return null

        return totals.values.mapNotNull { now ->
            val base = before[now.uid]
            val speed = AppTraffic(
                uid = now.uid,
                wifiBytes = perSecond(now.wifiBytes - (base?.wifiBytes ?: 0L), intervalMs),
                mobileBytes = perSecond(now.mobileBytes - (base?.mobileBytes ?: 0L), intervalMs),
            )
            speed.takeIf { it.wifiBytes + it.mobileBytes > 0L }
        }
    }

    private fun perSecond(delta: Long, intervalMs: Long): Long = delta.coerceAtLeast(0L) * 1000L / intervalMs
}
