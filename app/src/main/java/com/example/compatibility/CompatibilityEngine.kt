package com.example.compatibility

import com.example.core.AdbCommandItem
import com.example.core.CheckStatus
import com.example.core.CompatibilityEntry
import com.example.core.DashboardIndicator
import com.example.core.DeviceProfile
import com.example.core.FullDiagnosticReport
import com.example.core.InDriveAuditResult
import com.example.core.ProviderState
import com.example.core.ServiceCategory
import com.example.core.ServicePackageInfo

class CompatibilityEngine {

    fun buildReport(
        device: DeviceProfile,
        gmsPackages: List<ServicePackageInfo>,
        hmsPackages: List<ServicePackageInfo>,
        systemPackages: List<ServicePackageInfo>,
        containerPackages: List<ServicePackageInfo>,
        inDriveAudit: InDriveAuditResult,
        locationProviders: List<ProviderState>,
        hasCoarseLocation: Boolean,
        hasFineLocation: Boolean,
        hasBackgroundLocation: Boolean,
        isSystemLocationEnabled: Boolean
    ): FullDiagnosticReport {
        val gmsInstalled = gmsPackages.any { it.packageName == "com.google.android.gms" && it.isInstalled && it.isEnabled }
        val hmsInstalled = hmsPackages.any { it.packageName == "com.huawei.hwid" && it.isInstalled && it.isEnabled }
        val hmsLbsInstalled = hmsPackages.any { it.packageName == "com.huawei.lbs" && it.isInstalled && it.isEnabled }
        val petalMapsInstalled = hmsPackages.any { it.packageName == "com.huawei.maps.app" && it.isInstalled && it.isEnabled }
        val hmsPushInstalled = hmsPackages.any { it.packageName == "com.huawei.android.pushagent" && it.isInstalled && it.isEnabled }
        val gpsProviderEnabled = locationProviders.any { it.name == "gps" && it.isEnabled }
        val netProviderEnabled = locationProviders.any { it.name == "network" && it.isEnabled }
        val webViewReady = device.webViewProviderPackage != null || systemPackages.any { it.isInstalled && it.isEnabled }

        val matrix = listOf(
            CompatibilityEntry(
                id = "loc_fused",
                serviceName = "Ubicación fusionada",
                category = ServiceCategory.LOCATION,
                gmsApi = "FusedLocationProviderClient (GMS)",
                alternativeApi = if (hmsLbsInstalled) "Android LocationManager + Huawei LBS" else "Android LocationManager (GPS/Red)",
                status = when {
                    gmsInstalled -> CheckStatus.OK
                    isSystemLocationEnabled && gpsProviderEnabled && (hasFineLocation || hasCoarseLocation) -> CheckStatus.PARTIAL
                    else -> CheckStatus.WARNING
                },
                canExternalAppReplace = false,
                summary = if (gmsInstalled) {
                    "GMS presente para llamadas directas de ubicación fusionada."
                } else {
                    "Esta app provee alternativa funcional mediante LocationManager, pero no puede redirigir las llamadas internas de inDrive si exige FusedLocationProvider."
                },
                impactOnInDrive = "Alta: causa frecuente de 'buscando ubicación GPS' cuando falta GMS o el permiso preciso."
            ),
            CompatibilityEntry(
                id = "maps_sdk",
                serviceName = "Renderizado de mapas",
                category = ServiceCategory.MAPS,
                gmsApi = "Google Maps SDK for Android",
                alternativeApi = if (petalMapsInstalled) "HMS Map Kit (app debe compilarlo) / Petal Maps" else "HMS Map Kit (requiere variante HMS de la app)",
                status = when {
                    gmsInstalled -> CheckStatus.OK
                    inDriveAudit.hmsMetaDetected && hmsInstalled -> CheckStatus.PARTIAL
                    else -> CheckStatus.BLOCKED
                },
                canExternalAppReplace = false,
                summary = "El SDK de mapas se vincula dentro del APK cliente. Una app externa no puede inyectar tiles en la pantalla de mapa de inDrive.",
                impactOnInDrive = "Crítica: explica por qué el mapa no carga o aparece en blanco sin GMS."
            ),
            CompatibilityEntry(
                id = "push_fcm",
                serviceName = "Notificaciones push",
                category = ServiceCategory.PUSH,
                gmsApi = "Firebase Cloud Messaging (FCM)",
                alternativeApi = if (hmsPushInstalled && hmsInstalled) "HMS Push Kit (en compilaciones HMS)" else "Conexión directa WebSocket / Polling en primer plano",
                status = when {
                    gmsInstalled -> CheckStatus.OK
                    inDriveAudit.hmsMetaDetected && hmsPushInstalled -> CheckStatus.PARTIAL
                    else -> CheckStatus.BLOCKED
                },
                canExternalAppReplace = false,
                summary = "FCM requiere GMS para recibir push en segundo plano; HMS Push Kit solo funciona si la app objetivo incluye el SDK de Huawei.",
                impactOnInDrive = "Media: puede retrasar avisos de ofertas de viaje en segundo plano."
            ),
            CompatibilityEntry(
                id = "auth_google",
                serviceName = "Inicio de sesión",
                category = ServiceCategory.AUTH,
                gmsApi = "Google Sign-In / Credential Manager GMS",
                alternativeApi = "Inicio de sesión por SMS / correo o Huawei ID (si la app lo soporta)",
                status = if (gmsInstalled) CheckStatus.OK else CheckStatus.PARTIAL,
                canExternalAppReplace = false,
                summary = "Sin GMS no funciona el flujo de Google Sign-In nativo; debe usarse autenticación por número telefónico.",
                impactOnInDrive = "Media: alternativa operativa mediante SMS/teléfono dentro de inDrive."
            ),
            CompatibilityEntry(
                id = "play_integrity",
                serviceName = "Integridad y licencias",
                category = ServiceCategory.INTEGRITY,
                gmsApi = "Play Integrity API / SafetyNet",
                alternativeApi = "Sin equivalente intercambiable desde app externa",
                status = if (gmsInstalled) CheckStatus.OK else CheckStatus.BLOCKED,
                canExternalAppReplace = false,
                summary = "La verificación criptográfica de Google no puede ni debe falsificarse desde aplicaciones de terceros.",
                impactOnInDrive = "Media-Alta: puede generar avisos de 'Google Play Services incompatible'."
            ),
            CompatibilityEntry(
                id = "webview_engine",
                serviceName = "Motor WebView",
                category = ServiceCategory.WEBVIEW,
                gmsApi = "Android System WebView",
                alternativeApi = device.webViewProviderPackage ?: "Huawei WebView / System WebView",
                status = if (webViewReady) CheckStatus.OK else CheckStatus.WARNING,
                canExternalAppReplace = false,
                summary = if (webViewReady) {
                    "Motor activo: ${device.webViewProviderPackage ?: "detectado"} (${device.webViewProviderVersion ?: "versión no reportada"})."
                } else {
                    "No se detectó un proveedor WebView activo; puede afectar mapas web o verificación."
                },
                impactOnInDrive = "Media: afecta pantallas híbridas, soporte y verificación de cuenta."
            )
        )

        val unresolvedCount = matrix.count { it.status == CheckStatus.BLOCKED || it.status == CheckStatus.MISSING }
        val usableApisCount = matrix.count { it.status == CheckStatus.OK || it.status == CheckStatus.PARTIAL }

        val indicators = listOf(
            DashboardIndicator(
                id = "android_services",
                title = "Servicios Android",
                subtitle = "Android ${device.androidVersion} (API ${device.sdkInt}) · ${device.primaryAbi}",
                statusText = if (webViewReady && device.hasActiveNetwork) "Operativo" else "Revisar",
                status = if (webViewReady && device.hasActiveNetwork) CheckStatus.OK else CheckStatus.WARNING,
                targetTab = 0
            ),
            DashboardIndicator(
                id = "huawei_services",
                title = "Servicios Huawei",
                subtitle = when {
                    hmsInstalled && hmsLbsInstalled -> "HMS Core + LBS disponibles"
                    hmsInstalled -> "HMS Core detectado (sin LBS)"
                    else -> "HMS Core no detectado"
                },
                statusText = when {
                    hmsInstalled && hmsLbsInstalled -> "Activo"
                    hmsInstalled -> "Parcial"
                    else -> "Ausente"
                },
                status = when {
                    hmsInstalled && hmsLbsInstalled -> CheckStatus.OK
                    hmsInstalled -> CheckStatus.PARTIAL
                    else -> CheckStatus.MISSING
                },
                targetTab = 3
            ),
            DashboardIndicator(
                id = "gps_location",
                title = "Ubicación GPS",
                subtitle = buildString {
                    append(if (isSystemLocationEnabled) "Sistema ON" else "Sistema OFF")
                    append(" · GPS ")
                    append(if (gpsProviderEnabled) "ON" else "OFF")
                    append(" · Red ")
                    append(if (netProviderEnabled) "ON" else "OFF")
                },
                statusText = when {
                    !isSystemLocationEnabled -> "Apagado"
                    !hasFineLocation && !hasCoarseLocation -> "Sin permiso"
                    gpsProviderEnabled && hasFineLocation -> "Listo"
                    else -> "Parcial"
                },
                status = when {
                    !isSystemLocationEnabled -> CheckStatus.BLOCKED
                    !hasFineLocation && !hasCoarseLocation -> CheckStatus.WARNING
                    gpsProviderEnabled && hasFineLocation -> CheckStatus.OK
                    else -> CheckStatus.PARTIAL
                },
                targetTab = 2
            ),
            DashboardIndicator(
                id = "apis_availability",
                title = "Disponibilidad de APIs",
                subtitle = "$usableApisCount de ${matrix.size} categorías utilizables/parciales",
                statusText = if (gmsInstalled) "GMS + Android" else "Solo Android/HMS",
                status = when {
                    gmsInstalled -> CheckStatus.OK
                    hmsInstalled -> CheckStatus.PARTIAL
                    else -> CheckStatus.WARNING
                },
                targetTab = 4
            ),
            DashboardIndicator(
                id = "indrive_compat",
                title = "Compatibilidad inDrive",
                subtitle = when {
                    !inDriveAudit.packageInfo.isInstalled -> "Paquete no instalado o no visible"
                    gmsInstalled -> "GMS presente (compatibilidad nativa)"
                    inDriveAudit.hmsMetaDetected -> "Variante con indicios HMS"
                    else -> "Compilación orientada a GMS"
                },
                statusText = when {
                    !inDriveAudit.packageInfo.isInstalled -> "No hallado"
                    gmsInstalled -> "Compatible"
                    inDriveAudit.hmsMetaDetected && hmsInstalled -> "Parcial"
                    else -> "Limitada"
                },
                status = when {
                    !inDriveAudit.packageInfo.isInstalled -> CheckStatus.MISSING
                    gmsInstalled -> CheckStatus.OK
                    inDriveAudit.hmsMetaDetected && hmsInstalled -> CheckStatus.PARTIAL
                    else -> CheckStatus.BLOCKED
                },
                targetTab = 1
            ),
            DashboardIndicator(
                id = "unresolved_deps",
                title = "Dependencias no resueltas",
                subtitle = "$unresolvedCount bloqueantes · ${inDriveAudit.primaryBlockers.size} hallazgos inDrive",
                statusText = if (unresolvedCount == 0) "0 bloqueos" else "$unresolvedCount activas",
                status = when {
                    unresolvedCount == 0 -> CheckStatus.OK
                    unresolvedCount <= 2 -> CheckStatus.WARNING
                    else -> CheckStatus.BLOCKED
                },
                targetTab = 1
            )
        )

        val overallSummary = when {
            gmsInstalled -> "GMS está presente en este dispositivo; inDrive dispone de servicios completos si la ubicación precisa está habilitada."
            !inDriveAudit.packageInfo.isInstalled -> "Dispositivo sin GMS. Instala inDrive (preferentemente desde Huawei AppGallery) y repite el diagnóstico para auditar sus metadatos."
            inDriveAudit.hmsMetaDetected && hmsInstalled -> "Entorno HMS detectado junto con indicios HMS en inDrive. Verifica señal GNSS y permisos de ubicación precisa."
            else -> "Dispositivo sin GMS (${if (hmsInstalled) "con HMS Core" else "sin HMS Core"}). Se confirman $unresolvedCount bloqueos críticos para compilaciones dependientes de Google Play Services y Google Maps SDK."
        }

        return FullDiagnosticReport(
            timestampMs = System.currentTimeMillis(),
            device = device,
            gmsPackages = gmsPackages,
            hmsPackages = hmsPackages,
            systemPackages = systemPackages,
            containerPackages = containerPackages,
            inDriveAudit = inDriveAudit,
            compatibilityMatrix = matrix,
            dashboardIndicators = indicators,
            locationProvidersSnapshot = locationProviders,
            hasCoarseLocation = hasCoarseLocation,
            hasFineLocation = hasFineLocation,
            hasBackgroundLocation = hasBackgroundLocation,
            isSystemLocationEnabled = isSystemLocationEnabled,
            unresolvedDependenciesCount = unresolvedCount,
            overallSummary = overallSummary
        )
    }

