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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AdbCommandItem
import com.example.core.FullDiagnosticReport
import com.example.core.ServicePackageInfo
import com.example.core.SystemActions
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.HuaweiCompatThemeTokens

@Composable
fun GuideAdbScreen(
    report: FullDiagnosticReport?,
    adbCommands: List<AdbCommandItem>,
    onBack: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver")
                        }
                        Column {
                            Text("Guía HMS/GMS y ADB", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Matriz técnica real y comandos para Huawei Nova 10 SE",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (report != null) {
                    item {
                        SectionHeader(
                            title = "Matriz de compatibilidad GMS → HMS / Android",
                            subtitle = "Estado real medido en este dispositivo"
                        )
                    }
                    items(report.compatibilityMatrix, key = { it.id }) { entry ->
                        TelemetryCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.serviceName,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(text = entry.status.label, status = entry.status)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "GMS: ${entry.gmsApi}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Alternativa: ${entry.alternativeApi}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.impactOnInDrive,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Inventario de paquetes GMS y HMS",
                            subtitle = "Verificación de solo lectura con <queries> explícitos"
                        )
                        TelemetryCard {
                            PackageSectionList("Google Mobile Services (GMS)", report.gmsPackages)
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            PackageSectionList("Huawei Mobile Services (HMS)", report.hmsPackages)
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            PackageSectionList("WebView y sistema", report.systemPackages)
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Pasos seguros en EMUI 12",
                        subtitle = "Sin GBox, sin root y sin máquinas virtuales"
                    )
                    TelemetryCard {
                        val steps = listOf(
                            "Comprueba en Huawei AppGallery si existe la compilación HMS de inDrive (-h) para evitar dependencias rígidas de Google Play.",
                            "Mantén HMS Core y Huawei WebView / Android System WebView actualizados desde AppGallery o Ajustes del sistema.",
                            "En Ajustes > Privacidad > Servicios de ubicación, activa búsqueda por Wi-Fi y redes móviles para acelerar el primer fix GNSS.",
                            "En Ajustes > Aplicaciones > inDrive > Permisos > Ubicación, habilita Ubicación precisa.",
                            "Si el teléfono se calienta o tarda en fijar GPS, realiza la prueba del Laboratorio GPS en exterior y desactiva temporalmente ahorro de batería para inDrive."
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            steps.forEach { step ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = HuaweiCompatThemeTokens.status.ok,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(step, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Comandos ADB de referencia (PC + Nova 10 SE)",
                        subtitle = "Útiles para capturar versión real, firmware C605 y logcat"
                    )
                }

                items(adbCommands, key = { it.title }) { cmd ->
                    TelemetryCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Terminal,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(cmd.title, style = MaterialTheme.typography.titleSmall)
                            }
                            IconButton(
                                onClick = {
                                    SystemActions.copyText(context, cmd.title, cmd.command)
                                    onNotify("Comando ADB copiado.")
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar comando ${cmd.title}"
                                )
                            }
                        }
                        Text(
                            text = cmd.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = cmd.command,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun PackageSectionList(
    title: String,
    packages: List<ServicePackageInfo>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        packages.forEach { pkg ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pkg.displayName, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = pkg.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pkg.isInstalled) {
                        Text(
                            text = "v${pkg.versionName ?: "N/D"} (${pkg.versionCode ?: "N/D"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(
                    text = if (pkg.isInstalled) (if (pkg.isEnabled) "Activo" else "Inhabil.") else "Ausente",
                    status = pkg.status
                )
            }
        }
    }
}
