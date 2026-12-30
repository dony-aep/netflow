package com.donyaep.netflow.ui.screens.updates

import com.donyaep.netflow.core.update.UpdateError
import java.time.Instant
import java.time.temporal.ChronoUnit

fun UpdateError.toText(formatTime: (Instant) -> String): String = when (this) {
    UpdateError.Offline -> "Revisa tu conexión a internet"
    UpdateError.ServerFailure -> "GitHub no responde. Prueba en unos minutos"
    is UpdateError.RateLimited -> {
        // Se redondea hacia arriba: al empezar el minuto indicado el límite aún podría seguir.
        val time = formatTime(retryAt.plusSeconds(59).truncatedTo(ChronoUnit.MINUTES))
        val article = if (time.trimStart('0').startsWith("1:")) "la" else "las"
        "Se agotaron las consultas a GitHub desde tu conexión. Vuelve a probar a $article $time"
    }
}
