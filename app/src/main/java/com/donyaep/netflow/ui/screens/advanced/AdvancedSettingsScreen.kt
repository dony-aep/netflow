package com.donyaep.netflow.ui.screens.advanced

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.donyaep.netflow.R
import com.donyaep.netflow.core.usage.hasUsageAccess
import com.donyaep.netflow.core.usage.openUsageAccessSettings
import kotlinx.coroutines.launch

@Composable
fun AdvancedSettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var status by remember { mutableStateOf(readAdvancedStatus(context)) }
    var pendingBackgroundLaunch by remember { mutableStateOf(false) }

    // Actualiza el estado en tiempo real cada vez que la app vuelve al primer plano
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = readAdvancedStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Paso 2: ACCESS_BACKGROUND_LOCATION → lleva al usuario a los ajustes de ubicación de la app
    // para que seleccione "Permitir todo el tiempo".
    // `granted` = true solo si eligió esa opción.
    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        status = readAdvancedStatus(context)
        val s = status
        scope.launch {
            val message = when {
                granted && s.locationEnabled ->
                    "Permisos de ubicación actualizados correctamente."
                granted && !s.locationEnabled ->
                    "Permiso concedido. Activa la ubicación del sistema para que se muestre el SSID."
                s.hasLocationPermission ->
                    // Volvió de ajustes pero eligió "Solo mientras se usa la app" u otra opción inferior
                    "Para SSID estable en segundo plano, selecciona \"Permitir todo el tiempo\" en los ajustes de ubicación."
                else ->
                    "Permiso denegado. Puedes habilitarlo en los ajustes del sistema."
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    // Paso 1: ACCESS_FINE_LOCATION → diálogo estándar del sistema.
    // Si se concede y API >= Q, lanza el paso 2 automáticamente.
    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        status = readAdvancedStatus(context)
        when {
            granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !status.hasBackgroundLocationPermission -> {
                pendingBackgroundLaunch = true
            }
            granted -> {
                // API < Q (background implícito) o ya tiene segundo plano → resultado final
                val s = status
                scope.launch {
                    val message = if (s.locationEnabled) {
                        "Permisos de ubicación actualizados correctamente."
                    } else {
                        "Permiso concedido. Activa la ubicación del sistema para que se muestre el SSID."
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
            else -> {
                scope.launch {
                    snackbarHostState.showSnackbar("Permiso denegado. Puedes habilitarlo en los ajustes del sistema.")
                }
            }
        }
    }

    // Encadena el paso 2 desde el scope de composición (no desde dentro del callback de otro launcher)
    LaunchedEffect(pendingBackgroundLaunch) {
        if (pendingBackgroundLaunch) {
            pendingBackgroundLaunch = false
            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Permisos y batería") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item {
                val needsForeground = !status.hasLocationPermission
                val needsBackground = !status.hasBackgroundLocationPermission
                PermissionRow(
                    index = 0,
                    icon = ImageVector.vectorResource(R.drawable.ic_wifi),
                    title = "Nombre de la red WiFi",
                    missing = when {
                        needsForeground -> "Necesita la ubicación."
                        needsBackground -> "Falta permitirla todo el tiempo."
                        !status.locationEnabled -> "La ubicación del teléfono está apagada."
                        else -> null
                    },
                    onActivate = {
                        when {
                            needsForeground ->
                                fineLocationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            needsBackground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                            else -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }
                    },
                )
            }

            item {
                PermissionRow(
                    index = 1,
                    icon = ImageVector.vectorResource(R.drawable.ic_battery_charging),
                    title = "Segundo plano",
                    missing = "Android puede detener el monitoreo."
                        .takeIf { !status.ignoresBatteryOptimizations },
                    onActivate = {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    },
                )
            }

            item {
                PermissionRow(
                    index = 2,
                    icon = ImageVector.vectorResource(R.drawable.ic_activity),
                    title = "Consumo por app",
                    missing = "Necesita el acceso a datos de uso.".takeIf { !status.hasUsageAccess },
                    onActivate = context::openUsageAccessSettings,
                )
            }
        }
    }
}

private const val PERMISSION_ROWS = 3

/** [missing] dice qué falta para que funcione; `null` si ya está todo concedido. */
@Composable
private fun PermissionRow(
    index: Int,
    icon: ImageVector,
    title: String,
    missing: String?,
    onActivate: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(index = index, count = PERMISSION_ROWS),
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(containerColor = cs.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        leadingContent = { Icon(icon, contentDescription = null) },
        supportingContent = missing?.let { { Text(it) } },
        trailingContent = {
            if (missing == null) {
                Icon(
                    ImageVector.vectorResource(R.drawable.ic_circle_check),
                    contentDescription = "Activado",
                    tint = cs.primary,
                )
            } else {
                FilledTonalButton(onClick = onActivate) { Text("Activar") }
            }
        },
    ) {
        Text(title)
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private data class AdvancedStatus(
    val hasLocationPermission: Boolean,
    val hasBackgroundLocationPermission: Boolean,
    val locationEnabled: Boolean,
    val ignoresBatteryOptimizations: Boolean,
    val hasUsageAccess: Boolean,
)

private fun readAdvancedStatus(context: Context): AdvancedStatus {
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val hasBackgroundLocationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        hasLocationPermission
    }
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val powerManager    = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return AdvancedStatus(
        hasLocationPermission             = hasLocationPermission,
        hasBackgroundLocationPermission   = hasBackgroundLocationPermission,
        locationEnabled                   = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            true
        },
        ignoresBatteryOptimizations       = powerManager.isIgnoringBatteryOptimizations(context.packageName),
        hasUsageAccess                    = context.hasUsageAccess(),
    )
}
