package com.donyaep.netflow.data.model

import com.donyaep.netflow.core.monitoring.NetworkType

/** Bytes de una interfaz de red desde que se encendió el teléfono. */
data class InterfaceCounters(
    val name: String,
    val networkType: NetworkType,
    val rxBytes: Long,
    val txBytes: Long,
)

data class TrafficSnapshot(val interfaces: List<InterfaceCounters>)
