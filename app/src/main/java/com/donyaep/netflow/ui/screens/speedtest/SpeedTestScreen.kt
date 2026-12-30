package com.donyaep.netflow.ui.screens.speedtest

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.donyaep.netflow.R
import com.donyaep.netflow.core.monitoring.NetworkType
import com.donyaep.netflow.core.monitoring.TrafficFormatter
import com.donyaep.netflow.core.speedtest.ConnectionIssue
import com.donyaep.netflow.core.speedtest.SpeedTestPhase
import com.donyaep.netflow.core.speedtest.connectionIssue
import com.donyaep.netflow.ui.components.PulseControlHeight
import com.donyaep.netflow.ui.components.PulseDialog
import com.donyaep.netflow.ui.components.PulseSingleShapes
import com.donyaep.netflow.ui.components.StatTile
import com.donyaep.netflow.ui.components.pulseShape
import com.donyaep.netflow.ui.components.rememberCookie12Morph
import com.donyaep.netflow.ui.components.tileShape
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import kotlin.math.ln

private const val MLAB_PRIVACY_URL = "https://www.measurementlab.net/privacy/"

@Composable
fun SpeedTestScreen(
    onNavigateBack: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: SpeedTestViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var askConsent by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Test de velocidad", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(ImageVector.vectorResource(R.drawable.ic_arrow_left), contentDescription = "Volver")
                    }
                },
                actions = {
                    if (state.hasHistory) {
                        FilledTonalIconButton(
                            onClick = onOpenHistory,
                            enabled = !state.isRunning,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                        ) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_history), contentDescription = "Pruebas anteriores")
                        }
                    }
                },
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (state.isRunning) Modifier.keepScreenOn() else Modifier),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Gauge(state)
                Results(state)
                footnote(state)?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (state.error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 20.dp),
                    )
                }
            }
            Button(
                onClick = {
                    when {
                        state.isRunning -> viewModel.stop()
                        state.hasConsent -> viewModel.start()
                        else -> askConsent = true
                    }
                },
                enabled = state.isRunning || state.networkType != NetworkType.None,
                shapes = PulseSingleShapes,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)
                    .height(PulseControlHeight),
            ) {
                Text(
                    text = when {
                        state.isRunning -> "Detener"
                        state.isDone -> "Repetir"
                        else -> "Empezar"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                )
            }
        }
    }

    if (askConsent) {
        ConsentDialog(
            onAccept = {
                askConsent = false
                viewModel.acceptAndStart()
            },
            onDismiss = { askConsent = false },
        )
    }
}

// De 0 a 1 entre 1 Mb/s y 500 Mb/s, en escala logarítmica.
private fun speedLevel(bytesPerSecond: Long): Float {
    val low = 125_000.0
    if (bytesPerSecond <= low) return 0f
    return (ln(bytesPerSecond / low) / ln(500.0)).toFloat().coerceAtMost(1f)
}

