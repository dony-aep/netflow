package com.donyaep.netflow.data.local

import android.net.TrafficStats
import android.os.Build
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.core.monitoring.PhysicalNetwork
import com.donyaep.netflow.data.model.InterfaceCounters
import com.donyaep.netflow.data.model.TrafficSnapshot

class TrafficStatsLocalDataSource {
    /**
     * Lee cada red física por separado. El total del teléfono suma además la interfaz de la VPN,
     * la de compartir internet y la interna, así que con ellas cada byte contaría dos veces.
     */
    fun readSnapshot(networks: List<PhysicalNetwork>, activeNetworkType: NetworkType): TrafficSnapshot {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            // La lectura por interfaz no existe antes de Android 12: solo queda el total.
            return TrafficSnapshot(
                listOf(
                    InterfaceCounters(
                        name = TOTAL,
                        networkType = activeNetworkType,
                        rxBytes = TrafficStats.getTotalRxBytes().coerceAtLeast(0L),
                        txBytes = TrafficStats.getTotalTxBytes().coerceAtLeast(0L),
                    ),
                ),
            )
        }
        return TrafficSnapshot(
            networks.mapNotNull { network ->
                val rx = TrafficStats.getRxBytes(network.interfaceName)
                val tx = TrafficStats.getTxBytes(network.interfaceName)
                InterfaceCounters(network.interfaceName, network.type, rx, tx)
                    .takeIf { rx != UNSUPPORTED && tx != UNSUPPORTED }
            },
        )
    }

    private companion object {
        const val TOTAL = "total"
        const val UNSUPPORTED = TrafficStats.UNSUPPORTED.toLong()
    }
}
