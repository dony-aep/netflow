@file:OptIn(ExperimentalMaterial3Api::class)

package com.donyaep.netflow.ui.screens.history

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.donyaep.netflow.R
import com.donyaep.netflow.core.usage.openAppInfo
import com.donyaep.netflow.core.usage.openUsageAccessSettings
import com.donyaep.netflow.ui.components.PulseRow
import com.donyaep.netflow.ui.components.PulseSingleShapes
import com.donyaep.netflow.ui.components.PulseTile
import com.donyaep.netflow.ui.components.tileShape
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ── Fila «ahora» ──────────────────────────────────────────────────────────────
private const val LIVE_TITLE = "Apps gastando internet ahora"

/** Resumen de las apps que usan la red en este momento. Al tocarla se abre la lista. */
@Composable
fun LiveAppsRow(state: AppUsageUiState, onClick: () -> Unit) {
    val ready = state as? AppUsageUiState.Ready
    val items = ready?.items.orEmpty()
    PulseRow(
        onClick = onClick,
        index = 0,
        count = 1,
        icon = ImageVector.vectorResource(R.drawable.ic_activity),
        title = LIVE_TITLE,
        supporting = when (state) {
            AppUsageUiState.NoAccess -> "Falta un permiso para verlas."
            is AppUsageUiState.Loading ->
                state.today?.let { "Hoy, sobre todo ${it.items[0].name}" } ?: "Midiendo…"
            is AppUsageUiState.Ready -> when (items.size) {
                0 -> "Ninguna app en este momento."
                1 -> "${state.totalLabel} · ${items[0].name}"
                else -> "${state.totalLabel} · ${items[0].name} y ${items.size - 1} más"
            }
        },
    )
}

// ── Hoja «ahora» ──────────────────────────────────────────────────────────────

@Composable
fun LiveAppsSheet(state: AppUsageUiState, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                LIVE_TITLE,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Bajada y subida juntas. Se actualiza cada 15 segundos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(20.dp))
            AppUsageContent(
                state = state,
                loadingText = "La primera lectura tarda unos 15 segundos.",
                emptyText = "Ninguna app está gastando internet ahora mismo.",
            )
            (state as? AppUsageUiState.Loading)?.today?.let { today ->
                Text(
                    "Hasta entonces, lo de hoy",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
                )
                AppUsageContent(state = today, loadingText = "", emptyText = "")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Lista de apps ─────────────────────────────────────────────────────────────

@Composable
fun AppUsageContent(state: AppUsageUiState, loadingText: String, emptyText: String) {
    val cs = MaterialTheme.colorScheme
    when (state) {
        AppUsageUiState.NoAccess -> UsageAccessRequest()
        is AppUsageUiState.Loading ->
            Text(loadingText, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        is AppUsageUiState.Ready -> if (state.items.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                state.items.forEachIndexed { index, item ->
                    val first = index == 0
                    val last = index == state.items.lastIndex
                    PulseTile(
                        shape = tileShape(topStart = first, topEnd = first, bottomStart = last, bottomEnd = last),
                        container = cs.surfaceContainerHigh,
                    ) {
                        AppUsageRow(item)
                    }
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    Text(
                        "En esta versión de Android solo se puede leer el consumo por WiFi de cada app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(item: AppUsageItem) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon(item.packageName)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = item.valueLabel,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AppCodeFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(cs.surfaceContainerHighest, CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(item.share.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .background(cs.primary, CircleShape),
                )
            }
            Text(item.networkLabel, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun AppIcon(packageName: String?) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 40.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = packageName?.let { name ->
            withContext(Dispatchers.IO) {
                // La app puede haberse desinstalado desde que se leyó la lista.
                runCatching { context.packageManager.getApplicationIcon(name) }
                    .getOrNull()
                    ?.toBitmap(sizePx, sizePx)
                    ?.asImageBitmap()
            }
        }
    }
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.size(40.dp)) }
        if (packageName == null) {
            Icon(
                ImageVector.vectorResource(R.drawable.ic_package),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

// ── Permiso ───────────────────────────────────────────────────────────────────

@Composable
private fun UsageAccessRequest() {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Para saber cuánto consume cada app, activa NetFlow en «Acceso a datos de uso». La información no sale del teléfono.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        Button(
            onClick = context::openUsageAccessSettings,
            shapes = PulseSingleShapes,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text("Abrir los ajustes de acceso")
        }
        // Desde Android 15 este acceso queda bloqueado en las apps instaladas con un APK.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            Text(
                "Si Android no te deja activarlo, abre la información de la app, toca el menú ⋮ y elige «Permitir ajustes restringidos».",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            TextButton(onClick = context::openAppInfo) { Text("Información de la app") }
        }
    }
}
