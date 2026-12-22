package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CheckStatus
import com.example.core.LocationLabState
import com.example.core.SystemActions
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.components.formatCoord
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.HuaweiCompatThemeTokens
import java.util.Locale

@Composable
fun LocationLabScreen(
    locationState: LocationLabState,
    onPermissionsUpdated: () -> Unit,
    onToggleListening: () -> Unit,
    onStopListening: () -> Unit,
    onIntervalSelected: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBackgroundDialog by remember { mutableStateOf(false) }

    // Libera sensores GPS al abandonar la pestaña para proteger batería
    DisposableEffect(Unit) {
        onDispose {
            if (locationState.isListening) {
                onStopListening()
            }
        }
    }

    val foregroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onPermissionsUpdated()
        if (granted) {
            onNotify("Permiso de ubicación actualizado.")
        } else {
            onNotify("Permiso denegado. Puedes activarlo en Ajustes de la aplicación.")
        }
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionsUpdated()
        if (granted) {
            onNotify("Ubicación en segundo plano verificada.")
        } else {
            onNotify("Segundo plano no concedido. En EMUI 12/Android 11+ se elige 'Permitir siempre' en Ajustes.")
        }
    }

    if (showBackgroundDialog) {
        AlertDialog(
            onDismissRequest = { showBackgroundDialog = false },
            title = { Text("Ubicación en segundo plano") },
            text = {
                Text(
                    "Esta comprobación es opcional. En Android 10+ y EMUI 12 requiere haber concedido primero ubicación precisa en primer plano. " +
                        "Se utiliza únicamente para validar si el sistema permite actualizaciones en segundo plano respetando el ahorro de batería de Huawei."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBackgroundDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            onPermissionsUpdated()
                        }
                    }
                ) {
                    Text("Continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_alpha"
    )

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
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .alpha(if (locationState.isListening) pulseAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            locationState.isListening -> HuaweiCompatThemeTokens.status.ok
                                            locationState.hasFinePermission && locationState.isLocationEnabledSystem ->
                                                MaterialTheme.colorScheme.primary
                                            else -> HuaweiCompatThemeTokens.status.warning
                                        }
                                    )
                            )
                            Column {
                                Text(
                                    text = "Laboratorio LocationManager",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Alternativa nativa Android · 0% GMS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusBadge(
                            text = if (locationState.isListening) "Activo" else "En espera",
                            status = if (locationState.isListening) CheckStatus.OK else CheckStatus.PARTIAL
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = locationState.diagnosisNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    locationState.lastError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = HuaweiCompatThemeTokens.status.blocked
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Intervalo de muestreo (eficiente con batería)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1000L to "1 s", 3000L to "3 s", 5000L to "5 s", 10000L to "10 s").forEach { (ms, label) ->
                            FilterChip(
                                selected = locationState.selectedIntervalMs == ms,
                                onClick = { onIntervalSelected(ms) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onToggleListening,
                        colors = if (locationState.isListening) {
                            ButtonDefaults.buttonColors(containerColor = HuaweiCompatThemeTokens.status.blocked)
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_gps_test_button")
                    ) {
                        Icon(
                            imageVector = if (locationState.isListening) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (locationState.isListening) "Detener prueba en vivo" else "Iniciar prueba en vivo"
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Telemetría en vivo",
                    subtitle = "No falsifica coordenadas; lecturas reales del receptor"
                )
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoordBox(
                            label = "Latitud",
                            value = formatCoord(locationState.currentLat),
                            modifier = Modifier.weight(1f)
                        )
                        CoordBox(
                            label = "Longitud",
                            value = formatCoord(locationState.currentLon),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    KeyValueMonoRow("Proveedor activo", locationState.currentProvider ?: "Esperando fix")
                    KeyValueMonoRow(
                        "Precisión",
                        locationState.currentAccuracyM?.let { "±${String.format(Locale.US, "%.1f", it)} m" } ?: "—"
                    )
                    KeyValueMonoRow(
                        "Altitud / Velocidad",
                        "${locationState.currentAltitudeM?.let { String.format(Locale.US, "%.1f m", it) } ?: "—"} · " +
                            "${locationState.currentSpeedMps?.let { String.format(Locale.US, "%.1f m/s", it) } ?: "—"}"
                    )
                    KeyValueMonoRow("Lecturas recibidas", "${locationState.fixCount}")
                    KeyValueMonoRow("Último fix", formatTimestamp(locationState.lastFixTimestampMs))
                }
            }

            item {
                SectionHeader(
                    title = "Satélites GNSS (hardware)",
                    subtitle = "Ayuda a detectar por qué una app se queda 'buscando GPS'"
                )
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.SatelliteAlt,
                                contentDescription = "Satélites GNSS",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${locationState.gnss.usedInFix} usados / ${locationState.gnss.totalSatellites} visibles",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = if (locationState.gnss.isSupported) {
                                "${String.format(Locale.US, "%.1f", locationState.gnss.avgCn0DbHz)} dB-Hz"
                            } else {
                                "Sin datos aún"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val progress = (locationState.gnss.avgCn0DbHz / 45f).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (locationState.gnss.totalSatellites == 0) {
                            "Requiere permiso preciso y prueba activa. En interiores suele marcar 0 satélites."
                        } else {
                            "Intensidad media de portadora C/N0. Valores > 25 dB-Hz suelen permitir fijación estable."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Permisos y ajustes EMUI 12",
                    subtitle = "Flujo progresivo conforme a políticas de Android"
                )
                TelemetryCard {
                    PermStatusRow("Ubicación del sistema", locationState.isLocationEnabledSystem)
                    PermStatusRow("Permiso aproximado (COARSE)", locationState.hasCoarsePermission)
                    PermStatusRow("Permiso preciso GPS (FINE)", locationState.hasFinePermission)
                    PermStatusRow("Segundo plano (BACKGROUND)", locationState.hasBackgroundPermission)

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                foregroundLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("request_location_permissions_button")
                        ) {
                            Icon(Icons.Outlined.MyLocation, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Permisos GPS")
                        }
                        OutlinedButton(
                            onClick = {
                                if (!locationState.hasFinePermission && !locationState.hasCoarsePermission) {
                                    onNotify("Primero concede permiso de ubicación en primer plano.")
                                } else {
                                    showBackgroundDialog = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.LocationOn, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("2.º plano")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!SystemActions.openLocationSettings(context)) {
                                    onNotify("No se pudo abrir Ajustes de ubicación.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ajustes GPS")
                        }
                        OutlinedButton(
                            onClick = {
                                if (!SystemActions.openAppBatterySettings(context)) {
                                    onNotify("No se pudo abrir Optimización de batería.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.BatteryChargingFull, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Batería")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Proveedores del sistema",
                    subtitle = "Estado real de LocationManager"
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    locationState.providers.forEach { p ->
                        val st = when {
                            !p.exists -> CheckStatus.MISSING
                            p.isEnabled -> CheckStatus.OK
                            else -> CheckStatus.WARNING
                        }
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
                                        Icons.Outlined.GpsFixed,
                                        contentDescription = p.displayName,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(p.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            p.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusBadge(
                                    text = when {
                                        !p.exists -> "No existe"
                                        p.isEnabled -> "Activo"
                                        else -> "Apagado"
                                    },
                                    status = st
                                )
                            }
                            if (p.lastKnownLat != null && p.lastKnownLon != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Última conocida: ${formatCoord(p.lastKnownLat)}, ${formatCoord(p.lastKnownLon)} · ${formatTimestamp(p.lastKnownTimeMs)}",
                                    style = MaterialTheme.typography.labelSmall,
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
private fun CoordBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PermStatusRow(
    label: String,
    granted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        StatusBadge(
            text = if (granted) "Sí" else "No",
            status = if (granted) CheckStatus.OK else CheckStatus.WARNING
        )
    }
}
