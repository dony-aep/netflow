@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.donyaep.netflow.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.graphics.shapes.Morph
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.donyaep.netflow.R
import com.donyaep.netflow.core.monitoring.NetFlowMonitorServiceController
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.ui.components.CappedFontScale
import com.donyaep.netflow.ui.components.NetworkSplit
import com.donyaep.netflow.ui.components.PulseControlHeight
import com.donyaep.netflow.ui.components.PulseControlLabel
import com.donyaep.netflow.ui.components.PulseDialog
import com.donyaep.netflow.ui.components.PulseLeadingShapes
import com.donyaep.netflow.ui.components.PulseTile
import com.donyaep.netflow.ui.components.PulseTrailingShapes
import com.donyaep.netflow.ui.components.StatTile
import com.donyaep.netflow.ui.components.calmShape
import com.donyaep.netflow.ui.components.pulseShape
import com.donyaep.netflow.ui.components.rememberCookie12Morph
import com.donyaep.netflow.ui.components.rememberCookie9Morph
import com.donyaep.netflow.ui.components.tileShape
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import kotlin.math.abs
import kotlin.math.ln

// ─────────────────────────────────────────────────────────────────────────────
// Route entry point
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun HomeRoute(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingStart = remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingStart.value) {
            NetFlowMonitorServiceController.start(context)
        } else if (!granted) {
            Toast.makeText(
                context,
                "Se necesita permiso de notificaciones para el monitoreo en primer plano.",
                Toast.LENGTH_LONG,
            ).show()
        }
        pendingStart.value = false
    }

    LaunchedEffect(Unit) {
        if (!viewModel.consumeAutoStart()) return@LaunchedEffect
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NetFlowMonitorServiceController.start(context)
        } else {
            pendingStart.value = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    HomeScreen(
        state = uiState,
        modifier = modifier,
        onStartMonitoring = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                NetFlowMonitorServiceController.start(context)
            } else {
                pendingStart.value = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onStopMonitoring = { NetFlowMonitorServiceController.stop(context) },
        onResetToday = {
            viewModel.resetTodayUsage()
            NetFlowMonitorServiceController.resetToday(context)
        },
        onOpenHistory = onOpenHistory,
        onOpenSettings = onOpenSettings,
        onOpenSpeedTest = onOpenSpeedTest,
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Screen
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun HomeScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onStartMonitoring: () -> Unit,
    onStopMonitoring: () -> Unit,
    onResetToday: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSpeedTest: () -> Unit,
) {
    val showConfirmReset = remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "NetFlow",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                subtitle = {
                    Text(
                        text = if (state.isMonitoring) state.connectionLabel else "Monitoreo en pausa",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = { HomeActions(onOpenHistory = onOpenHistory, onOpenSettings = onOpenSettings) },
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                PulseHero(state = state, onOpenSpeedTest = onOpenSpeedTest)
                UsageSection(state = state)
                Spacer(Modifier.height(8.dp))
            }

            ServiceControlSection(
                state = state,
                onStartMonitoring = onStartMonitoring,
                onStopMonitoring = onStopMonitoring,
                onResetToday = { showConfirmReset.value = true },
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            )
        }
    }

    if (showConfirmReset.value) {
        PulseDialog(
            title = "¿Reiniciar el día?",
            text = AnnotatedString(
                "Se borra el consumo de hoy, también el que cuenta para el límite. No se puede deshacer.",
            ),
            confirmLabel = "Reiniciar",
            onConfirm = {
                showConfirmReset.value = false
                onResetToday()
            },
            onDismiss = { showConfirmReset.value = false },
            destructive = true,
        )
    }
}

