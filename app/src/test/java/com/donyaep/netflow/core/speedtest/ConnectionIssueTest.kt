package com.donyaep.netflow.core.speedtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionIssueTest {
    private val good = SpeedTestProgress(
        phase = SpeedTestPhase.Done,
        downloadBytesPerSecond = 6_000_000L,
        uploadBytesPerSecond = 2_000_000L,
        latencyMs = 20,
    )

    @Test
    fun `una conexion buena no avisa de nada`() {
        assertNull(good.connectionIssue())
    }

    @Test
    fun `una prueba sin terminar no se juzga`() {
        assertNull(good.copy(phase = SpeedTestPhase.Upload, downloadBytesPerSecond = 1_000L).connectionIssue())
    }

    @Test
    fun `cada problema tiene su aviso`() {
        assertEquals(ConnectionIssue.SlowDownload, good.copy(downloadBytesPerSecond = 300_000L).connectionIssue())
        assertEquals(ConnectionIssue.Unstable, good.copy(isUnstable = true).connectionIssue())
        assertEquals(ConnectionIssue.HighLatency, good.copy(latencyMs = 240).connectionIssue())
        assertEquals(ConnectionIssue.SlowUpload, good.copy(uploadBytesPerSecond = 90_000L).connectionIssue())
    }

    @Test
    fun `con varios problemas avisa del que mas se nota`() {
        val bad = good.copy(downloadBytesPerSecond = 100_000L, latencyMs = 400, isUnstable = true)
        assertEquals(ConnectionIssue.SlowDownload, bad.connectionIssue())
    }

    @Test
    fun `una velocidad constante es estable aunque arranque despacio`() {
        assertFalse(unstable { second -> if (second < 2.0) 100_000 else 1_000_000 })
    }

    @Test
    fun `las variaciones normales no cuentan como caida`() {
        assertFalse(unstable { second -> if (second.toInt() % 2 == 0) 700_000 else 1_300_000 })
    }

    @Test
    fun `una parada de dos segundos es una caida`() {
        assertTrue(unstable { second -> if (second in 5.0..7.0) 0 else 1_000_000 })
    }

    @Test
    fun `una parada sin lecturas intermedias tambien se detecta`() {
        val meter = StabilityMeter()
        for (step in 0..100) {
            val seconds = step / 10.0
            if (seconds > 5.0 && seconds < 7.5) continue
            val bytes = if (seconds <= 5.0) seconds else seconds - 2.5
            meter.add((seconds * 1_000_000).toLong(), (bytes * 1_000_000).toLong())
        }
        assertTrue(meter.isUnstable)
    }

    /** Simula diez segundos de prueba con una lectura cada décima. */
    private fun unstable(bytesPerSecond: (Double) -> Int): Boolean {
        val meter = StabilityMeter()
        var total = 0L
        for (step in 1..100) {
            total += bytesPerSecond(step / 10.0) / 10
            meter.add(step * 100_000L, total)
        }
        return meter.isUnstable
    }
}
