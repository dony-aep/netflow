@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.donyaep.netflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import com.donyaep.netflow.R
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import kotlin.coroutines.coroutineContext

// ─────────────────────────────────────────────────────────────────────────────
// Forma «pulso»
//
// La cifra principal de cada pantalla va dentro de una forma que pasa de casi
// un círculo a una cookie festoneada según un nivel de 0 a 1.
// ─────────────────────────────────────────────────────────────────────────────

private const val DEGREES_PER_SECOND = 360f / 48f

// Casi un círculo, pero con los mismos vértices que la cookie a la que se
// transforma: partiendo de un círculo liso los lóbulos crecían desiguales.
fun calmShape(points: Int): RoundedPolygon =
    RoundedPolygon.star(
        numVerticesPerRadius = points,
        innerRadius = 0.99f,
        rounding = CornerRounding(radius = 0.5f),
    ).normalized()

@Composable
fun rememberCookie12Morph(): Morph = remember { Morph(calmShape(points = 12), MaterialShapes.Cookie12Sided) }

@Composable
fun rememberCookie9Morph(): Morph = remember { Morph(calmShape(points = 9), MaterialShapes.Cookie9Sided) }

/**
 * Dibuja detrás del contenido el [morph] en el punto [level], ajustado al tamaño
 * del composable. [gapColor] añade un trazo que lo separa de lo que tenga debajo.
 */
fun Modifier.pulseShape(
    morph: Morph,
    level: () -> Float,
    color: () -> Color,
    gapColor: Color? = null,
): Modifier = drawWithCache {
    val path = morph.toPath(level())
    path.transform(Matrix().apply { scale(size.width, size.height) })
    path.translate(size.center - path.getBounds().center)
    val gap = Stroke(width = 6.dp.toPx())
    onDrawBehind {
        if (gapColor != null) drawPath(path, gapColor, style = gap)
        drawPath(path, color())
    }
}

/** Para el texto de una forma pequeña: la forma no crece con la letra del sistema y, pasado [max], se saldría. */
@Composable
fun CappedFontScale(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(max)),
        content = content,
    )
}

/**
 * Ángulo que avanza mientras [running], para leerlo dentro de `graphicsLayer`. Obliga a dibujar
 * todos los fotogramas y en un teléfono modesto ocupa un núcleo entero: solo para esperas cortas.
 */
@Composable
fun rememberPulseRotation(running: Boolean): FloatState {
    val rotation = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        // Con las animaciones del sistema desactivadas la forma se queda quieta.
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            rotation.floatValue = (rotation.floatValue + (now - last) / 1e9f * DEGREES_PER_SECOND) % 360f
            last = now
        }
    }
    return rotation
}

// ─────────────────────────────────────────────────────────────────────────────
// Botones conectados de 72 dp al pie de pantalla
// ─────────────────────────────────────────────────────────────────────────────

val PulseControlHeight = 72.dp
val PulseLeadingShapes = ButtonShapes(
    shape = RoundedCornerShape(topStart = 36.dp, bottomStart = 36.dp, topEnd = 12.dp, bottomEnd = 12.dp),
    pressedShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp),
)
val PulseTrailingShapes = IconButtonShapes(
    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 36.dp, bottomEnd = 36.dp),
    pressedShape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp),
)
val PulseSingleShapes = ButtonShapes(
    shape = RoundedCornerShape(36.dp),
    pressedShape = RoundedCornerShape(24.dp),
)

/** Con dos líneas como máximo, la letra se reduce antes que partir una palabra. */
@Composable
fun PulseControlLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
        maxLines = 2,
        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 19.sp, stepSize = 0.5.sp),
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Bloques conectados
//
// Cifras agrupadas en bloques casi pegados. Solo se redondean del todo las
// esquinas que dan al exterior del grupo.
// ─────────────────────────────────────────────────────────────────────────────

fun tileShape(
    topStart: Boolean = false,
    topEnd: Boolean = false,
    bottomStart: Boolean = false,
    bottomEnd: Boolean = false,
): Shape {
    fun corner(outer: Boolean) = if (outer) 24.dp else 6.dp
    return RoundedCornerShape(corner(topStart), corner(topEnd), corner(bottomEnd), corner(bottomStart))
}

@Composable
fun PulseTile(
    shape: Shape,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = shape,
        color = container,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), content = content)
    }
}

/** Bloque con una sola cifra. */
@Composable
fun StatTile(
    icon: ImageVector,
    label: String,
    value: String,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    PulseTile(shape = shape, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppCodeFontFamily),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 16.sp, stepSize = 0.5.sp),
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reparto WiFi / datos móviles
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Barra de dos tramos con su leyenda. [wifiShare] es la parte de WiFi sobre el
 * total, o `null` si aún no hay consumo y solo se muestra la leyenda.
 */
@Composable
fun NetworkSplit(
    wifiShare: Float?,
    wifiLabel: String,
    mobileLabel: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (wifiShare != null) {
            // Un tramo con consumo conserva un mínimo visible; uno sin consumo no se dibuja.
            val hasWifi = wifiShare > 0f
            val hasMobile = wifiShare < 1f
            val wifiWeight = wifiShare.coerceIn(0.04f, 0.96f)
            val wifiEnd = if (hasMobile) 4.dp else 10.dp
            val mobileStart = if (hasWifi) 4.dp else 10.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (hasWifi) {
                    Box(
                        modifier = Modifier
                            .weight(wifiWeight)
                            .fillMaxSize()
                            .background(
                                cs.secondary,
                                RoundedCornerShape(
                                    topStart = 10.dp,
                                    bottomStart = 10.dp,
                                    topEnd = wifiEnd,
                                    bottomEnd = wifiEnd,
                                ),
                            ),
                    )
                }
                if (hasMobile) {
                    Box(
                        modifier = Modifier
                            .weight(1f - wifiWeight)
                            .fillMaxSize()
                            .background(
                                cs.tertiary,
                                RoundedCornerShape(
                                    topStart = mobileStart,
                                    bottomStart = mobileStart,
                                    topEnd = 10.dp,
                                    bottomEnd = 10.dp,
                                ),
                            ),
                    )
                }
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "WiFi $wifiLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.secondary,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = "Móvil $mobileLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.tertiary,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Fila de lista
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Fila [index] de un grupo de [count]. Sin [trailing] lleva una flecha a la derecha. [selected]
 * la marca como la opción elegida del grupo. Dentro de una hoja inferior conviene otro
 * [container], porque el de por defecto se confunde con el fondo. Con [trailingBelow], [trailing] va
 * debajo del título en vez de a su derecha.
 */
@Composable
fun PulseRow(
    onClick: () -> Unit,
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    selected: Boolean = false,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    trailing: @Composable (() -> Unit)? = null,
    trailingBelow: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = container,
            selectedContainerColor = cs.secondaryContainer,
            selectedContentColor = cs.onSecondaryContainer,
            selectedLeadingContentColor = cs.onSecondaryContainer,
            selectedTrailingContentColor = cs.onSecondaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        leadingContent = { Icon(icon, contentDescription = null) },
        supportingContent = supporting?.let { { Text(it) } },
        trailingContent = if (trailingBelow) null else trailing ?: {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = cs.outline,
                modifier = Modifier.size(20.dp),
            )
        },
    ) {
        Column {
            Text(title)
            if (trailingBelow) trailing?.invoke()
        }
    }
}