/** Al pulsar uno, se ensancha y el otro le cede el sitio. */
@Composable
private fun HomeActions(onOpenHistory: () -> Unit, onOpenSettings: () -> Unit) {
    ButtonGroup(
        // Los dos caben siempre, así que nunca hay botones ocultos que ofrecer en un menú.
        overflowIndicator = {},
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(end = 8.dp),
    ) {
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                HomeAction(
                    onClick = onOpenHistory,
                    icon = ImageVector.vectorResource(R.drawable.ic_history),
                    label = "Historial",
                    interactionSource = interactionSource,
                    modifier = Modifier.animateWidth(interactionSource),
                )
            },
            menuContent = {},
        )
        customItem(
            buttonGroupContent = {
                val interactionSource = remember { MutableInteractionSource() }
                HomeAction(
                    onClick = onOpenSettings,
                    icon = ImageVector.vectorResource(R.drawable.ic_settings),
                    label = "Ajustes",
                    interactionSource = interactionSource,
                    modifier = Modifier.animateWidth(interactionSource),
                )
            },
            menuContent = {},
        )
    }
}

@Composable
private fun HomeAction(
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        interactionSource = interactionSource,
        modifier = modifier.size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
    ) {
        Icon(icon, contentDescription = label)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1 · Pulso
//
// La bajada vive en una forma grande que se festonea cuanto más tráfico hay; la
// subida, en una pequeña que se le solapa. Sin conexión la grande pasa a una
// forma de cuatro lados en color de error.
// ─────────────────────────────────────────────────────────────────────────────

private const val CALM_BYTES_PER_SECOND = 2_000.0
private const val BUSY_BYTES_PER_SECOND = 2_000_000.0

// 0 con la red parada y 1 desde unos 2 MB/s. La escala es logarítmica para que
// navegar y ver vídeo se distingan aunque estén a órdenes de magnitud.
private fun activityLevel(bytesPerSecond: Long): Float {
    if (bytesPerSecond <= CALM_BYTES_PER_SECOND) return 0f
    val level = ln(bytesPerSecond / CALM_BYTES_PER_SECOND) / ln(BUSY_BYTES_PER_SECOND / CALM_BYTES_PER_SECOND)
    return level.toFloat().coerceAtMost(1f)
}

@Composable
private fun PulseHero(state: HomeUiState, onOpenSpeedTest: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    // Con el servicio parado el tipo de red también llega como None; eso es pausa, no un corte.
    val offline = state.isMonitoring && state.networkType == NetworkType.None
    val isLive = state.isMonitoring && !offline

    // Un solo eje para la forma grande: de 0 a 1 es la actividad de bajada y de
    // 0 a -1 la pérdida de conexión. Así el cambio siempre pasa por el círculo.
    val downloadTarget = when {
        offline -> -1f
        isLive -> activityLevel(state.downloadBytesPerSecond)
        else -> 0f
    }
    val uploadTarget = if (isLive) activityLevel(state.uploadBytesPerSecond) else 0f
    // Los valores animados se leen solo al dibujar: leerlos aquí recompondría todo el bloque en
    // cada fotograma. El texto toma su color del valor final.
    val downloadAxis = animateFloatAsState(
        targetValue = downloadTarget,
        animationSpec = motionScheme.slowSpatialSpec(),
        label = "downloadAxis",
    )
    val uploadLevel = animateFloatAsState(
        targetValue = uploadTarget,
        animationSpec = motionScheme.slowSpatialSpec(),
        label = "uploadLevel",
    )

    val downloadMorph = rememberCookie12Morph()
    val offlineMorph = remember { Morph(calmShape(points = 12), MaterialShapes.Cookie4Sided) }
    val uploadMorph = rememberCookie9Morph()

    val showOfflineMorph by remember { derivedStateOf { downloadAxis.value < 0f } }
    val bigContent = when {
        offline -> cs.onErrorContainer
        else -> lerp(cs.onSurface, cs.onPrimaryContainer, downloadTarget)
    }
    val smallContent = lerp(cs.onSurface, cs.onTertiaryContainer, uploadTarget)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        val big = (maxWidth * 0.76f).coerceAtMost(340.dp)
        val small = big * 0.475f
        val start = (maxWidth - big * 0.6625f - small) / 2

        HeroLayout(
            freeWidth = start + big * 0.6625f,
            action = {
                FilledTonalButton(
                    onClick = onOpenSpeedTest,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight, hasStartIcon = true),
                ) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.ic_gauge),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Probar velocidad")
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(big * 0.744f + small),
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = start)
                        .size(big),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pulseShape(
                                morph = if (showOfflineMorph) offlineMorph else downloadMorph,
                                level = { abs(downloadAxis.value) },
                                color = {
                                    val axis = downloadAxis.value.coerceIn(-1f, 1f)
                                    val active = if (axis < 0f) cs.errorContainer else cs.primaryContainer
                                    lerp(cs.surfaceContainerHigh, active, abs(axis))
                                },
                            ),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isLive) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_down),
                                    contentDescription = null,
                                    tint = bigContent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = when {
                                    offline -> "Sin conexión"
                                    isLive -> "Bajando"
                                    else -> "En pausa"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = bigContent,
                            )
                        }
                        val downloadValue = state.downloadSpeedValue
                        val fontSize = when {
                            downloadValue.length <= 3 -> 96.sp
                            downloadValue.length == 4 -> 80.sp
                            downloadValue.length == 5 -> 64.sp
                            else -> 54.sp
                        }
                        Text(
                            text = downloadValue,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = AppCodeFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = fontSize,
                                lineHeight = fontSize * 1.08f,
                                letterSpacing = (-3).sp,
                            ),
                            color = bigContent,
                            maxLines = 1,
                        )
                        Text(
                            text = state.downloadSpeedUnit,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = bigContent,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = start + big * 0.6625f, y = big * 0.744f)
                        .size(small),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pulseShape(
                                morph = uploadMorph,
                                level = { uploadLevel.value },
                                color = {
                                    lerp(cs.surfaceContainerHighest, cs.tertiaryContainer, uploadLevel.value.coerceIn(0f, 1f))
                                },
                                gapColor = cs.background,
                            ),
                    )
                    CappedFontScale(max = small / 87.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_up),
                                    contentDescription = null,
                                    tint = smallContent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Subiendo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = smallContent,
                                )
                            }
                            val uploadValue = state.uploadSpeedValue
                            val fontSize = when {
                                uploadValue.length <= 4 -> 34.sp
                                uploadValue.length == 5 -> 28.sp
                                else -> 24.sp
                            }
                            Text(
                                text = uploadValue,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = AppCodeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSize,
                                    lineHeight = fontSize * 1.18f,
                                    letterSpacing = (-1).sp,
                                ),
                                color = smallContent,
                                maxLines = 1,
                            )
                            Text(
                                text = state.uploadSpeedUnit,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = smallContent,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Coloca [action] en la esquina inferior izquierda que [shapes] deja libre, de [freeWidth] de ancho.
 * Con el texto del sistema grande no cabe ahí y pasa debajo de las formas.
 */
@Composable
private fun HeroLayout(
    freeWidth: Dp,
    action: @Composable () -> Unit,
    shapes: @Composable () -> Unit,
) {
    Layout(contents = listOf(action, shapes)) { (actionMeasurables, shapesMeasurables), constraints ->
        val margin = 16.dp.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val actionPlaceable = actionMeasurables.single().measure(
            loose.copy(maxWidth = (constraints.maxWidth - margin * 2).coerceAtLeast(0)),
        )
        val shapesPlaceable = shapesMeasurables.single().measure(loose)
        // La burbuja es redonda: 2 dp dentro de su recuadro el botón todavía no la toca.
        val fitsBeside = margin + actionPlaceable.width <= (freeWidth + 2.dp).roundToPx()
        val height = shapesPlaceable.height +
            if (fitsBeside) 0 else 8.dp.roundToPx() + actionPlaceable.height
        layout(constraints.maxWidth, height) {
            actionPlaceable.placeRelative(margin, height - actionPlaceable.height)
            shapesPlaceable.placeRelative(0, 0)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2 · Consumo
//
// Un grupo de bloques conectados: el total de hoy con su reparto entre WiFi y
// datos móviles, lo bajado y lo subido, y el avance hacia el límite si lo hay.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun UsageSection(state: HomeUiState) {
    val hasLimit = state.dataLimitEnabled && state.dataLimitBytes > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        PulseTile(
            shape = tileShape(topStart = true, topEnd = true),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Hoy", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = state.todayTotalLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = AppCodeFontFamily,
                        letterSpacing = (-1).sp,
                    ),
                    fontWeight = FontWeight.Bold,
                )
            }
            NetworkSplit(
                wifiShare = if (state.todayTotalBytes > 0L) {
                    state.todayWifiBytes.toFloat() / state.todayTotalBytes
                } else {
                    null
                },
                wifiLabel = state.todayWifiLabel,
                mobileLabel = state.todayMobileLabel,
            )
        }

        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_arrow_down),
                label = "Bajado",
                value = state.todayDownloadLabel,
                shape = tileShape(bottomStart = !hasLimit),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_arrow_up),
                label = "Subido",
                value = state.todayUploadLabel,
                shape = tileShape(bottomEnd = !hasLimit),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        if (hasLimit) LimitTile(state)
    }
}

