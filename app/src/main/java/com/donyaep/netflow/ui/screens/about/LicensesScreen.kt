package com.donyaep.netflow.ui.screens.about

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.donyaep.netflow.R
import com.donyaep.netflow.ui.components.PulseRow

/** [copyright] va aparte cuando el texto de la licencia es genérico y no lo incluye. */
private class ThirdParty(
    val name: String,
    val license: String,
    @param:DrawableRes val icon: Int,
    @param:RawRes val text: Int,
    val copyright: String? = null,
)

// Al añadir una dependencia, una fuente o un juego de iconos hay que sumarlo aquí.
private val thirdParties = listOf(
    ThirdParty(
        name = "Lucide",
        license = "ISC y MIT",
        icon = R.drawable.ic_shapes,
        text = R.raw.license_lucide,
    ),
    ThirdParty(
        name = "Google Sans y Google Sans Code",
        license = "SIL Open Font License 1.1",
        icon = R.drawable.ic_type,
        text = R.raw.license_ofl,
        copyright = "Copyright 2025 The Google Sans Project Authors (github.com/googlefonts/googlesans)\n" +
            "Copyright 2025 The Google Sans Code Project Authors (github.com/googlefonts/googlesans-code)",
    ),
    ThirdParty(
        name = "Android Jetpack",
        license = "Apache 2.0",
        icon = R.drawable.ic_package,
        text = R.raw.license_apache,
        copyright = "Compose, Material 3, Room, DataStore, Navigation y Lifecycle, de The Android Open Source Project",
    ),
    ThirdParty(
        name = "Kotlin",
        license = "Apache 2.0",
        icon = R.drawable.ic_package,
        text = R.raw.license_apache,
        copyright = "Biblioteca estándar, corrutinas y serialización, de JetBrains",
    ),
    ThirdParty(
        name = "OkHttp, Okio, Guava y JSpecify",
        license = "Apache 2.0",
        icon = R.drawable.ic_package,
        text = R.raw.license_apache,
        copyright = "OkHttp y Okio, de Square. Guava, de Google. JSpecify, de The JSpecify Authors.\n" +
            "OkHttp incluye la Public Suffix List, de Mozilla, con licencia MPL 2.0 (publicsuffix.org/list)",
    ),
)

@Composable
fun LicensesScreen(onNavigateBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var opened by remember { mutableStateOf<ThirdParty?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Licencias") },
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(thirdParties) { index, item ->
                PulseRow(
                    onClick = { opened = item },
                    index = index,
                    count = thirdParties.size,
                    icon = ImageVector.vectorResource(item.icon),
                    title = item.name,
                    supporting = item.license,
                )
            }
        }
    }

    opened?.let { LicenseSheet(item = it, onDismiss = { opened = null }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicenseSheet(item: ThirdParty, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val text = remember(item) {
        resources.openRawResource(item.text).bufferedReader().use { it.readText() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            item.copyright?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