/** La velocidad del sentido que se está midiendo, dentro de un anillo con el avance. */
@Composable
private fun Gauge(state: SpeedTestUiState) {
    val cs = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val progress = state.progress
    val uploading = progress?.phase == SpeedTestPhase.Upload
    val speed = when {
        progress == null || progress.phase == SpeedTestPhase.Connecting -> null
        uploading -> progress.uploadBytesPerSecond ?: 0L
        else -> progress.downloadBytesPerSecond
    }
    val target = speed?.let(::speedLevel) ?: 0f
    val level = animateFloatAsState(target, motion.slowSpatialSpec(), label = "speedLevel")
    val ring = animateFloatAsState(progress?.fraction ?: 0f, motion.defaultEffectsSpec(), label = "testFraction")
    val active = if (uploading) cs.tertiaryContainer else cs.primaryContainer
    val content = lerp(cs.onSurface, if (uploading) cs.onTertiaryContainer else cs.onPrimaryContainer, target)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val size = (maxWidth * 0.78f).coerceAtMost(340.dp)
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            if (state.isRunning) {
                val stroke = with(LocalDensity.current) { Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round) }
                val color = if (uploading) cs.tertiary else cs.primary
                if (progress?.phase == SpeedTestPhase.Connecting) {
                    CircularWavyProgressIndicator(
                        modifier = Modifier.matchParentSize(),
                        color = color,
                        stroke = stroke,
                        trackStroke = stroke,
                        wavelength = 48.dp,
                    )
                } else {
                    CircularWavyProgressIndicator(
                        progress = { ring.value },
                        modifier = Modifier.matchParentSize(),
                        color = color,
                        stroke = stroke,
                        trackStroke = stroke,
                        wavelength = 48.dp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(size - 44.dp)
                    .pulseShape(
                        morph = rememberCookie12Morph(),
                        level = { level.value },
                        color = { lerp(cs.surfaceContainerHigh, active, level.value.coerceIn(0f, 1f)) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (speed == null) {
                    IdleLabel(state)
                } else {
                    SpeedLabel(
                        label = if (uploading) "Subida" else "Bajada",
                        icon = if (uploading) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down,
                        speed = TrafficFormatter.formatSpeed(speed, state.useBits),
                        color = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun IdleLabel(state: SpeedTestUiState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            ImageVector.vectorResource(R.drawable.ic_gauge),
            contentDescription = null,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = when {
                state.isRunning -> "Buscando servidor"
                state.networkType == NetworkType.Wifi -> "Por WiFi"
                state.networkType == NetworkType.Mobile -> "Por datos móviles"
                else -> "Sin conexión"
            },
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun SpeedLabel(label: String, icon: Int, speed: String, color: Color) {
    val value = speed.substringBefore(' ')
    val fontSize = when {
        value.length <= 4 -> 72.sp
        value.length == 5 -> 60.sp
        else -> 50.sp
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                ImageVector.vectorResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
            Text(label, style = MaterialTheme.typography.titleMedium, color = color)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = AppCodeFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                lineHeight = fontSize * 1.1f,
                letterSpacing = (-2).sp,
            ),
            color = color,
            maxLines = 1,
        )
        Text(
            text = speed.substringAfter(' '),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
private fun Results(state: SpeedTestUiState) {
    val progress = state.progress
    fun speed(bytesPerSecond: Long?) = bytesPerSecond?.let { TrafficFormatter.formatSpeed(it, state.useBits) } ?: "—"

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_arrow_down),
                label = "Bajada",
                value = speed(progress?.downloadBytesPerSecond),
                shape = tileShape(topStart = true),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_arrow_up),
                label = "Subida",
                value = speed(progress?.uploadBytesPerSecond),
                shape = tileShape(topEnd = true),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_timer),
                label = "Latencia",
                value = progress?.latencyMs?.let { "$it ms" } ?: "—",
                shape = tileShape(bottomStart = true),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = ImageVector.vectorResource(R.drawable.ic_arrow_down_up),
                label = "Datos gastados",
                value = progress?.let { TrafficFormatter.formatBytes(it.transferredBytes) } ?: "—",
                shape = tileShape(bottomEnd = true),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Solo hay texto cuando algo va mal o la prueba va a costar datos. */
private fun footnote(state: SpeedTestUiState): String? = when {
    state.error != null -> state.error
    state.isRunning -> null
    state.progress != null -> when (state.progress.connectionIssue()) {
        ConnectionIssue.SlowDownload -> "Conexión lenta: el vídeo en HD se va a cortar"
        ConnectionIssue.Unstable -> "Conexión inestable: la velocidad cae por momentos"
        ConnectionIssue.HighLatency -> "Latencia alta: habrá retraso en videollamadas y juegos"
        ConnectionIssue.SlowUpload -> "Subida lenta: enviar vídeos va a tardar"
        null -> null
    }
    state.networkType == NetworkType.None -> "Activa el WiFi o los datos móviles"
    state.networkType == NetworkType.Mobile -> "Puede gastar más de 100 MB de tu plan"
    else -> null
}

/** M-Lab exige este permiso antes de la primera prueba: https://www.measurementlab.net/aup/ */
@Composable
private fun ConsentDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    val link = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary))
    PulseDialog(
        title = "Resultados públicos",
        text = buildAnnotatedString {
            append("La prueba usa los servidores de M-Lab, que publica tu dirección IP, la fecha, la hora y las velocidades medidas.\n\n")
            withLink(LinkAnnotation.Url(MLAB_PRIVACY_URL, link)) { append("Política de privacidad de M-Lab") }
        },
        confirmLabel = "Aceptar",
        onConfirm = onAccept,
        onDismiss = onDismiss,
    )
}
