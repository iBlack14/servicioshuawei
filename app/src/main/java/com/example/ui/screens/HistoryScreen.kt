package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CheckStatus
import com.example.core.SystemActions
import com.example.data.DiagnosticSnapshotEntity
import com.example.ui.HistoryFilter
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.formatTimestamp

@Composable
fun HistoryScreen(
    snapshots: List<DiagnosticSnapshotEntity>,
    activeFilter: HistoryFilter,
    comparisonSelection: List<Long>,
    onFilterSelected: (HistoryFilter) -> Unit,
    onToggleCompare: (Long) -> Unit,
    onClearCompare: () -> Unit,
    onOpenExport: (DiagnosticSnapshotEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(snapshots, activeFilter) {
        when (activeFilter) {
            HistoryFilter.ALL -> snapshots
            HistoryFilter.BLOCKED -> snapshots.filter { it.overallStatusKey == "BLOCKED" }
            HistoryFilter.PARTIAL -> snapshots.filter { it.overallStatusKey == "PARTIAL" }
            HistoryFilter.OK -> snapshots.filter { it.overallStatusKey == "OK" }
        }
    }

    val comparedPair = remember(snapshots, comparisonSelection) {
        if (comparisonSelection.size == 2) {
            val a = snapshots.find { it.id == comparisonSelection[0] }
            val b = snapshots.find { it.id == comparisonSelection[1] }
            if (a != null && b != null) a to b else null
        } else null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Historial local (Room)", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${snapshots.size} diagnósticos guardados · Toca 'Comparar' en 2 registros",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (snapshots.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Text("Vaciar")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { onFilterSelected(filter) },
                            label = { Text(filter.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            if (comparedPair != null) {
                item {
                    ComparisonCard(
                        first = comparedPair.first,
                        second = comparedPair.second,
                        onClear = onClearCompare
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    TelemetryCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Sin registros en este filtro",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Ejecuta un diagnóstico completo desde el Panel para comparar cambios antes y después.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { snapshot ->
                    val status = when (snapshot.overallStatusKey) {
                        "OK" -> CheckStatus.OK
                        "PARTIAL" -> CheckStatus.PARTIAL
                        else -> CheckStatus.BLOCKED
                    }
                    val statusLabel = when (snapshot.overallStatusKey) {
                        "OK" -> "GMS OK"
                        "PARTIAL" -> "Parcial"
                        else -> "Bloqueado"
                    }
                    val isSelected = comparisonSelection.contains(snapshot.id)

                    TelemetryCard(
                        borderColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatTimestamp(snapshot.timestampMs),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${snapshot.deviceModel} · Android ${snapshot.androidVersion} · ${snapshot.primaryAbi}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(text = statusLabel, status = status)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "HMS: ${if (snapshot.hmsCoreInstalled) "v${snapshot.hmsCoreVersion}" else "No"} · " +
                                "inDrive: ${if (snapshot.inDriveInstalled) "v${snapshot.inDriveVersion}" else "No"} · " +
                                "Bloqueos: ${snapshot.unresolvedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "GPS sistema: ${if (snapshot.systemLocationEnabled) "ON" else "OFF"} · " +
                                "Preciso: ${if (snapshot.fineLocationGranted) "Sí" else "No"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenExport(snapshot) },
                                    modifier = Modifier.testTag("export_snapshot_${snapshot.id}")
                                ) {
                                    Icon(Icons.Outlined.IosShare, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Informe")
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleCompare(snapshot.id) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.CompareArrows, null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(if (isSelected) "Elegido" else "Comparar") }
                                )
                            }
                            IconButton(
                                onClick = { onDelete(snapshot.id) },
                                modifier = Modifier.testTag("delete_snapshot_${snapshot.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar registro",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ComparisonCard(
    first: DiagnosticSnapshotEntity,
    second: DiagnosticSnapshotEntity,
    onClear: () -> Unit
) {
    TelemetryCard(
        borderColor = MaterialTheme.colorScheme.primary
    ) {
        SectionHeader(
            title = "Comparativa antes / después",
            subtitle = "${formatTimestamp(first.timestampMs)} vs ${formatTimestamp(second.timestampMs)}",
            trailing = {
                TextButton(onClick = onClear) {
                    Text("Cerrar")
                }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))
        CompareRow("HMS Core", first.hmsCoreVersion, second.hmsCoreVersion)
        CompareRow("Google Play Services", first.gmsVersion, second.gmsVersion)
        CompareRow("inDrive", first.inDriveVersion, second.inDriveVersion)
        CompareRow(
            "GPS sistema",
            if (first.systemLocationEnabled) "ON" else "OFF",
            if (second.systemLocationEnabled) "ON" else "OFF"
        )
        CompareRow(
            "Permiso preciso",
            if (first.fineLocationGranted) "Sí" else "No",
            if (second.fineLocationGranted) "Sí" else "No"
        )
        CompareRow("Bloqueos no resueltos", "${first.unresolvedCount}", "${second.unresolvedCount}")
    }
}

@Composable
private fun CompareRow(label: String, valA: String, valB: String) {
    val changed = valA != valB
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = "$valA  →  $valB",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (changed) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (changed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
fun ReportExportScreen(
    snapshot: DiagnosticSnapshotEntity,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showJson by remember { mutableStateOf(false) }
    val content = if (showJson) snapshot.reportJson else snapshot.reportText
    val mimeType = if (showJson) "application/json" else "text/plain"

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver")
                    }
                    Column {
                        Text("Informe técnico", style = MaterialTheme.typography.titleLarge)
                        Text(
                            formatTimestamp(snapshot.timestampMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showJson,
                        onClick = { showJson = false },
                        label = { Text("TXT") }
                    )
                    FilterChip(
                        selected = showJson,
                        onClick = { showJson = true },
                        label = { Text("JSON") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        SystemActions.copyText(context, "Informe Huawei Compat", content)
                        onNotify("Informe ${if (showJson) "JSON" else "TXT"} copiado al portapapeles.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_copy_button")
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar")
                }
                Button(
                    onClick = {
                        val ok = SystemActions.shareTextReport(
                            context = context,
                            title = "Informe Huawei Play Compatibility (${if (showJson) "JSON" else "TXT"})",
                            content = content,
                            mimeType = mimeType
                        )
                        if (!ok) onNotify("No se encontró una app para compartir el informe.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_share_button")
                ) {
                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartir")
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (showJson) "Formato JSON estructurado" else "Formato texto legible",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = content,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
