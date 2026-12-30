package com.donyaep.netflow.data.model

import com.donyaep.netflow.core.monitoring.NetworkType
import java.time.Instant

/** Un test de velocidad terminado. */
data class SpeedTestResult(
    val finishedAt: Instant,
    val networkType: NetworkType,
    val downloadBytesPerSecond: Long,
    val uploadBytesPerSecond: Long,
    val latencyMs: Int?,
    val isUnstable: Boolean,
)
