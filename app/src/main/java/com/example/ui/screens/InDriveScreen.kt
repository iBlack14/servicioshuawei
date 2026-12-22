package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CheckStatus
import com.example.core.FullDiagnosticReport
import com.example.core.SystemActions
import com.example.indrive.InDriveAuditor
import com.example.ui.ScanUiState
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusColors
import com.example.ui.theme.HuaweiCompatThemeTokens

@Composable
fun InDriveScreen(
    scanState: ScanUiState,
    onOpenGuide: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val report = (scanState as? ScanUiState.Ready)?.report

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (report == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Ejecuta un diagnóstico en el Panel para auditar inDrive.")
            }
            return@Box
        }

        val audit = report.inDriveAudit
        val pkg = audit.packageInfo

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TelemetryCard(
                    borderColor = statusColors(pkg.status).first.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = "inDrive",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text("inDrive", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = InDriveAuditor.INDRIVE_PACKAGE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusBadge(
                            text = if (pkg.isInstalled) "Instalado" else "No hallado",
                            status = pkg.status
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (pkg.isInstalled) {
                        KeyValueMonoRow("Versión", "${pkg.versionName ?: "N/D"} (${pkg.versionCode ?: "N/D"})")
                        KeyValueMonoRow("Instalación", formatTimestamp(pkg.firstInstallTimeMs))
                        KeyValueMonoRow("Actualización", formatTimestamp(pkg.lastUpdateTimeMs))
                        KeyValueMonoRow("Firma SHA-256 (corta)", pkg.signatureSha256Short ?: "No visible")
                        KeyValueMonoRow(
                            "Servicios declarados",
                            "GMS/Firebase: ${audit.declaredGmsComponentsCount} · HMS: ${audit.declaredHmsComponentsCount}"
                        )
                    } else {
                        Text(
                            text = "No se encontró el paquete ${InDriveAuditor.INDRIVE_PACKAGE} en este dispositivo o Android no permite consultarlo. Esta app nunca modifica ni suplanta aplicaciones de terceros.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (pkg.isInstalled) {
                            Button(
                                onClick = {
                                    if (!SystemActions.openAppDetails(context, InDriveAuditor.INDRIVE_PACKAGE)) {
                                        onNotify("No se pudieron abrir los ajustes de inDrive.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("indrive_open_settings_button")
                            ) {
                                Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajustes")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!SystemActions.openInDrive(context)) {
                                        onNotify("No fue posible iniciar inDrive.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("indrive_launch_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Launch, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Abrir")
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (!SystemActions.openAppGallerySearch(context, "inDrive")) {
                                        onNotify("AppGallery no está disponible en este dispositivo.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("indrive_appgallery_button")
                            ) {
                                Icon(Icons.Outlined.Shop, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buscar en AppGallery")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Indicadores de dependencias en APK",
                    subtitle = "Análisis pasivo vía PackageManager (solo lectura)"
                )
                TelemetryCard {
                    FlagRow("Metadatos Google Play Services", audit.gmsMetaDetected, warningWhenTrue = true)
                    FlagRow("Metadatos Google Maps SDK", audit.mapsMetaDetected, warningWhenTrue = true)
                    FlagRow("Metadatos Firebase / FCM", audit.firebaseMetaDetected, warningWhenTrue = true)
                    FlagRow("Metadatos Huawei HMS", audit.hmsMetaDetected, warningWhenTrue = false)
                }
            }

            if (audit.primaryBlockers.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Bloqueadores detectados",
                        subtitle = "Causas verificadas para el aviso GMS y fallo de mapas/GPS"
                    )
                    TelemetryCard(
                        borderColor = HuaweiCompatThemeTokens.status.blocked.copy(alpha = 0.45f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            audit.primaryBlockers.forEach { blocker ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = "Bloqueador",
                                        tint = HuaweiCompatThemeTokens.status.blocked,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = blocker,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pkg.isInstalled) {
                item {
                    SectionHeader(
                        title = "Permisos relevantes de inDrive",
                        subtitle = "Estado real reportado por Android"
                    )
                    TelemetryCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            audit.permissionChecks.forEach { pc ->
                                val st = when {
                                    !pc.isRequestedByApp -> CheckStatus.PARTIAL
                                    pc.isGranted -> CheckStatus.OK
                                    else -> CheckStatus.BLOCKED
                                }
                                val badge = when {
                                    !pc.isRequestedByApp -> "No pedido"
                                    pc.isGranted -> "Concedido"
                                    else -> "Denegado"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pc.label, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            pc.permission.substringAfterLast('.'),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(badge, st)
                                }
                            }
                        }
                    }
                }
            }

            if (audit.metaDataFindings.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Metadatos visibles relevantes",
                        subtitle = "Claves largas enmascaradas por seguridad"
                    )
                    TelemetryCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            audit.metaDataFindings.forEach { meta ->
                                Column {
                                    Text(
                                        text = meta.key,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${meta.category.label} · ${meta.valuePreview}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Acciones recomendadas",
                    subtitle = "Pasos legítimos sin GBox, root ni virtualizadores"
                )
                TelemetryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        audit.actionableRecommendations.forEach { rec ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircleOutline,
                                    contentDescription = null,
                                    tint = HuaweiCompatThemeTokens.status.ok,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(rec, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!SystemActions.openLocationSettings(context)) {
                                        onNotify("No se pudieron abrir los ajustes de ubicación.")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.LocationOn, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ubicación")
                            }
                            OutlinedButton(
                                onClick = onOpenGuide,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guía ADB")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Qué NO puede resolverse externamente",
                    subtitle = "Límites de seguridad reales de Android y EMUI 12"
                )
                TelemetryCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        audit.unsolvableLimits.forEach { limit ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Block,
                                    contentDescription = "Limitación",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = limit,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun FlagRow(
    label: String,
    detected: Boolean,
    warningWhenTrue: Boolean
) {
    val status = when {
        detected && warningWhenTrue -> CheckStatus.WARNING
        detected && !warningWhenTrue -> CheckStatus.OK
        !detected && !warningWhenTrue -> CheckStatus.MISSING
        else -> CheckStatus.OK
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        StatusBadge(
            text = if (detected) "Detectado" else "No visible",
            status = status
        )
    }
}