@Composable
private fun LimitTile(state: HomeUiState) {
    val cs = MaterialTheme.colorScheme
    val progress = (state.cycleMobileBytes.toFloat() / state.dataLimitBytes).coerceIn(0f, 1f)
    val nearLimit = progress > 0.80f
    PulseTile(
        shape = tileShape(bottomStart = true, bottomEnd = true),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Límite móvil",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = "${state.cycleMobileLabel} de ${state.dataLimitSummary}",
                style = MaterialTheme.typography.labelLarge,
                color = if (nearLimit) cs.error else cs.onSurface,
            )
        }
        LinearWavyProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = if (nearLimit) cs.error else cs.primary,
            trackColor = if (nearLimit) cs.errorContainer else cs.surfaceContainerHighest,
            // Con la onda en movimiento Inicio dibujaría todos los fotogramas sin parar.
            waveSpeed = 0.dp,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3 · Control del servicio
//
// Dos botones conectados a todo el ancho: iniciar o detener el monitoreo y
// reiniciar los contadores del día.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ServiceControlSection(
    state: HomeUiState,
    onStartMonitoring: () -> Unit,
    onStopMonitoring: () -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current

    Row(
        // Los dos botones comparten alto: el de texto crece con el tamaño de letra del sistema.
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (state.isMonitoring) onStopMonitoring() else onStartMonitoring()
            },
            shapes = PulseLeadingShapes,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PulseControlHeight),
        ) {
            // Animación de icono + etiqueta al cambiar el estado de monitoreo
            AnimatedContent(
                targetState = state.isMonitoring,
                transitionSpec = {
                    (slideInVertically(animationSpec = motionScheme.fastEffectsSpec()) { -it / 3 } +
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                        (slideOutVertically(animationSpec = motionScheme.fastEffectsSpec()) { it / 3 } +
                            fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
                },
                label = "ctaContent",
            ) { monitoring ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (monitoring) ImageVector.vectorResource(R.drawable.ic_square) else ImageVector.vectorResource(R.drawable.ic_play),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    PulseControlLabel(if (monitoring) "Detener monitoreo" else "Iniciar monitoreo")
                }
            }
        }
        FilledTonalIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onResetToday()
            },
            shapes = PulseTrailingShapes,
            modifier = Modifier
                .width(PulseControlHeight)
                .fillMaxHeight(),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_rotate_ccw),
                contentDescription = "Reiniciar contadores del día",
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
