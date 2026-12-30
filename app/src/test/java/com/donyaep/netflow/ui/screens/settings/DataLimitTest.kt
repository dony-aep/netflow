package com.donyaep.netflow.ui.screens.settings

import com.donyaep.netflow.data.model.DataLimitUnit.GB
import com.donyaep.netflow.data.model.DataLimitUnit.KB
import com.donyaep.netflow.data.model.DataLimitUnit.MB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DataLimitTest {
    @Test
    fun `sube y baja de GB en GB`() {
        assertEquals(DataLimit(11.0, GB), DataLimit(10.0, GB).stepUp())
        assertEquals(DataLimit(9.0, GB), DataLimit(10.0, GB).stepDown())
    }

    @Test
    fun `una cantidad con decimales va al entero vecino`() {
        assertEquals(DataLimit(2.0, GB), DataLimit(1.5, GB).stepUp())
        assertEquals(DataLimit(1.0, GB), DataLimit(1.5, GB).stepDown())
        assertEquals(DataLimit(800.0, MB), DataLimit(750.0, MB).stepUp())
        assertEquals(DataLimit(700.0, MB), DataLimit(750.0, MB).stepDown())
    }

    @Test
    fun `por debajo de 1 GB pasa a MB y al volver a subir recupera los GB`() {
        assertEquals(DataLimit(900.0, MB), DataLimit(1.0, GB).stepDown())
        assertEquals(DataLimit(1.0, GB), DataLimit(900.0, MB).stepUp())
    }

    @Test
    fun `no baja de 100 MB`() {
        assertEquals(DataLimit(100.0, MB), DataLimit(200.0, MB).stepDown())
        assertNull(DataLimit(100.0, MB).stepDown())
        assertNull(DataLimit(500.0, KB).stepDown())
    }

    @Test
    fun `reparte el limite entre 30 dias`() {
        assertEquals("341 MB al día", DataLimit(10.0, GB).dailyLabel())
        assertEquals("17 MB al día", DataLimit(500.0, MB).dailyLabel())
        assertEquals("2 GB al día", DataLimit(60.0, GB).dailyLabel())
        assertNull(DataLimit(500.0, KB).dailyLabel())
    }

    @Test
    fun `solo acepta cantidades mayores que cero`() {
        assertEquals(1.5, parseLimit("1,5")!!, 0.0)
        assertEquals(1.5, parseLimit("1.5")!!, 0.0)
        assertNull(parseLimit("0"))
        assertNull(parseLimit(""))
        assertNull(parseLimit("1,2,3"))
    }
}
