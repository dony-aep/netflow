@file:OptIn(ExperimentalMaterial3Api::class)

package com.donyaep.netflow.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.donyaep.netflow.R
import com.donyaep.netflow.data.model.AppSettings
import com.donyaep.netflow.data.model.DataLimitUnit
import com.donyaep.netflow.ui.components.CappedFontScale
import com.donyaep.netflow.ui.components.PulseSingleShapes
import com.donyaep.netflow.ui.components.PulseTile
import com.donyaep.netflow.ui.components.tileShape
import com.donyaep.netflow.ui.theme.AppCodeFontFamily
import kotlinx.coroutines.delay

private const val LAST_CYCLE_DAY = 31
private const val SHORTEST_MONTH_DAYS = 28
private const val DAYS_PER_ROW = 7
private const val MAX_DIGITS = 5

private val PresetsGb = listOf(2.0, 5.0, 10.0, 20.0, 50.0)

// «50 GB», la opción más larga, mide 41 dp con la letra del sistema al 100 %. El resto es margen.
private val LongestPresetWidth = 46.dp

private val StepperShapes = IconButtonShapes(
    shape = RoundedCornerShape(18.dp),
    pressedShape = RoundedCornerShape(10.dp),
)

@Composable
internal fun DataLimitSheet(
    settings: AppSettings,
    onSave: (value: Double, unit: DataLimitUnit, billingDay: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    var valueText by remember { mutableStateOf(formatLimit(settings.dataLimitValue)) }
    var unit by remember { mutableStateOf(settings.dataLimitUnit) }
    // Siempre hasta 31: billingCycleStart ya ajusta el día en los meses más cortos.
    var day by remember { mutableIntStateOf(settings.billingCycleDay) }
    val limit = parseLimit(valueText)?.let { DataLimit(it, unit) }

    fun setLimit(new: DataLimit) {
        valueText = formatLimit(new.value)
        unit = new.unit
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "Límite al mes",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 17.dp),
            )
            PulseTile(shape = tileShape(topStart = true, topEnd = true), container = container) {
                AmountRow(
                    valueText = valueText,
                    onValueChange = { valueText = it },
                    limit = limit,
                    unit = unit,
                    onUnitChange = { unit = it },
                    onStep = ::setLimit,
                )
            }
            PulseTile(shape = tileShape(), container = container) {
                Presets(limit = limit, onSelect = ::setLimit)
            }
            PulseTile(shape = tileShape(bottomStart = true, bottomEnd = true), container = container) {
                CycleDayPicker(day = day, onDayChange = { day = it })
            }
            Button(
                onClick = { limit?.let { onSave(it.value, it.unit, day) } },
                enabled = limit != null,
                shapes = PulseSingleShapes,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 21.dp)
                    .height(56.dp),
            ) {
                Text("Guardar", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun AmountRow(
    valueText: String,
    onValueChange: (String) -> Unit,
    limit: DataLimit?,
    unit: DataLimitUnit,
    onUnitChange: (DataLimitUnit) -> Unit,
    onStep: (DataLimit) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    fun step(next: DataLimit?) {
        focusManager.clearFocus()
        next?.let(onStep)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperButton(
            icon = R.drawable.ic_minus,
            label = "Menos datos",
            enabled = limit?.stepDown() != null,
            onStep = { step(limit?.stepDown()) },
        )
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = valueText,
                    onValueChange = { if (it.length <= MAX_DIGITS) onValueChange(it) },
                    textStyle = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = AppCodeFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.sp,
                        textAlign = TextAlign.Center,
                        color = cs.onSurface,
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .width(IntrinsicSize.Min)
                        .widthIn(min = 32.dp)
                        .semantics { contentDescription = "Cantidad" },
                )
                FilledTonalButton(
                    onClick = {
                        onUnitChange(if (unit == DataLimitUnit.GB) DataLimitUnit.MB else DataLimitUnit.GB)
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .semantics { contentDescription = "Unidad: ${unit.name}" },
                ) {
                    Text(unit.name)
                }
            }
            Text(
                text = limit?.dailyLabel().orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
        StepperButton(
            icon = R.drawable.ic_plus,
            label = "Más datos",
            enabled = limit != null,
            onStep = { step(limit?.stepUp()) },
        )
    }
}

@Composable
private fun Presets(limit: DataLimit?, onSelect: (DataLimit) -> Unit) {
    val focusManager = LocalFocusManager.current
    BoxWithConstraints {
        val count = PresetsGb.size
        val presetWidth = (maxWidth - ButtonGroupDefaults.ConnectedSpaceBetween * (count - 1)) / count
        // Un ancho menor que el previsto no reduce la letra por debajo del 100 %.
        CappedFontScale(max = (presetWidth / LongestPresetWidth).coerceAtLeast(1f)) {
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                PresetsGb.forEachIndexed { index, value ->
                    val preset = DataLimit(value, DataLimitUnit.GB)
                    ToggleButton(
                        checked = limit == preset,
                        onCheckedChange = {
                            focusManager.clearFocus()
                            onSelect(preset)
                        },
                        shapes = connectedShapes(index, PresetsGb.size),
                        contentPadding = PaddingValues(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("${formatLimit(value)} GB", maxLines = 1)
                    }
                }
            }
        }
    }
}

/** El día elegido en un botón que despliega debajo los 31 días. */
@Composable
private fun CycleDayPicker(day: Int, onDayChange: (Int) -> Unit) {
    val focusManager = LocalFocusManager.current
    val motion = MaterialTheme.motionScheme
    var expanded by remember { mutableStateOf(false) }
    val chevronAngle by animateFloatAsState(if (expanded) 180f else 0f, motion.fastSpatialSpec(), label = "chevron")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Se renueva el día", style = MaterialTheme.typography.bodyLarge)
            if (day > SHORTEST_MONTH_DAYS) {
                Text(
                    text = "O el último del mes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalButton(
            onClick = {
                focusManager.clearFocus()
                expanded = !expanded
            },
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(start = 18.dp, end = 12.dp),
            modifier = Modifier.semantics {
                contentDescription = "Día $day"
                stateDescription = if (expanded) "Desplegado" else "Plegado"
            },
        ) {
            Text(
                text = "$day",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppCodeFontFamily),
                fontWeight = FontWeight.Bold,
            )
            Icon(
                ImageVector.vectorResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronAngle },
            )
        }
    }
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
    ) {
        DayGrid(
            selected = day,
            onSelect = {
                onDayChange(it)
                expanded = false
            },
        )
    }
}

