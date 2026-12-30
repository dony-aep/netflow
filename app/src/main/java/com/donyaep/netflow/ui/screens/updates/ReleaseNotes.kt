package com.donyaep.netflow.ui.screens.updates

sealed interface NoteLine {
    data class Heading(val text: String) : NoteLine
    data class Bullet(val text: String) : NoteLine
    data class Paragraph(val text: String) : NoteLine
}

private val HEADING = Regex("^#{1,6}\\s+")
private val BULLET = Regex("^[-*•]\\s+")

/** Cubre solo el Markdown que usan las notas de las releases: títulos, listas y código en línea. */
fun parseReleaseNotes(markdown: String): List<NoteLine> = markdown.lineSequence()
    .map { it.trim().replace("`", "") }
    .filter { it.isNotEmpty() }
    .map { line ->
        when {
            HEADING.containsMatchIn(line) -> NoteLine.Heading(line.replaceFirst(HEADING, ""))
            BULLET.containsMatchIn(line) -> NoteLine.Bullet(line.replaceFirst(BULLET, ""))
            else -> NoteLine.Paragraph(line)
        }
    }
    .toList()
