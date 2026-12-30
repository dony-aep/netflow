package com.donyaep.netflow.ui.screens.settings

import com.donyaep.netflow.data.model.DataLimitUnit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

internal data class DataLimit(val value: Double, val unit: DataLimitUnit)

private const val STEP_MB = 100.0

/** Sube de GB en GB; por debajo de 1 GB, de 100 en 100 MB. */
internal fun DataLimit.stepUp(): DataLimit = when (unit) {
    DataLimitUnit.GB -> copy(value = floor(value) + 1)
    DataLimitUnit.MB -> {
        val next = (floor(value / STEP_MB) + 1) * STEP_MB
        if (value < 1_000 && next >= 1_000) DataLimit(1.0, DataLimitUnit.GB) else copy(value = next)
    }
    DataLimitUnit.KB -> DataLimit(STEP_MB, DataLimitUnit.MB)
}

/** El paso contrario a [stepUp], o `null` si ya no se puede bajar más. */
internal fun DataLimit.stepDown(): DataLimit? = when (unit) {
    DataLimitUnit.GB -> if (value > 1) copy(value = ceil(value) - 1) else DataLimit(900.0, DataLimitUnit.MB)
    DataLimitUnit.MB -> if (value > STEP_MB) copy(value = (ceil(value / STEP_MB) - 1) * STEP_MB) else null
    DataLimitUnit.KB -> null
}

/** A cuánto sale el día en un mes de 30, o `null` si no llega a 1 MB. */
internal fun DataLimit.dailyLabel(): String? {
    val megabytes = value / 30 * when (unit) {
        DataLimitUnit.GB -> 1_024.0
        DataLimitUnit.MB -> 1.0
        DataLimitUnit.KB -> 1 / 1_024.0
    }
    return when {
        megabytes < 1 -> null
        megabytes < 1_000 -> "${megabytes.roundToLong()} MB al día"
        else -> "${formatLimit(megabytes / 1_024)} GB al día"
    }
}

internal fun parseLimit(text: String): Double? =
    text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

internal fun formatLimit(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format("%.1f", value)
