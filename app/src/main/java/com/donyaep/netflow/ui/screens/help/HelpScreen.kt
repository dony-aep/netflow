package com.donyaep.netflow.ui.screens.help

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.donyaep.netflow.R

private class HelpTopic(val title: String, val answer: String)

private class HelpGroup(val title: String, val topics: List<HelpTopic>)

private val helpGroups = listOf(
    HelpGroup(
        title = "Velocidad",
        topics = listOf(
            HelpTopic(
                title = "Bytes y bits",
                answer = "Son dos formas de medir lo mismo: 1 byte son 8 bits. Las operadoras anuncian la velocidad en bits (Mb/s) y las descargas suelen verse en bytes (MB/s). Por eso una conexión de 80 Mb/s baja unos 10 MB cada segundo.",
            ),
            HelpTopic(
                title = "Bajando y subiendo",
                answer = "Bajar es lo que el teléfono recibe, como un vídeo. Subir es lo que envía, como una foto en un chat.",
            ),
            HelpTopic(
                title = "Test de velocidad",
                answer = "Mide lo máximo que da tu conexión en ese momento. La velocidad de Inicio es otra cosa: lo que tus apps están usando. Los datos que gasta la prueba cuentan en tu consumo. M-Lab, que pone los servidores, admite 40 pruebas al día.",
            ),
            HelpTopic(
                title = "Latencia",
                answer = "Es lo que tarda un mensaje en llegar al servidor y volver. Cuanto más baja, mejor van los juegos en línea y las videollamadas.",
            ),
        ),
    ),
    HelpGroup(
        title = "Medición",
        topics = listOf(
            HelpTopic(
                title = "Iniciar y detener el monitoreo",
                answer = "Mientras está activo, NetFlow cuenta tu consumo y muestra la velocidad en una notificación. Lo que gastes con el monitoreo detenido no se suma.",
            ),
            HelpTopic(
                title = "Reiniciar los contadores",
                answer = "El botón junto a «Detener monitoreo» borra el consumo de hoy, también del límite móvil. Los demás días se conservan.",
            ),
            HelpTopic(
                title = "Ocultar al bloquear",
                answer = "Quita la notificación de NetFlow de la pantalla de bloqueo. La medición sigue igual.",
            ),
            HelpTopic(
                title = "Cerrar por completo",
                answer = "Detiene la medición y saca la app de la memoria. Al abrirla de nuevo, vuelve a medir.",
            ),
        ),
    ),
    HelpGroup(
        title = "Límite de datos móviles",
        topics = listOf(
            HelpTopic(
                title = "Qué hace el límite",
                answer = "NetFlow te avisa una vez cuando llegas a la cantidad que elijas. No corta la conexión, y el WiFi no cuenta.",
            ),
            HelpTopic(
                title = "El día en que empieza",
                answer = "Pon el día en que tu operadora renueva tus datos: la cuenta vuelve a cero en esa fecha. Si el mes es más corto, se usa su último día.",
            ),
        ),
    ),
    HelpGroup(
        title = "Historial",
        topics = listOf(
            HelpTopic(
                title = "Apps gastando internet ahora",
                answer = "Muestra cuánto internet gasta cada app en este momento, sumando lo que baja y lo que sube. Se actualiza cada 15 segundos, que es el ritmo al que Android entrega esos datos.",
            ),
            HelpTopic(
                title = "Por qué no coinciden los totales",
                answer = "El total del día lo cuenta NetFlow, y solo mientras mide. El consumo de cada app lo registra Android todo el tiempo.",
            ),
        ),
    ),
    HelpGroup(
        title = "Permisos",
        topics = listOf(
            HelpTopic(
                title = "Por qué pide la ubicación",
                answer = "Android solo revela el nombre de la red WiFi a las apps con ese permiso. NetFlow no lo usa para nada más.",
            ),
            HelpTopic(
                title = "Acceso a datos de uso",
                answer = "Permite saber cuánto internet gasta cada app. Sin él, el resto de NetFlow funciona igual.",
            ),
            HelpTopic(
                title = "Segundo plano",
                answer = "Evita que Android detenga la medición para ahorrar batería.",
            ),
        ),
    ),
)

@Composable
fun HelpScreen(onNavigateBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var openTopic by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Ayuda") },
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
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            helpGroups.forEach { group ->
                item(key = group.title) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 6.dp),
                    )
                }
                itemsIndexed(group.topics, key = { _, topic -> topic.title }) { index, topic ->
                    HelpRow(
                        topic = topic,
                        expanded = openTopic == topic.title,
                        onToggle = { openTopic = topic.title.takeIf { it != openTopic } },
                        index = index,
                        count = group.topics.size,
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpRow(topic: HelpTopic, expanded: Boolean, onToggle: () -> Unit, index: Int, count: Int) {
    val cs = MaterialTheme.colorScheme
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "helpChevron",
    )
    SegmentedListItem(
        onClick = onToggle,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (expanded) "Abierto" else "Cerrado" },
        verticalAlignment = Alignment.Top,
        colors = ListItemDefaults.segmentedColors(containerColor = cs.surfaceContainer),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        supportingContent = if (expanded) {
            { Text(topic.answer, modifier = Modifier.padding(top = 4.dp)) }
        } else {
            null
        },
        trailingContent = {
            Icon(
                ImageVector.vectorResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = cs.outline,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
            )
        },
    ) {
        Text(topic.title)
    }
}
