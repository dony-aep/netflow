package com.donyaep.netflow.ui.screens.history

import com.donyaep.netflow.core.monitoring.TrafficFormatter
import com.donyaep.netflow.data.model.AppUsage
import com.donyaep.netflow.data.model.LiveAppUsage

sealed interface AppUsageUiState {
    /** Falta el acceso a datos de uso. */
    data object NoAccess : AppUsageUiState
    /** [today] lleva el consumo de hoy mientras llega la primera lectura en vivo. */
    data class Loading(val today: Ready? = null) : AppUsageUiState
    data class Ready(val items: List<AppUsageItem>, val totalLabel: String) : AppUsageUiState
}

data class AppUsageItem(
    val name: String,
    // null si la fila no corresponde a una app concreta: no hay icono que mostrar
    val packageName: String?,
    val networkLabel: String,
    val valueLabel: String,
    // Parte frente a la app que más consume, de 0 a 1
    val share: Float,
)

private const val MAX_APPS = 12

fun List<AppUsage>.toDayState(): AppUsageUiState.Ready = toState(TrafficFormatter::formatBytes)

fun LiveAppUsage.toLiveState(useBits: Boolean): AppUsageUiState = when (this) {
    is LiveAppUsage.Measuring -> AppUsageUiState.Loading(today.takeIf { it.isNotEmpty() }?.toDayState())
    is LiveAppUsage.Speeds ->
        apps.toState { bytesPerSecond -> TrafficFormatter.formatSpeed(bytesPerSecond, useBits) }
}

private fun List<AppUsage>.toState(format: (Long) -> String): AppUsageUiState.Ready =
    AppUsageUiState.Ready(items = toItems(format), totalLabel = format(sumOf { it.totalBytes }))

private fun List<AppUsage>.toItems(format: (Long) -> String): List<AppUsageItem> {
    val top = firstOrNull()?.totalBytes ?: return emptyList()
    val shown = take(MAX_APPS).map { usage ->
        AppUsageItem(
            name = usage.app.label,
            packageName = usage.app.packageName,
            networkLabel = networkLabel(usage.wifiBytes, usage.mobileBytes, format),
            valueLabel = format(usage.totalBytes),
            share = usage.totalBytes.toFloat() / top,
        )
    }
    val rest = drop(MAX_APPS)
    if (rest.isEmpty()) return shown
    val restBytes = rest.sumOf { it.totalBytes }
    return shown + AppUsageItem(
        name = if (rest.size == 1) "Otra app" else "Otras ${rest.size} apps",
        packageName = null,
        networkLabel = networkLabel(rest.sumOf { it.wifiBytes }, rest.sumOf { it.mobileBytes }, format),
        valueLabel = format(restBytes),
        share = (restBytes.toFloat() / top).coerceAtMost(1f),
    )
}

private fun networkLabel(wifiBytes: Long, mobileBytes: Long, format: (Long) -> String): String = when {
    mobileBytes == 0L -> "WiFi"
    wifiBytes == 0L -> "Datos móviles"
    else -> "WiFi ${format(wifiBytes)} · Móvil ${format(mobileBytes)}"
}
