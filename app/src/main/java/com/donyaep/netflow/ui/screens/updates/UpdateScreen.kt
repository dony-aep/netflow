package com.donyaep.netflow.ui.screens.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.donyaep.netflow.R
import com.donyaep.netflow.core.update.GitHubUpdateService
import com.donyaep.netflow.core.update.ReleaseInfo
import com.donyaep.netflow.core.update.UpdateCheckStatus
import com.donyaep.netflow.core.update.UpdateError
import com.donyaep.netflow.ui.components.CappedFontScale
import com.donyaep.netflow.ui.components.PulseControlHeight
import com.donyaep.netflow.ui.components.PulseControlLabel
import com.donyaep.netflow.ui.components.PulseLeadingShapes
import com.donyaep.netflow.ui.components.PulseSingleShapes
import com.donyaep.netflow.ui.components.PulseTrailingShapes
import com.donyaep.netflow.ui.components.pulseShape
import com.donyaep.netflow.ui.components.rememberCookie12Morph
import com.donyaep.netflow.ui.components.rememberCookie9Morph
import com.donyaep.netflow.ui.components.rememberPulseRotation
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import java.util.Date

@Composable
fun UpdateScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
    viewModel: UpdateViewModel = viewModel(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val release = state.releaseInfo.takeIf { !state.isChecking && state.status == UpdateCheckStatus.UpdateAvailable }
    val error = state.error.takeIf { !state.isChecking }
    // La página de GitHub no tiene el límite de consultas de su API.
    val webLabel = when {
        release != null -> "Descargar en GitHub"
        error is UpdateError.RateLimited -> "Ver en GitHub"
        else -> null
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Actualizaciones") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(ImageVector.vectorResource(R.drawable.ic_arrow_left), contentDescription = "Volver")
                    }
                },
                windowInsets = WindowInsets(0),
                scrollBehavior = scrollBehavior,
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
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState()),
            ) {
                UpdateHero(state = state, release = release, failed = error != null)

                Column(
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    error?.let {
                        Text(
                            text = it.toText { instant -> DateFormat.getTimeFormat(context).format(Date.from(instant)) },
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.error,
                        )
                    }
                    release?.let { ReleaseDetails(release = it) }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (webLabel != null) {
                    Button(
                        onClick = { openExternalUrl(context, GitHubUpdateService.RELEASES_URL) },
                        shapes = PulseLeadingShapes,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = PulseControlHeight),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                if (release != null) R.drawable.ic_download else R.drawable.ic_external_link,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        PulseControlLabel(webLabel)
                    }
                    FilledTonalIconButton(
                        onClick = viewModel::checkForUpdates,
                        shapes = PulseTrailingShapes,
                        modifier = Modifier
                            .width(PulseControlHeight)
                            .fillMaxHeight(),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_refresh_cw),
                            contentDescription = "Buscar de nuevo",
                            modifier = Modifier.size(26.dp),
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = viewModel::checkForUpdates,
                        enabled = !state.isChecking,
                        shapes = PulseSingleShapes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = PulseControlHeight),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_refresh_cw),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        PulseControlLabel(if (state.isChecking) "Buscando…" else "Buscar de nuevo")
                    }
                }
            }
        }
    }
}

// ── Hero ──────────────────────────────────────────────────────────────────────
// La versión va dentro de la forma: lisa cuando la app está al día, girando
// mientras busca y festoneada cuando hay una versión nueva, que desplaza la
// instalada a la forma pequeña.
@Composable
private fun UpdateHero(state: UpdateUiState, release: ReleaseInfo?, failed: Boolean) {
    val cs = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val checking = state.isChecking || state.status == null

    val level by animateFloatAsState(
        targetValue = when {
            release != null -> 1f
            checking -> 0.45f
            else -> 0f
        },
        animationSpec = motionScheme.slowSpatialSpec(),
        label = "updateLevel",
    )
    val container by animateColorAsState(
        targetValue = when {
            release != null -> cs.primaryContainer
            failed -> cs.errorContainer
            else -> cs.surfaceContainerHigh
        },
        animationSpec = motionScheme.slowEffectsSpec(),
        label = "updateContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            release != null -> cs.onPrimaryContainer
            failed -> cs.onErrorContainer
            else -> cs.onSurface
        },
        animationSpec = motionScheme.slowEffectsSpec(),
        label = "updateContent",
    )
    val rotation = rememberPulseRotation(running = checking)

    val label: String
    val version: String
    when {
        checking -> {
            label = "Buscando…"
            version = "v${state.currentVersion}"
        }
        release != null -> {
            label = "Versión nueva"
            version = "v${release.version}"
        }
        failed -> {
            label = "No se pudo comprobar"
            version = "v${state.currentVersion}"
        }
        else -> {
            label = "Estás al día"
            version = "v${state.currentVersion}"
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        val big = (maxWidth * 0.78f).coerceAtMost(320.dp)
        val small = big * 0.44f
        // Sola, la forma grande va centrada; con la pequeña, el par ocupa el centro.
        val start by animateDpAsState(
            targetValue = if (release != null) (maxWidth - big * 0.727f - small) / 2 else (maxWidth - big) / 2,
            animationSpec = motionScheme.defaultSpatialSpec(),
            label = "updateStart",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(big * 0.773f + small),
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(start.roundToPx(), 0) }
                    .size(big),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { rotationZ = rotation.floatValue }
                        .pulseShape(morph = rememberCookie12Morph(), level = { level }, color = { container }),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = content,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    val fontSize = when {
                        version.length <= 6 -> 60.sp
                        version.length == 7 -> 52.sp
                        else -> 44.sp
                    }
                    Text(
                        text = version,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = AppCodeFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.14f,
                            letterSpacing = (-2.5).sp,
                        ),
                        color = content,
                        maxLines = 1,
                    )
                }
            }

            AnimatedVisibility(
                visible = release != null,
                enter = scaleIn(animationSpec = motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
                exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                modifier = Modifier.offset { IntOffset((start + big * 0.727f).roundToPx(), (big * 0.773f).roundToPx()) },
            ) {
                Box(
                    modifier = Modifier
                        .size(small)
                        .pulseShape(
                            morph = rememberCookie9Morph(),
                            level = { 0.4f },
                            color = { cs.surfaceContainerHighest },
                            gapColor = cs.background,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    CappedFontScale(max = small / 100.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Tienes la", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Text(
                                text = "v${state.currentVersion}",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AppCodeFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseDetails(release: ReleaseInfo) {
    val cs = MaterialTheme.colorScheme
    val facts = listOfNotNull(
        release.publishedAtFormatted.takeIf { it.isNotBlank() }?.let { "Publicada el $it" },
        release.apkSizeFormatted.takeIf { it.isNotBlank() },
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Qué trae la v${release.version}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (facts.isNotEmpty()) {
            Text(
                text = facts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
        parseReleaseNotes(release.releaseNotes).forEach { NoteLineText(it) }
    }
}

@Composable
private fun NoteLineText(line: NoteLine) {
    val cs = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyMedium
    when (line) {
        is NoteLine.Heading -> Text(
            text = line.text,
            style = MaterialTheme.typography.titleSmall,
            color = cs.primary,
            modifier = Modifier
                .padding(top = 12.dp)
                .semantics { heading() },
        )
        is NoteLine.Bullet -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "•", style = body, color = cs.onSurfaceVariant)
            Text(text = line.text, style = body, color = cs.onSurfaceVariant)
        }
        is NoteLine.Paragraph -> Text(text = line.text, style = body, color = cs.onSurfaceVariant)
    }
}

private fun openExternalUrl(context: Context, url: String) {
    context.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
