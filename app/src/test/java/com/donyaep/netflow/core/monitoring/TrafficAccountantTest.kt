package com.donyaep.netflow.core.monitoring

import com.donyaep.netflow.data.model.InterfaceCounters
import com.donyaep.netflow.data.model.TrafficSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficAccountantTest {

    private fun wifi(rx: Long, tx: Long) = InterfaceCounters("wlan0", NetworkType.Wifi, rx, tx)
    private fun mobile(rx: Long, tx: Long) = InterfaceCounters("rmnet0", NetworkType.Mobile, rx, tx)
    private fun snapshot(vararg interfaces: InterfaceCounters) = TrafficSnapshot(interfaces.toList())

    private fun startedOnWifi() = TrafficAccountant().apply {
        start(snapshot(wifi(1_000, 500)), elapsedMs = 0, networkType = NetworkType.Wifi)
    }

    private fun assertNothingCounted(sample: TrafficAccountant.Sample) {
        assertEquals(TrafficAccountant.Sample(), sample)
    }

    @Test
    fun `atribuye a WiFi`() {
        val sample = startedOnWifi().onSample(snapshot(wifi(3_000, 900)), 2_000, NetworkType.Wifi)

        assertEquals(2_000, sample.wifiRxDelta)
        assertEquals(400, sample.wifiTxDelta)
        assertEquals(0, sample.mobileRxDelta)
        assertEquals(0, sample.mobileTxDelta)
        assertEquals(1_000, sample.downloadSpeed)
        assertEquals(200, sample.uploadSpeed)
    }

    @Test
    fun `atribuye a móvil`() {
        val accountant = TrafficAccountant()
        accountant.start(snapshot(mobile(1_000, 500)), 0, NetworkType.Mobile)

        val sample = accountant.onSample(snapshot(mobile(3_000, 900)), 2_000, NetworkType.Mobile)

        assertEquals(2_000, sample.mobileRxDelta)
        assertEquals(400, sample.mobileTxDelta)
        assertEquals(0, sample.wifiRxDelta)
        assertEquals(0, sample.wifiTxDelta)
    }

    @Test
    fun `con las dos redes conectadas separa cada una`() {
        val accountant = TrafficAccountant()
        accountant.start(snapshot(wifi(0, 0), mobile(0, 0)), 0, NetworkType.Wifi)

        val sample = accountant.onSample(snapshot(wifi(3_000, 0), mobile(1_000, 0)), 1_000, NetworkType.Wifi)

        assertEquals(3_000, sample.wifiRxDelta)
        assertEquals(1_000, sample.mobileRxDelta)
        assertEquals(4_000, sample.downloadSpeed)
    }

    @Test
    fun `sin conexión no atribuye`() {
        val accountant = TrafficAccountant()
        accountant.start(snapshot(), 0, NetworkType.None)

        assertNothingCounted(accountant.onSample(snapshot(), 2_000, NetworkType.None))
    }

    @Test
    fun `una interfaz nueva no aporta lo acumulado desde el encendido`() {
        val sample = startedOnWifi()
            .onSample(snapshot(wifi(1_000, 500), mobile(900_000, 900_000)), 2_000, NetworkType.Wifi)

        assertNothingCounted(sample)
    }

    @Test
    fun `al reconectar cuenta lo que pasó antes del corte`() {
        val accountant = startedOnWifi()
        accountant.onSample(snapshot(), 2_000, NetworkType.None)

        val sample = accountant.onSample(snapshot(wifi(1_700, 500)), 4_000, NetworkType.Wifi)

        assertEquals(700, sample.wifiRxDelta)
        assertEquals(0, sample.downloadSpeed)
    }

    @Test
    fun `un contador que retrocede no cuenta`() {
        assertNothingCounted(startedOnWifi().onSample(snapshot(wifi(200, 100)), 2_000, NetworkType.Wifi))
    }

    @Test
    fun `un intervalo de 100 ms o menos deja los bytes para la muestra siguiente`() {
        val accountant = startedOnWifi()

        assertNothingCounted(accountant.onSample(snapshot(wifi(3_000, 900)), 100, NetworkType.Wifi))
        assertEquals(
            4_000,
            accountant.onSample(snapshot(wifi(5_000, 900)), 2_000, NetworkType.Wifi).wifiRxDelta,
        )
    }

    @Test
    fun `al cambiar de red cuenta los bytes pero no da velocidad`() {
        val sample = startedOnWifi().onSample(snapshot(wifi(3_000, 900)), 2_000, NetworkType.Mobile)

        assertEquals(2_000, sample.wifiRxDelta)
        assertEquals(0, sample.downloadSpeed)
    }

    @Test
    fun `la velocidad es la media de las tres últimas`() {
        val accountant = startedOnWifi()

        assertEquals(1_000, accountant.onSample(snapshot(wifi(3_000, 500)), 2_000, NetworkType.Wifi).downloadSpeed)
        assertEquals(1_500, accountant.onSample(snapshot(wifi(7_000, 500)), 4_000, NetworkType.Wifi).downloadSpeed)
        assertEquals(2_000, accountant.onSample(snapshot(wifi(13_000, 500)), 6_000, NetworkType.Wifi).downloadSpeed)
        // La cuarta descarta la más antigua: (2 000 + 3 000 + 4 000) / 3
        assertEquals(3_000, accountant.onSample(snapshot(wifi(21_000, 500)), 8_000, NetworkType.Wifi).downloadSpeed)
    }

    @Test
    fun `sin start la primera muestra no cuenta`() {
        assertNothingCounted(TrafficAccountant().onSample(snapshot(wifi(3_000, 900)), 2_000, NetworkType.Wifi))
    }
}
