package com.donyaep.netflow.core.usage

import com.donyaep.netflow.data.model.AppTraffic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppSpeedMeterTest {

    private fun totals(vararg traffic: AppTraffic) = traffic.associateBy { it.uid }

    @Test
    fun `la primera lectura no da velocidad`() {
        assertNull(AppSpeedMeter().onSample(totals(AppTraffic(10_001, wifiBytes = 5_000)), 1_000))
    }

    @Test
    fun `separa WiFi y datos móviles`() {
        val meter = AppSpeedMeter()
        meter.onSample(totals(AppTraffic(10_001, 1_000, 500)), 0)

        val speeds = meter.onSample(totals(AppTraffic(10_001, 31_000, 15_500)), 15_000)

        assertEquals(listOf(AppTraffic(10_001, 2_000, 1_000)), speeds)
    }

    @Test
    fun `deja fuera las apps sin tráfico nuevo`() {
        val meter = AppSpeedMeter()
        meter.onSample(totals(AppTraffic(10_001, 1_000), AppTraffic(10_002, 1_000)), 0)

        val speeds = meter.onSample(totals(AppTraffic(10_001, 1_000), AppTraffic(10_002, 11_000)), 10_000)

        assertEquals(listOf(10_002), speeds?.map { it.uid })
    }

    @Test
    fun `una app que aparece cuenta desde cero`() {
        val meter = AppSpeedMeter()
        meter.onSample(emptyMap(), 0)

        assertEquals(
            listOf(AppTraffic(10_001, wifiBytes = 1_000)),
            meter.onSample(totals(AppTraffic(10_001, wifiBytes = 10_000)), 10_000),
        )
    }

    @Test
    fun `tras una lectura sin cambios reparte los bytes en todo el tiempo`() {
        val meter = AppSpeedMeter()
        val start = totals(AppTraffic(10_001, wifiBytes = 1_000))
        meter.onSample(start, 0)

        assertEquals(emptyList<AppTraffic>(), meter.onSample(start, 10_000))
        assertEquals(
            listOf(AppTraffic(10_001, wifiBytes = 1_000)),
            meter.onSample(totals(AppTraffic(10_001, wifiBytes = 21_000)), 20_000),
        )
    }

    @Test
    fun `un contador que retrocede no cuenta`() {
        val meter = AppSpeedMeter()
        meter.onSample(totals(AppTraffic(10_001, wifiBytes = 9_000)), 0)

        assertEquals(
            emptyList<AppTraffic>(),
            meter.onSample(totals(AppTraffic(10_001, wifiBytes = 100)), 10_000),
        )
    }
}
