package com.donyaep.netflow.data.repository

import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.core.monitoring.PhysicalNetwork
import com.donyaep.netflow.data.local.TrafficStatsLocalDataSource
import com.donyaep.netflow.data.model.TrafficSnapshot

interface TrafficStatsRepository {
    fun readSnapshot(networks: List<PhysicalNetwork>, activeNetworkType: NetworkType): TrafficSnapshot
}

class DefaultTrafficStatsRepository(
    private val localDataSource: TrafficStatsLocalDataSource,
) : TrafficStatsRepository {
    override fun readSnapshot(networks: List<PhysicalNetwork>, activeNetworkType: NetworkType): TrafficSnapshot =
        localDataSource.readSnapshot(networks, activeNetworkType)
}