package com.donyaep.netflow.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.data.model.SpeedTestResult
import java.time.Instant

@Entity(tableName = "speed_test_result")
data class SpeedTestResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val finishedAtMillis: Long,
    val networkType: NetworkType,
    val downloadBytesPerSecond: Long,
    val uploadBytesPerSecond: Long,
    val latencyMs: Int?,
    val isUnstable: Boolean,
)

fun SpeedTestResultEntity.toExternalModel(): SpeedTestResult = SpeedTestResult(
    finishedAt = Instant.ofEpochMilli(finishedAtMillis),
    networkType = networkType,
    downloadBytesPerSecond = downloadBytesPerSecond,
    uploadBytesPerSecond = uploadBytesPerSecond,
    latencyMs = latencyMs,
    isUnstable = isUnstable,
)

fun SpeedTestResult.toEntity(): SpeedTestResultEntity = SpeedTestResultEntity(
    finishedAtMillis = finishedAt.toEpochMilli(),
    networkType = networkType,
    downloadBytesPerSecond = downloadBytesPerSecond,
    uploadBytesPerSecond = uploadBytesPerSecond,
    latencyMs = latencyMs,
    isUnstable = isUnstable,
)
