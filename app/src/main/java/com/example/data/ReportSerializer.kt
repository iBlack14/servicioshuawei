package com.example.data

import com.example.core.FullDiagnosticReport
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportSerializer {

    private fun formatDate(ms: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(ms))
    }

    fun toPlainText(report: FullDiagnosticReport): String = buildString {
        val d = report.device
        appendLine("========================================")
        appendLine("HUAWEI PLAY COMPATIBILITY - INFORME")
        appendLine("Fecha: ${formatDate(report.timestampMs)}")
        appendLine("========================================")
        appendLine()
        appendLine("[RESUMEN]")
        appendLine(report.overallSummary)
        appendLine("Dependencias no resueltas: ${report.unresolvedDependenciesCount}")
        appendLine()
        appendLine("[DISPOSITIVO]")
        appendLine("Marca/Fabricante: ${d.brand} / ${d.manufacturer}")
        appendLine("Modelo: ${d.model} (${d.device})")
        appendLine("Hardware: ${d.hardware}")
        appendLine("Android: ${d.androidVersion} (API ${d.sdkInt})")
        appendLine("Parche seguridad: ${d.securityPatch}")
        appendLine("EMUI: ${d.emuiVersion ?: "No reportado"}")
        appendLine("Compilación / Firmware: ${d.buildDisplayId}")
        appendLine("Versión base: ${d.baseVersion ?: "No reportada"}")
        appendLine("ABI principal: ${d.primaryAbi}")
        appendLine("ABIs soportadas: ${d.supportedAbis.joinToString(", ")}")
        appendLine("RAM disponible / total: ${d.availableRamMb} MB / ${d.totalRamMb} MB")
        appendLine("Red: ${d.networkTypeLabel}")
        appendLine("WebView activo: ${d.webViewProviderPackage ?: "N/D"} (${d.webViewProviderVersion ?: "N/D"})")
        appendLine()
        appendLine("[INDICADORES DE ESTADO]")
        report.dashboardIndicators.forEach { ind ->
            appendLine("- ${ind.title}: ${ind.statusText} (${ind.subtitle})")
        }
        appendLine()
        appendLine("[SERVICIOS GOOGLE (GMS)]")
        report.gmsPackages.forEach { pkg ->
            val st = if (pkg.isInstalled) "INSTALADO v${pkg.versionName} (${pkg.versionCode})" else "NO INSTALADO"
            appendLine("- ${pkg.displayName} [${pkg.packageName}]: $st")
            pkg.signatureSha256Short?.let { appendLine("  SHA-256 (corto): $it") }
        }
        appendLine()
        appendLine("[SERVICIOS HUAWEI (HMS)]")
        report.hmsPackages.forEach { pkg ->
            val st = if (pkg.isInstalled) "INSTALADO v${pkg.versionName} (${pkg.versionCode})" else "NO INSTALADO"
            appendLine("- ${pkg.displayName} [${pkg.packageName}]: $st")
        }
        appendLine()
        appendLine("[CONTENEDORES DETECTADOS (INFORMATIVO)]")
        val installedContainers = report.containerPackages.filter { it.isInstalled }
        if (installedContainers.isEmpty()) {
            appendLine("- Ninguno (sin GBox, sin GSpace, sin microG)")
        } else {
            installedContainers.forEach { appendLine("- ${it.displayName} v${it.versionName}") }
        }
        appendLine()
        appendLine("[UBICACIÓN / PROVEEDORES]")
        appendLine("Ubicación sistema: ${if (report.isSystemLocationEnabled) "ACTIVADA" else "DESACTIVADA"}")
        appendLine("Permiso Aproximado: ${if (report.hasCoarseLocation) "CONCEDIDO" else "NO"}")
        appendLine("Permiso Preciso (GPS): ${if (report.hasFineLocation) "CONCEDIDO" else "NO"}")
        appendLine("Permiso Segundo Plano: ${if (report.hasBackgroundLocation) "CONCEDIDO" else "NO"}")
        report.locationProvidersSnapshot.forEach { p ->
            val st = when {
                !p.exists -> "NO EXISTE"
                p.isEnabled -> "HABILITADO"
                else -> "DESHABILITADO"
            }
            appendLine("- ${p.name}: $st")
        }
        appendLine()
        appendLine("[AUDITORÍA INDRIVE]")
        val inDrive = report.inDriveAudit
        val pkg = inDrive.packageInfo
        appendLine("Instalado: ${if (pkg.isInstalled) "SÍ v${pkg.versionName} (${pkg.versionCode})" else "NO"}")
        appendLine("Servicios GMS visibles: ${inDrive.declaredGmsComponentsCount}")
        appendLine("Servicios HMS visibles: ${inDrive.declaredHmsComponentsCount}")
        appendLine("Metadatos GMS: ${if (inDrive.gmsMetaDetected) "SÍ" else "NO"}")
        appendLine("Metadatos Google Maps: ${if (inDrive.mapsMetaDetected) "SÍ" else "NO"}")
        appendLine("Metadatos Firebase/FCM: ${if (inDrive.firebaseMetaDetected) "SÍ" else "NO"}")
        appendLine("Metadatos HMS: ${if (inDrive.hmsMetaDetected) "SÍ" else "NO"}")
        appendLine("Permisos:")
        inDrive.permissionChecks.forEach { pc ->
            val state = when {
                !pc.isRequestedByApp -> "No solicitado"
                pc.isGranted -> "CONCEDIDO"
                else -> "DENEGADO"
            }
            appendLine("  - ${pc.label}: $state")
        }
        if (inDrive.metaDataFindings.isNotEmpty()) {
            appendLine("Metadatos clave:")
            inDrive.metaDataFindings.forEach { m ->
                appendLine("  - ${m.key} = ${m.valuePreview}")
            }
        }
        appendLine("Bloqueadores detectados:")
        if (inDrive.primaryBlockers.isEmpty()) {
            appendLine("  - Ninguno detectado")
        } else {
            inDrive.primaryBlockers.forEach { appendLine("  - $it") }
        }
        appendLine()
        appendLine("[MATRIZ DE COMPATIBILIDAD GMS -> HMS/ANDROID]")
        report.compatibilityMatrix.forEach { c ->
            appendLine("- ${c.serviceName} [${c.status.label}]: ${c.gmsApi} -> ${c.alternativeApi}")
        }
        appendLine()
        appendLine("[LIMITACIONES REALES DE ANDROID]")
        inDrive.unsolvableLimits.forEach { appendLine("- $it") }
    }

    fun toJsonString(report: FullDiagnosticReport): String {
        val root = JSONObject()
        root.put("app", "Huawei Play Compatibility")
        root.put("timestampMs", report.timestampMs)
        root.put("timestampIso", formatDate(report.timestampMs))
        root.put("overallSummary", report.overallSummary)
        root.put("unresolvedDependenciesCount", report.unresolvedDependenciesCount)

        val d = report.device
        root.put("device", JSONObject().apply {
            put("brand", d.brand)
            put("manufacturer", d.manufacturer)
            put("model", d.model)
            put("device", d.device)
            put("hardware", d.hardware)
            put("androidVersion", d.androidVersion)
            put("sdkInt", d.sdkInt)
            put("securityPatch", d.securityPatch)
            put("emuiVersion", d.emuiVersion ?: JSONObject.NULL)
            put("buildDisplayId", d.buildDisplayId)
            put("baseVersion", d.baseVersion ?: JSONObject.NULL)
            put("primaryAbi", d.primaryAbi)
            put("supportedAbis", JSONArray(d.supportedAbis))
            put("totalRamMb", d.totalRamMb)
            put("availableRamMb", d.availableRamMb)
            put("hasActiveNetwork", d.hasActiveNetwork)
            put("networkType", d.networkTypeLabel)
            put("webViewPackage", d.webViewProviderPackage ?: JSONObject.NULL)
            put("webViewVersion", d.webViewProviderVersion ?: JSONObject.NULL)
        })

        fun packagesToJson(list: List<com.example.core.ServicePackageInfo>): JSONArray {
            return JSONArray().apply {
                list.forEach { p ->
                    put(JSONObject().apply {
                        put("packageName", p.packageName)
                        put("displayName", p.displayName)
                        put("ecosystem", p.ecosystem)
                        put("installed", p.isInstalled)
                        put("enabled", p.isEnabled)
                        put("versionName", p.versionName ?: JSONObject.NULL)
                        put("versionCode", p.versionCode ?: JSONObject.NULL)
                        put("signatureSha256Short", p.signatureSha256Short ?: JSONObject.NULL)
                    })
                }
            }
        }

        root.put("gmsPackages", packagesToJson(report.gmsPackages))
        root.put("hmsPackages", packagesToJson(report.hmsPackages))
        root.put("systemPackages", packagesToJson(report.systemPackages))
        root.put("containerPackages", packagesToJson(report.containerPackages))

        root.put("location", JSONObject().apply {
            put("systemEnabled", report.isSystemLocationEnabled)
            put("coarsePermission", report.hasCoarseLocation)
            put("finePermission", report.hasFineLocation)
            put("backgroundPermission", report.hasBackgroundLocation)
            put("providers", JSONArray().apply {
                report.locationProvidersSnapshot.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("exists", p.exists)
                        put("enabled", p.isEnabled)
                    })
                }
            })
        })

        val inDrive = report.inDriveAudit
        root.put("inDrive", JSONObject().apply {
            put("packageName", inDrive.packageInfo.packageName)
            put("installed", inDrive.packageInfo.isInstalled)
            put("versionName", inDrive.packageInfo.versionName ?: JSONObject.NULL)
            put("versionCode", inDrive.packageInfo.versionCode ?: JSONObject.NULL)
            put("gmsServicesCount", inDrive.declaredGmsComponentsCount)
            put("hmsServicesCount", inDrive.declaredHmsComponentsCount)
            put("gmsMetaDetected", inDrive.gmsMetaDetected)
            put("mapsMetaDetected", inDrive.mapsMetaDetected)
            put("firebaseMetaDetected", inDrive.firebaseMetaDetected)
            put("hmsMetaDetected", inDrive.hmsMetaDetected)
            put("blockers", JSONArray(inDrive.primaryBlockers))
            put("recommendations", JSONArray(inDrive.actionableRecommendations))
            put("unsolvableLimits", JSONArray(inDrive.unsolvableLimits))
            put("permissions", JSONArray().apply {
                inDrive.permissionChecks.forEach { pc ->
                    put(JSONObject().apply {
                        put("permission", pc.permission)
                        put("requested", pc.isRequestedByApp)
                        put("granted", pc.isGranted)
                    })
                }
            })
        })

        root.put("compatibilityMatrix", JSONArray().apply {
            report.compatibilityMatrix.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("serviceName", item.serviceName)
                    put("gmsApi", item.gmsApi)
                    put("alternativeApi", item.alternativeApi)
                    put("status", item.status.name)
                    put("canExternalAppReplace", item.canExternalAppReplace)
                })
            }
        })

        return root.toString(2)
    }

    fun toSnapshotEntity(report: FullDiagnosticReport): DiagnosticSnapshotEntity {
        val gmsPkg = report.gmsPackages.find { it.packageName == "com.google.android.gms" }
        val hmsPkg = report.hmsPackages.find { it.packageName == "com.huawei.hwid" }
        val hmsLbs = report.hmsPackages.find { it.packageName == "com.huawei.lbs" }
        val gpsOn = report.locationProvidersSnapshot.any { it.name == "gps" && it.isEnabled }
        val overallKey = when {
            gmsPkg?.isInstalled == true -> "OK"
            report.inDriveAudit.hmsMetaDetected && hmsPkg?.isInstalled == true -> "PARTIAL"
            else -> "BLOCKED"
        }

        return DiagnosticSnapshotEntity(
            timestampMs = report.timestampMs,
            deviceModel = "${report.device.brand} ${report.device.model}",
            androidVersion = report.device.androidVersion,
            sdkInt = report.device.sdkInt,
            emuiVersion = report.device.emuiVersion ?: "No reportado",
            primaryAbi = report.device.primaryAbi,
            gmsInstalled = gmsPkg?.isInstalled == true,
            gmsVersion = gmsPkg?.versionName ?: "No instalado",
            hmsCoreInstalled = hmsPkg?.isInstalled == true,
            hmsCoreVersion = hmsPkg?.versionName ?: "No instalado",
            hmsLbsInstalled = hmsLbs?.isInstalled == true,
            inDriveInstalled = report.inDriveAudit.packageInfo.isInstalled,
            inDriveVersion = report.inDriveAudit.packageInfo.versionName ?: "No instalado",
            webViewInfo = "${report.device.webViewProviderPackage ?: "N/D"} (${report.device.webViewProviderVersion ?: "N/D"})",
            systemLocationEnabled = report.isSystemLocationEnabled,
            gpsProviderEnabled = gpsOn,
            fineLocationGranted = report.hasFineLocation,
            unresolvedCount = report.unresolvedDependenciesCount,
            overallStatusKey = overallKey,
            summary = report.overallSummary,
            reportText = toPlainText(report),
            reportJson = toJsonString(report)
        )
    }
}
