package com.donyaep.netflow.data.model

/** Tráfico de un UID. Son bytes acumulados o bytes por segundo, según quién lo entregue. */
data class AppTraffic(
    val uid: Int,
    val wifiBytes: Long = 0L,
    val mobileBytes: Long = 0L,
)

/** Nombre con el que se muestra un UID. [packageName] es `null` si no corresponde a una app concreta. */
data class AppIdentity(
    val label: String,
    val packageName: String? = null,
)

/** Tráfico de una app, en bytes o en bytes por segundo. */
data class AppUsage(
    val app: AppIdentity,
    val wifiBytes: Long,
    val mobileBytes: Long,
) {
    val totalBytes: Long = wifiBytes + mobileBytes
}

/** Lo que se sabe de las apps que usan la red ahora mismo. */
sealed interface LiveAppUsage {
    /** Aún no hay dos lecturas que comparar; [today] es el consumo de hoy, para no esperar en blanco. */
    data class Measuring(val today: List<AppUsage>) : LiveAppUsage

    /** Bytes por segundo de cada app, de mayor a menor. */
    data class Speeds(val apps: List<AppUsage>) : LiveAppUsage
}
