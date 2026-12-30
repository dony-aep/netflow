package com.donyaep.netflow.ui.screens.updates

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {
    @Test
    fun `los titulos y las listas pierden sus simbolos`() {
        val notes = "### Añadido\r\n\r\n- Test de velocidad.\r\n- Política, en `PRIVACY.md`.\r\n\r\n### Corregido\r\n\r\n- Un fallo.\r\n"

        assertEquals(
            listOf(
                NoteLine.Heading("Añadido"),
                NoteLine.Bullet("Test de velocidad."),
                NoteLine.Bullet("Política, en PRIVACY.md."),
                NoteLine.Heading("Corregido"),
                NoteLine.Bullet("Un fallo."),
            ),
            parseReleaseNotes(notes),
        )
    }

    @Test
    fun `el resto del texto queda como parrafo`() {
        assertEquals(
            listOf(NoteLine.Paragraph("Arregla el nº #12 - y nada más."), NoteLine.Bullet("Punto")),
            parseReleaseNotes("Arregla el nº #12 - y nada más.\n• Punto"),
        )
    }

    @Test
    fun `unas notas vacias no muestran nada`() {
        assertEquals(emptyList<NoteLine>(), parseReleaseNotes(" \n\n"))
    }
}
