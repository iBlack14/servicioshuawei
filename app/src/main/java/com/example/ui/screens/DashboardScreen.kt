package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CheckStatus
import com.example.core.DashboardIndicator
import com.example.core.FullDiagnosticReport
import com.example.ui.ScanUiState
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusColors
import com.example.ui.theme.HuaweiCompatThemeTokens

@Composable
fun DashboardScreen(
    scanState: ScanUiState,
    onRunScan: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenGuide: () -> Unit,
    onExportCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                HeroDiagnosticCard(
                    scanState = scanState,
                    onRunScan = onRunScan,
                    onExportCurrent = onExportCurrent
                )
            }

            when (scanState) {
                is ScanUiState.Error -> {
                    item {
                        TelemetryCard(
                            borderColor = HuaweiCompatThemeTokens.status.blocked
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "Error de escaneo",
                                    tint = HuaweiCompatThemeTokens.status.blocked
                                )
                                Text(
                                    text = scanState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is ScanUiState.Ready -> {
                    val report = scanState.report
                    item {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically { it / 8 }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "Panel de estado real",
                                    subtitle = "Actualizado ${formatTimestamp(report.timestampMs)} · Toca una tarjeta para profundizar"
                                )
                                IndicatorsGrid(
                                    indicators = report.dashboardIndicators,
                                    onIndicatorClick = { indicator ->
                                        if (indicator.targetTab == 4) {
                                            onOpenGuide()
                                        } else {
                                            onNavigateTab(indicator.targetTab)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Síntomas reportados en Nova 10 SE",
                            subtitle = "Acceso directo a las dos causas principales de fallo"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SymptomQuickCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("symptom_gms_card"),
                                icon = Icons.Outlined.WarningAmber,
                                title = "Aviso GMS",
                                subtitle = if (report.gmsPackages.any { it.packageName == "com.google.android.gms" && it.isInstalled }) {
                                    "GMS detectado"
                                } else {
                                    "GMS ausente"
                                },
                                status = if (report.gmsPackages.any { it.packageName == "com.google.android.gms" && it.isInstalled }) {
                                    CheckStatus.OK
                                } else {
                                    CheckStatus.BLOCKED
                                },
                                onClick = { onNavigateTab(1) }
                            )
                            SymptomQuickCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("symptom_gps_card"),
                                icon = Icons.Outlined.Map,
                                title = "Mapa / GPS",
                                subtitle = if (report.hasFineLocation && report.isSystemLocationEnabled) {
                                    "Probar señal GNSS"
                                } else {
                                    "Revisar ubicación"
                                },
                                status = if (report.hasFineLocation && report.isSystemLocationEnabled) {
                                    CheckStatus.PARTIAL
                                } else {
                                    CheckStatus.WARNING
                                },
                                onClick = { onNavigateTab(2) }
                            )
                        }
                    }

                    item {
                        DeviceProfileCard(report = report, onOpenGuide = onOpenGuide)
                    }

                    item {
                        EcosystemSummaryCard(report = report, onOpenGuide = onOpenGuide)
                    }
                }

                ScanUiState.Idle, ScanUiState.Scanning -> {
                    item {
                        TelemetryCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                Column {
                                    Text(
                                        text = "Inspeccionando servicios del dispositivo…",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Leyendo Android, EMUI, ABI, paquetes GMS/HMS, inDrive y proveedores LocationManager.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
private fun HeroDiagnosticCard(
    scanState: ScanUiState,
    onRunScan: () -> Unit,
    onExportCurrent: () -> Unit
) {
    val isScanning = scanState is ScanUiState.Scanning
    val report = (scanState as? ScanUiState.Ready)?.report
    val statusTokens = HuaweiCompatThemeTokens.status
    val accent = when {
        report == null -> MaterialTheme.colorScheme.primary
        report.unresolvedDependenciesCount == 0 -> statusTokens.ok
        report.inDriveAudit.hmsMetaDetected -> statusTokens.info
        else -> statusTokens.warning
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DIAGNÓSTICO NATIVO · SIN GMS / ROOT / GBOX",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Huawei Play Compatibility",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (report != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = report.overallSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (report != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoPill("${report.device.brand} ${report.device.model}")
                    InfoPill("Android ${report.device.androidVersion} · API ${report.device.sdkInt}")
                    InfoPill(report.device.primaryAbi)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRunScan,
                    enabled = !isScanning,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analizando…", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ejecutar diagnóstico", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = onExportCurrent,
                    enabled = report != null,
                    modifier = Modifier.testTag("dashboard_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.IosShare,
                        contentDescription = "Exportar informe",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Informe")
                }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IndicatorsGrid(
    indicators: List<DashboardIndicator>,
    onIndicatorClick: (DashboardIndicator) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        indicators.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { indicator ->
                    IndicatorTile(
                        indicator = indicator,
                        onClick = { onIndicatorClick(indicator) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("indicator_${indicator.id}")
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun IndicatorTile(
    indicator: DashboardIndicator,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (fg, _) = statusColors(indicator.status)
    val icon: ImageVector = when (indicator.id) {
        "android_services" -> Icons.Outlined.Android
        "huawei_services" -> Icons.Outlined.Apps
        "gps_location" -> Icons.Outlined.GpsFixed
        "apis_availability" -> Icons.Outlined.BuildCircle
        "indrive_compat" -> Icons.Outlined.DirectionsCar
        else -> Icons.Outlined.ErrorOutline
    }

    TelemetryCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = indicator.title,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            StatusBadge(text = indicator.statusText, status = indicator.status)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = indicator.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = indicator.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SymptomQuickCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: CheckStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = statusColors(status)
    TelemetryCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = bg.copy(alpha = 0.45f),
        borderColor = fg.copy(alpha = 0.4f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeviceProfileCard(
    report: FullDiagnosticReport,
    onOpenGuide: () -> Unit
) {
    val d = report.device
    TelemetryCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Memory,
                    contentDescription = "Perfil de hardware",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Perfil real del dispositivo",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (d.isNova10SeDetected) {
                StatusBadge(text = "Nova 10 SE", status = CheckStatus.OK)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))
        KeyValueMonoRow("Modelo / Hardware", "${d.brand} ${d.model} · ${d.hardware}")
        KeyValueMonoRow("Android / API", "${d.androidVersion} (SDK ${d.sdkInt}) · Parche ${d.securityPatch}")
        KeyValueMonoRow("EMUI", d.emuiVersion ?: "No reportado por sistema")
        KeyValueMonoRow("Firmware / Display", d.buildDisplayId)
        KeyValueMonoRow("ABIs CPU", d.supportedAbis.joinToString(", ").ifBlank { d.primaryAbi })
        KeyValueMonoRow("RAM libre / total", "${d.availableRamMb} MB / ${d.totalRamMb} MB")
        KeyValueMonoRow("Conectividad", d.networkTypeLabel)
        KeyValueMonoRow(
            "WebView activo",
            "${d.webViewProviderPackage ?: "N/D"} (${d.webViewProviderVersion ?: "N/D"})"
        )
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = onOpenGuide,
            modifier = Modifier
                .align(Alignment.End)
                .testTag("open_guide_from_dashboard")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Ver matriz HMS/GMS y comandos ADB")
        }
    }
}

@Composable
private fun EcosystemSummaryCard(
    report: FullDiagnosticReport,
    onOpenGuide: () -> Unit
) {
    val gmsCount = report.gmsPackages.count { it.isInstalled }
    val hmsCount = report.hmsPackages.count { it.isInstalled }
    val containers = report.containerPackages.filter { it.isInstalled }

    TelemetryCard(onClick = onOpenGuide) {
        Text(
            text = "Resumen de ecosistemas instalados",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniCounter(
                label = "GMS",
                value = "$gmsCount/${report.gmsPackages.size}",
                status = if (gmsCount > 0) CheckStatus.OK else CheckStatus.BLOCKED,
                modifier = Modifier.weight(1f)
            )
            MiniCounter(
                label = "HMS",
                value = "$hmsCount/${report.hmsPackages.size}",
                status = if (hmsCount > 0) CheckStatus.OK else CheckStatus.MISSING,
                modifier = Modifier.weight(1f)
            )
            MiniCounter(
                label = "Contenedores",
                value = "${containers.size}",
                status = if (containers.isEmpty()) CheckStatus.OK else CheckStatus.WARNING,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (containers.isEmpty()) {
                "Entorno limpio: no se detectaron GBox, GSpace ni microG."
            } else {
                "Detectados (informativo): ${containers.joinToString { it.displayName }}."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniCounter(
    label: String,
    value: String,
    status: CheckStatus,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = statusColors(status)
    Surface(
        modifier = modifier,
        color = bg.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
