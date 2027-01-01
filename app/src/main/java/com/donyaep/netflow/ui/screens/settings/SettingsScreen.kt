@file:OptIn(ExperimentalMaterial3Api::class)

package com.donyaep.netflow.ui.screens.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.donyaep.netflow.R
import com.donyaep.netflow.core.monitoring.NetFlowMonitorServiceController
import com.donyaep.netflow.data.model.SpeedUnit
import com.donyaep.netflow.data.model.displayName
import com.donyaep.netflow.ui.components.PulseDialog
import com.donyaep.netflow.ui.components.PulseRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    val settings by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDataLimitSheet by remember { mutableStateOf(false) }
    var showCloseDialog    by remember { mutableStateOf(false) }
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState()
    // Los componentes de Material funden sus colores, así que al cambiar de tema las filas se
    // quedaban un momento en el anterior. Con la clave se crean de nuevo ya con los del nuevo.
    key(MaterialTheme.colorScheme.background) {
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text("Ajustes", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(ImageVector.vectorResource(R.drawable.ic_arrow_left), contentDescription = "Volver")
                        }
                    },
                    windowInsets = WindowInsets(0),
                    scrollBehavior = scrollBehavior,
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0),
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {

                // ── 1. Tema ───────────────────────────────────────────────────
                item {
                    SettingsSection(title = "Tema") {
                        ThemePicker(selected = settings.themeMode, onSelect = viewModel::setThemeMode)
                    }
                }

                // ── 2. Medición ──────────────────────────────────────────────
                item {
                    val limitLabel = "${formatLimit(settings.dataLimitValue)} ${settings.dataLimitUnit.name}"
                    SettingsSection(title = "Medición y límite de datos") {
                        PulseRow(
                            onClick = {
                                viewModel.setSpeedUnit(SpeedUnit.entries.first { it != settings.speedUnit })
                            },
                            index = 0,
                            count = 3,
                            icon = ImageVector.vectorResource(R.drawable.ic_gauge),
                            title = "Velocidad en",
                            trailing = {
                                SpeedUnitSelector(selected = settings.speedUnit, onSelect = viewModel::setSpeedUnit)
                            },
                            // Con la letra grande, el selector deja al título sin sitio y parte «Velocidad».
                            trailingBelow = LocalDensity.current.fontScale > 1.2f,
                        )
                        PulseRow(
                            onClick = viewModel::toggleHideOnLockscreen,
                            index = 1,
                            count = 3,
                            icon = ImageVector.vectorResource(R.drawable.ic_lock),
                            title = "Ocultar al bloquear",
                            trailing = { Switch(checked = settings.hideOnLockscreen, onCheckedChange = null) },
                        )
                        PulseRow(
                            onClick = {
                                if (!settings.dataLimitEnabled) viewModel.toggleDataLimitEnabled()
                                showDataLimitSheet = true
                            },
                            index = 2,
                            count = 3,
                            icon = ImageVector.vectorResource(R.drawable.ic_bell),
                            title = "Límite de datos móviles",
                            supporting = "$limitLabel desde el día ${settings.billingCycleDay}"
                                .takeIf { settings.dataLimitEnabled },
                            trailing = {
                                Switch(
                                    checked = settings.dataLimitEnabled,
                                    onCheckedChange = { viewModel.toggleDataLimitEnabled() },
                                )
                            },
                        )
                    }
                }

                // ── 3. Información ────────────────────────────────────────────
                item {
                    SettingsSection(title = "Información y soporte") {
                        PulseRow(
                            onClick = onOpenAdvanced,
                            index = 0,
                            count = 5,
                            icon = ImageVector.vectorResource(R.drawable.ic_shield_check),
                            title = "Permisos y batería",
                        )
                        PulseRow(
                            onClick = onOpenUpdates,
                            index = 1,
                            count = 5,
                            icon = ImageVector.vectorResource(R.drawable.ic_circle_arrow_up),
                            title = "Actualizaciones",
                        )
                        PulseRow(
                            onClick = onOpenHelp,
                            index = 2,
                            count = 5,
                            icon = ImageVector.vectorResource(R.drawable.ic_circle_question_mark),
                            title = "Ayuda",
                        )
                        PulseRow(
                            onClick = onOpenAbout,
                            index = 3,
                            count = 5,
                            icon = ImageVector.vectorResource(R.drawable.ic_info),
                            title = "Acerca de",
                        )
                        PulseRow(
                            onClick = { showCloseDialog = true },
                            index = 4,
                            count = 5,
                            icon = ImageVector.vectorResource(R.drawable.ic_power),
                            title = "Cerrar por completo",
                            trailing = {},
                        )
                    }
                }
            }
        }
    }

    if (showDataLimitSheet) {
        DataLimitSheet(
            settings = settings,
            onSave = { value, unit, day ->
                viewModel.setDataLimit(value, unit, day)
                showDataLimitSheet = false
            },
            onDismiss = { showDataLimitSheet = false },
        )
    }

    if (showCloseDialog) {
        CloseAppDialog(
            onConfirm = {
                showCloseDialog = false
                activity?.let { scope.launch { NetFlowMonitorServiceController.closeApp(it) } }
            },
            onDismiss = { showCloseDialog = false },
        )
    }
}

// ── Close Dialog ───────────────────────────────────────────────────────────
@Composable
private fun CloseAppDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    PulseDialog(
        title = "¿Cerrar NetFlow?",
        text = AnnotatedString("Deja de medir y de avisar del límite hasta que la abras de nuevo."),
        confirmLabel = "Cerrar",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

// ── Section Header ─────────────────────────────────────────────────────────
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
    }
}

// ── Speed Unit ─────────────────────────────────────────────────────────────
@Composable
private fun SpeedUnitSelector(selected: SpeedUnit, onSelect: (SpeedUnit) -> Unit) {
    val units = listOf(SpeedUnit.BytesPerSecond, SpeedUnit.BitsPerSecond)
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        units.forEachIndexed { index, unit ->
            ToggleButton(
                checked = unit == selected,
                onCheckedChange = { onSelect(unit) },
                buttonSize = ToggleButtonSize.ExtraSmall,
                shapes = connectedShapes(index, units.size),
            ) {
                Text(unit.displayName)
            }
        }
    }
}

@Composable
internal fun connectedShapes(index: Int, count: Int): ToggleButtonShapes = when (index) {
    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
    count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
}
