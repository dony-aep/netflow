package com.donyaep.netflow.ui.screens.updates

import com.donyaep.netflow.core.update.UpdateError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

class UpdateErrorTextTest {
    private fun textAt(instant: String, pattern: String = "h:mm a"): String {
        val formatter = DateTimeFormatter.ofPattern(pattern, Locale.US).withZone(ZoneOffset.UTC)
        return UpdateError.RateLimited(Instant.parse(instant)).toText(formatter::format)
    }

    @Test
    fun `la hora se redondea al minuto siguiente`() {
        assertTrue(textAt("2026-12-29T21:59:22Z").endsWith("Vuelve a probar a las 10:00 PM"))
        assertTrue(textAt("2026-12-29T21:59:00Z").endsWith("Vuelve a probar a las 9:59 PM"))
    }

    @Test
    fun `la una va en singular`() {
        assertTrue(textAt("2026-12-29T13:05:00Z").endsWith("a la 1:05 PM"))
        assertTrue(textAt("2026-12-29T01:05:00Z", "HH:mm").endsWith("a la 01:05"))
        assertTrue(textAt("2026-12-29T13:05:00Z", "HH:mm").endsWith("a las 13:05"))
        assertTrue(textAt("2026-12-29T11:05:00Z").endsWith("a las 11:05 AM"))
    }

    @Test
    fun `los demas fallos dicen que hacer`() {
        assertEquals("Revisa tu conexión a internet", UpdateError.Offline.toText { "" })
        assertEquals("GitHub no responde. Prueba en unos minutos", UpdateError.ServerFailure.toText { "" })
    }
}