    fun getAdbReferenceCommands(): List<AdbCommandItem> = listOf(
        AdbCommandItem(
            title = "Versión real de Android, EMUI y API",
            purpose = "Confirma la base real de EMUI 12 en el Nova 10 SE.",
            command = "adb shell getprop ro.build.version.release && adb shell getprop ro.build.version.sdk && adb shell getprop ro.build.version.emui"
        ),
        AdbCommandItem(
            title = "Firmware y arquitectura CPU (ABI)",
            purpose = "Verifica compilación C605 y soporte arm64-v8a.",
            command = "adb shell getprop ro.build.display.id && adb shell getprop ro.product.cpu.abilist"
        ),
        AdbCommandItem(
            title = "Comprobar HMS Core y GMS",
            purpose = "Lista paquetes oficiales instalados sin modificar el sistema.",
            command = "adb shell pm list packages | grep -E 'huawei.hwid|huawei.lbs|huawei.maps|google.android.gms|inDriver'"
        ),
        AdbCommandItem(
            title = "Auditar permisos y versión de inDrive",
            purpose = "Muestra versión, permisos concedidos y servicios declarados.",
            command = "adb shell dumpsys package sinet.startup.inDriver | head -n 120"
        ),
        AdbCommandItem(
            title = "Capturar Logcat de error GMS / Mapa / GPS",
            purpose = "Limpia el buffer y filtra fallos al abrir inDrive en el teléfono.",
            command = "adb logcat -c && adb logcat -v time | grep -iE 'inDriver|GooglePlayServices|DynamiteModule|Maps|FusedLocation|HMSCore|Gnss'"
        )
    )
}
