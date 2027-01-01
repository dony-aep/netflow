package com.donyaep.netflow.ui.screens.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.donyaep.netflow.R
import com.donyaep.netflow.data.model.ThemeMode
import com.donyaep.netflow.data.model.displayName
import com.donyaep.netflow.ui.components.CappedFontScale
import com.donyaep.netflow.ui.components.pulseShape
import com.donyaep.netflow.ui.components.rememberCookie12Morph
import com.donyaep.netflow.ui.components.rememberCookie9Morph
import com.donyaep.netflow.ui.theme.netFlowColorScheme

private val PreviewWidth = 66.dp
private val PreviewHeight = 100.dp
private val TileSpacing = 8.dp
private val TilePadding = 8.dp

// «Automático», la etiqueta más larga, mide 77 dp con la letra del sistema al 100 %.
private val LongestLabelWidth = 80.dp

/** Los tres temas con una miniatura de Inicio en cada uno. El elegido se aplica al tocarlo. */
@Composable
fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val light = netFlowColorScheme(darkTheme = false)
    val dark = netFlowColorScheme(darkTheme = true)
    BoxWithConstraints {
        val count = ThemeMode.entries.size
        val labelWidth = (maxWidth - TileSpacing * (count - 1)) / count - TilePadding * 2
        // El mismo tope en las tres tarjetas, para que sus etiquetas queden del mismo tamaño.
        CappedFontScale(max = labelWidth / LongestLabelWidth) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(TileSpacing),
            ) {
                ThemeMode.entries.forEach { mode ->
                    ThemeTile(
                        mode = mode,
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        light = light,
                        dark = dark,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeTile(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    light: ColorScheme,
    dark: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 30.dp else 16.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "themeTileCorner",
    )
    // El color no se anima: al cambiar de tema, la tarjeta pasa al color nuevo en el mismo
    // cuadro que el resto de la pantalla, en vez de arrastrar el del tema anterior.
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (selected) cs.primaryContainer else cs.surfaceContainer,
        contentColor = if (selected) cs.onPrimaryContainer else cs.onSurface,
        modifier = modifier
            .height(164.dp)
            .semantics { role = Role.RadioButton },
    ) {
        Box {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = TilePadding, end = TilePadding, top = 14.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                ThemePreview(mode, light, dark)
                Text(
                    text = mode.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                        .background(cs.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = cs.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/** Triángulo inferior derecho: «Automático» enseña el tema oscuro en esa mitad. */
private val LowerRightTriangle = GenericShape { size, _ ->
    moveTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun ThemePreview(mode: ThemeMode, light: ColorScheme, dark: ColorScheme) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .size(PreviewWidth, PreviewHeight)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        when (mode) {
            ThemeMode.Light -> MiniHome(light)
            ThemeMode.Dark -> MiniHome(dark)
            ThemeMode.System -> {
                MiniHome(light)
                Box(Modifier.clip(LowerRightTriangle)) { MiniHome(dark) }
            }
        }
    }
}

/** Inicio en miniatura: las dos formas de velocidad, el reparto WiFi/móvil y el botón de abajo. */
@Composable
private fun MiniHome(scheme: ColorScheme) {
    val bigMorph = rememberCookie12Morph()
    val smallMorph = rememberCookie9Morph()
    Box(
        modifier = Modifier
            .size(PreviewWidth, PreviewHeight)
            .background(scheme.background),
    ) {
        MiniBlock(scheme.onSurface, x = 7.dp, y = 7.dp, w = 18.dp, h = 4.dp)
        Box(
            Modifier
                .offset(7.dp, 16.dp)
                .size(38.dp)
                .pulseShape(morph = bigMorph, level = { 1f }, color = { scheme.primaryContainer }),
        )
        Box(
            Modifier
                .offset(37.dp, 40.dp)
                .size(20.dp)
                .pulseShape(
                    morph = smallMorph,
                    level = { 1f },
                    color = { scheme.tertiaryContainer },
                ),
        )
        MiniBlock(scheme.onPrimaryContainer, x = 18.dp, y = 32.dp, w = 16.dp, h = 6.dp)
        MiniBlock(scheme.secondary, x = 7.dp, y = 67.dp, w = 34.dp, h = 6.dp)
        MiniBlock(scheme.tertiary, x = 42.dp, y = 67.dp, w = 17.dp, h = 6.dp)
        MiniBlock(scheme.primary, x = 7.dp, y = 81.dp, w = 38.dp, h = 12.dp, radius = 6.dp)
        MiniBlock(scheme.secondaryContainer, x = 47.dp, y = 81.dp, w = 12.dp, h = 12.dp, radius = 6.dp)
    }
}

@Composable
private fun MiniBlock(color: Color, x: Dp, y: Dp, w: Dp, h: Dp, radius: Dp = 3.dp) {
    Box(
        Modifier
            .offset(x, y)
            .size(w, h)
            .background(color, RoundedCornerShape(radius)),
    )
}
