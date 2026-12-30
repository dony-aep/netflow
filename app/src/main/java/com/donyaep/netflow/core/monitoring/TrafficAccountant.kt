package com.donyaep.netflow.core.monitoring

import com.donyaep.netflow.data.model.InterfaceCounters
import com.donyaep.netflow.data.model.TrafficSnapshot

/**
 * Convierte muestras sucesivas de los contadores del sistema en bytes consumidos
 * por red y velocidad suavizada. No depende de Android, para poder probarla.
 */
class TrafficAccountant(private val speedBufferSize: Int = 3) {

    data class Sample(
        val wifiRxDelta: Long = 0L,
        val wifiTxDelta: Long = 0L,
        val mobileRxDelta: Long = 0L,
        val mobileTxDelta: Long = 0L,
        val downloadSpeed: Long = 0L,
        val uploadSpeed: Long = 0L,
    ) {
        val totalRxDelta: Long get() = wifiRxDelta + mobileRxDelta
        val totalTxDelta: Long get() = wifiTxDelta + mobileTxDelta
    }

    private val downloadSpeedBuffer = ArrayDeque<Long>()
    private val uploadSpeedBuffer = ArrayDeque<Long>()

    // Conserva las interfaces desconectadas: al volver, su diferencia incluye lo que pasó por
    // ellas entre la última muestra y el corte.
    private val lastCounters = HashMap<String, InterfaceCounters>()
    private var lastElapsedMs: Long? = null
    private var lastNetworkType: NetworkType = NetworkType.None

    /** Fija el punto de partida al empezar a monitorear o tras reiniciar los contadores. */
    fun start(snapshot: TrafficSnapshot, elapsedMs: Long, networkType: NetworkType) {
        clear()
        snapshot.interfaces.forEach { lastCounters[it.name] = it }
        lastElapsedMs = elapsedMs
        lastNetworkType = networkType
    }

    fun clear() {
        downloadSpeedBuffer.clear()
        uploadSpeedBuffer.clear()
        lastCounters.clear()
        lastElapsedMs = null
        lastNetworkType = NetworkType.None
    }

    /** [networkType] es la red activa. Los bytes se atribuyen a la red de cada interfaz. */
    fun onSample(snapshot: TrafficSnapshot, elapsedMs: Long, networkType: NetworkType): Sample {
        val intervalMs = lastElapsedMs?.let { elapsedMs - it }
        // Un intervalo tan corto daría una velocidad disparatada. La base no se mueve, así que
        // esos bytes entran en la muestra siguiente.
        if (intervalMs != null && intervalMs <= MIN_INTERVAL_MS) return speedOnly()

        var sample = Sample()
        for (current in snapshot.interfaces) {
            // Una interfaz nueva solo fija su base: su contador viene de antes de monitorear.
            val previous = lastCounters.put(current.name, current) ?: continue
            val rx = (current.rxBytes - previous.rxBytes).coerceAtLeast(0L)
            val tx = (current.txBytes - previous.txBytes).coerceAtLeast(0L)
            sample = when (current.networkType) {
                NetworkType.Wifi ->
                    sample.copy(wifiRxDelta = sample.wifiRxDelta + rx, wifiTxDelta = sample.wifiTxDelta + tx)
                NetworkType.Mobile ->
                    sample.copy(mobileRxDelta = sample.mobileRxDelta + rx, mobileTxDelta = sample.mobileTxDelta + tx)
                NetworkType.None -> sample
            }
        }

        // La velocidad solo tiene sentido con la red estable y con conexión.
        if (intervalMs != null && networkType == lastNetworkType && networkType != NetworkType.None) {
            push(downloadSpeedBuffer, sample.totalRxDelta * 1000L / intervalMs)
            push(uploadSpeedBuffer, sample.totalTxDelta * 1000L / intervalMs)
        } else {
            downloadSpeedBuffer.clear()
            uploadSpeedBuffer.clear()
        }

        lastElapsedMs = elapsedMs
        lastNetworkType = networkType
        val speed = speedOnly()
        return sample.copy(downloadSpeed = speed.downloadSpeed, uploadSpeed = speed.uploadSpeed)
    }

    private fun speedOnly() = Sample(
        downloadSpeed = downloadSpeedBuffer.averageOrZero(),
        uploadSpeed = uploadSpeedBuffer.averageOrZero(),
    )

    private fun ArrayDeque<Long>.averageOrZero(): Long = if (isEmpty()) 0L else sum() / size

    private fun push(buffer: ArrayDeque<Long>, value: Long) {
        buffer.addLast(value)
        if (buffer.size > speedBufferSize) buffer.removeFirst()
    }

    private companion object {
        const val MIN_INTERVAL_MS = 100L
    }
}