@Composable
private fun DayGrid(selected: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .padding(top = 6.dp, bottom = 4.dp)
            .selectableGroup(),
    ) {
        (1..LAST_CYCLE_DAY).chunked(DAYS_PER_ROW).forEach { week ->
            Row {
                week.forEach { day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(CircleShape)
                            .selectable(
                                selected = day == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(day) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (day == selected) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .background(cs.primary, CircleShape),
                            )
                        }
                        Text(
                            text = "$day",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (day == selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (day == selected) cs.onPrimary else cs.onSurface,
                        )
                    }
                }
                repeat(DAYS_PER_ROW - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Avanza un paso al tocarlo y sigue avanzando mientras se mantiene pulsado. */
@Composable
private fun StepperButton(
    icon: Int,
    label: String,
    onStep: () -> Unit,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val currentOnStep by rememberUpdatedState(onStep)
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        repeated = false
        delay(400)
        repeated = true
        while (true) {
            currentOnStep()
            delay(90)
        }
    }
    FilledTonalIconButton(
        // Al soltar tras una pulsación larga también llega el clic, que sería un paso de más.
        onClick = { if (repeated) repeated = false else onStep() },
        shapes = StepperShapes,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier.size(52.dp),
    ) {
        Icon(ImageVector.vectorResource(icon), contentDescription = label)
    }
}
