package com.donyaep.netflow.ui.screens.speedtest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.donyaep.netflow.R
import com.donyaep.netflow.ui.components.PulseTile
import com.donyaep.netflow.ui.components.tileShape
import com.donyaep.netflow.ui.theme.AppCodeFontFamily

@Composable
fun SpeedTestHistoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: SpeedTestHistoryViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Pruebas anteriores", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(ImageVector.vectorResource(R.drawable.ic_arrow_left), contentDescription = "Volver")
                    }
                },
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (state.averages.isNotEmpty()) {
                group(title = "Media", items = state.averages) { average ->
                    ResultRow(
                        title = average.networkLabel,
                        supporting = "${average.count} pruebas",
                        download = average.downloadLabel,
                        upload = average.uploadLabel,
                    )
                }
            }
            state.days.forEach { day ->
                group(title = day.label, items = day.items) { item ->
                    ResultRow(
                        title = item.timeLabel,
                        supporting = item.detailLabel,
                        download = item.downloadLabel,
                        upload = item.uploadLabel,
                        issue = item.issueLabel,
                    )
                }
            }
        }
    }
}

private fun <T> LazyListScope.group(title: String, items: List<T>, row: @Composable (T) -> Unit) {
    item {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 6.dp),
        )
    }
    itemsIndexed(items) { index, item ->
        val first = index == 0
        val last = index == items.lastIndex
        PulseTile(
            shape = tileShape(topStart = first, topEnd = first, bottomStart = last, bottomEnd = last),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            row(item)
        }
    }
}

@Composable
private fun ResultRow(title: String, supporting: String, download: String, upload: String, issue: String? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(supporting, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            issue?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.error) }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Speed(icon = R.drawable.ic_arrow_down, label = "Bajada", value = download, color = cs.primary)
            Speed(icon = R.drawable.ic_arrow_up, label = "Subida", value = upload, color = cs.tertiary)
        }
    }
}

@Composable
private fun Speed(icon: Int, label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            ImageVector.vectorResource(icon),
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AppCodeFontFamily),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
