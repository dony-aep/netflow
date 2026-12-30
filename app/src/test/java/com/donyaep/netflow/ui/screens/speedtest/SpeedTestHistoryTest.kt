package com.donyaep.netflow.ui.screens.speedtest

import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.data.model.SpeedTestResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SpeedTestHistoryTest {
    private val zone = ZoneId.of("America/Bogota")
    private val today = LocalDate.of(2026, 12, 29)

    private fun result(
        at: String,
        networkType: NetworkType = NetworkType.Wifi,
        download: Long = 5_000_000L,
        upload: Long = 1_000_000L,
        latencyMs: Int? = 20,
    ) = SpeedTestResult(Instant.parse(at), networkType, download, upload, latencyMs, isUnstable = false)

    private fun history(vararg results: SpeedTestResult) =
        speedTestHistory(results.toList(), useBits = true, today, zone) { it.atZone(zone).toLocalTime().toString() }

    @Test
    fun `agrupa por el dia de la zona del telefono`() {
        val days = history(
            result("2026-12-29T15:00:00Z"),
            // Las 23:30 del 28 en Bogotá, aunque en UTC ya es 29.
            result("2026-12-29T04:30:00Z"),
            result("2026-12-25T15:00:00Z"),
            result("2025-12-25T15:00:00Z"),
        ).days
        assertEquals(
            listOf("Hoy", "Ayer", "Viernes 25 de diciembre", "25 de diciembre de 2025"),
            days.map { it.label },
        )
        assertEquals("23:30", days[1].items.single().timeLabel)
    }

    @Test
    fun `la media separa wifi y datos moviles`() {
        val averages = history(
            result("2026-12-29T15:00:00Z", NetworkType.Mobile, download = 1_000_000L),
            result("2026-12-29T14:00:00Z", NetworkType.Wifi, download = 10_000_000L),
            result("2026-12-29T13:00:00Z", NetworkType.Mobile, download = 2_000_000L),
            result("2026-12-29T12:00:00Z", NetworkType.Wifi, download = 20_000_000L),
        ).averages
        assertEquals(
            listOf(
                NetworkAverage("WiFi", 2, "120.0 Mb/s", "8.0 Mb/s"),
                NetworkAverage("Datos móviles", 2, "12.0 Mb/s", "8.0 Mb/s"),
            ),
            averages,
        )
    }

    @Test
    fun `con una sola prueba no hay media`() {
        assertTrue(history(result("2026-12-29T15:00:00Z")).averages.isEmpty())
    }

    @Test
    fun `cada prueba lleva su aviso solo si algo fue mal`() {
        val items = history(
            result("2026-12-29T15:00:00Z", latencyMs = null),
            result("2026-12-29T14:00:00Z", latencyMs = 300),
        ).days.single().items
        assertNull(items[0].issueLabel)
        assertEquals("WiFi", items[0].detailLabel)
        assertEquals("Latencia alta", items[1].issueLabel)
        assertEquals("WiFi · 300 ms", items[1].detailLabel)
    }
}
