package com.example.indrive

import android.Manifest
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.InDriveAuditResult
import com.example.core.MetaDataFinding
import com.example.core.PermissionCheckItem
import com.example.core.ServiceCategory
import com.example.core.ServicePackageInfo
import com.example.diagnostics.PackageInspector

class InDriveAuditor(
    private val context: Context,
    private val packageInspector: PackageInspector
) {

    companion object {
        const val INDRIVE_PACKAGE = "sinet.startup.inDriver"
    }

    fun audit(
        gmsPackages: List<ServicePackageInfo>,
        hmsPackages: List<ServicePackageInfo>,
        systemLocationEnabled: Boolean
    ): InDriveAuditResult {
        val pm = context.packageManager
        val baseInfo = packageInspector.inspectPackage(
            packageName = INDRIVE_PACKAGE,
            displayName = "inDrive",
            ecosystem = "Objetivo",
            category = ServiceCategory.MAPS,
            defaultNote = "Paquete objetivo analizado mediante PackageManager sin modificar APK ni firma."
        )

        val detailedInfo = packageInspector.getPackageInfoCompat(
            pm = pm,
            packageName = INDRIVE_PACKAGE,
            includeMetaData = true,
            includePermissions = true
        )

        val gmsInstalled = gmsPackages.any { it.packageName == "com.google.android.gms" && it.isInstalled && it.isEnabled }
        val hmsCoreInstalled = hmsPackages.any { it.packageName == "com.huawei.hwid" && it.isInstalled && it.isEnabled }
        val hmsLbsInstalled = hmsPackages.any { it.packageName == "com.huawei.lbs" && it.isInstalled && it.isEnabled }

        val permissionChecks = inspectRelevantPermissions(detailedInfo)
        val metaFindings = inspectMetaData(detailedInfo)
        val (gmsServicesCount, hmsServicesCount) = inspectDeclaredServicesCounts(pm)

        val gmsMetaDetected = metaFindings.any {
            it.key.contains("com.google.android.gms", ignoreCase = true)
        } || gmsServicesCount > 0

        val mapsMetaDetected = metaFindings.any {
            it.key.contains("geo.API_KEY", ignoreCase = true) ||
                it.key.contains("maps", ignoreCase = true)
        }

        val firebaseMetaDetected = metaFindings.any {
            it.key.contains("firebase", ignoreCase = true) ||
                it.key.contains("messaging", ignoreCase = true)
        }

        val hmsMetaDetected = metaFindings.any {
            it.key.contains("huawei", ignoreCase = true) ||
                it.key.contains("agcg", ignoreCase = true) ||
                it.key.contains("hms", ignoreCase = true)
        } || hmsServicesCount > 0

        val blockers = mutableListOf<String>()
        val recommendations = mutableListOf<String>()

        if (!baseInfo.isInstalled) {
            blockers.add("inDrive ($INDRIVE_PACKAGE) no está instalado o no es visible para el sistema en este dispositivo.")
            recommendations.add("Instala inDrive desde Huawei AppGallery (variante HMS si está disponible) para evitar dependencias rígidas de Google Play.")
        } else {
            if (!gmsInstalled) {
                blockers.add("Google Play Services (com.google.android.gms) no está instalado; las compilaciones de Google Play disparan el aviso de GMS faltante.")
                if (mapsMetaDetected) {
                    blockers.add("Se detectaron metadatos de Google Maps SDK en la app: sin GMS o alternativa de tiles, el mapa puede quedar en blanco o fallar al centrar.")
                }
                if (gmsMetaDetected && !hmsMetaDetected) {
                    blockers.add("Esta compilación de inDrive muestra dependencias GMS visibles sin metadatos HMS equivalentes.")
                    recommendations.add("Comprueba en AppGallery si existe la compilación HMS de inDrive (-h) para reemplazar el APK de Google Play de forma oficial.")
                }
            }

            val fineCheck = permissionChecks.find { it.permission == Manifest.permission.ACCESS_FINE_LOCATION }
            if (fineCheck != null && fineCheck.isRequestedByApp && !fineCheck.isGranted) {
                blockers.add("inDrive no tiene concedido el permiso de ubicación precisa (ACCESS_FINE_LOCATION), lo que provoca búsqueda infinita de GPS.")
                recommendations.add("Abre Ajustes de inDrive > Permisos > Ubicación y activa 'Permitir siempre' o 'Solo en uso' con Ubicación precisa.")
            }

            if (!systemLocationEnabled) {
                blockers.add("Los servicios de ubicación del sistema están desactivados.")
                recommendations.add("Activa Ubicación en EMUI 12 y habilita búsqueda por Wi-Fi/redes móviles para acelerar la fijación GPS.")
            }

            if (hmsCoreInstalled && hmsLbsInstalled) {
                recommendations.add("HMS Core y Huawei LBS están activos: usa el Laboratorio GPS de esta app para confirmar que el hardware Snapdragon 680 obtiene fijación real.")
            } else {
                recommendations.add("Actualiza o instala HMS Core desde AppGallery para disponer de soporte oficial de Location Services (LBS).")
            }
        }

        val unsolvableLimits = listOf(
            "Una aplicación Android normal NO puede interceptar llamadas Binder privadas de inDrive hacia com.google.android.gms.",
            "No es posible reemplazar el Google Maps SDK embebido dentro del APK de inDrive ni inyectar otro proveedor de mapas desde fuera.",
            "No es posible suplantar firmas digitales, certificados de Google ni resultados de Play Integrity / SafetyNet.",
            "Los tokens de notificaciones Firebase Cloud Messaging (FCM) requieren GMS o que el propio desarrollador compile con HMS Push Kit."
        )

        if (recommendations.isEmpty()) {
            recommendations.add("Ejecuta una prueba en vivo en la pestaña Ubicación para verificar señal GNSS y tiempo hasta el primer fix.")
        }

        return InDriveAuditResult(
            packageInfo = baseInfo,
            permissionChecks = permissionChecks,
            metaDataFindings = metaFindings,
            declaredGmsComponentsCount = gmsServicesCount,
            declaredHmsComponentsCount = hmsServicesCount,
            gmsMetaDetected = gmsMetaDetected,
            mapsMetaDetected = mapsMetaDetected,
            firebaseMetaDetected = firebaseMetaDetected,
            hmsMetaDetected = hmsMetaDetected,
            primaryBlockers = blockers,
            unsolvableLimits = unsolvableLimits,
            actionableRecommendations = recommendations
        )
    }

    private fun inspectRelevantPermissions(packageInfo: PackageInfo?): List<PermissionCheckItem> {
        val tracked = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION to "Ubicación precisa (GPS)",
            Manifest.permission.ACCESS_COARSE_LOCATION to "Ubicación aproximada (Red)",
            Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Ubicación en segundo plano",
            Manifest.permission.INTERNET to "Acceso a internet",
            Manifest.permission.ACCESS_NETWORK_STATE to "Estado de red",
            "android.permission.POST_NOTIFICATIONS" to "Notificaciones (Android 13+)"
        )

        val requested = packageInfo?.requestedPermissions?.toList().orEmpty()
        val flags = packageInfo?.requestedPermissionsFlags

        return tracked.map { (perm, label) ->
            val idx = requested.indexOf(perm)
            val isRequested = idx >= 0
            val isGranted = if (isRequested && flags != null && idx < flags.size) {
                (flags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            } else {
                false
            }
            PermissionCheckItem(
                permission = perm,
                label = label,
                isGranted = isGranted,
                isRequestedByApp = isRequested
            )
        }
    }

    private fun inspectMetaData(packageInfo: PackageInfo?): List<MetaDataFinding> {
        val bundle = packageInfo?.applicationInfo?.metaData ?: return emptyList()
        val interesting = mutableListOf<MetaDataFinding>()
        for (key in bundle.keySet()) {
            val lower = key.lowercase()
            val category = when {
                lower.contains("geo.api_key") || lower.contains("maps") -> ServiceCategory.MAPS
                lower.contains("firebase") || lower.contains("messaging") || lower.contains("push") -> ServiceCategory.PUSH
                lower.contains("gms.version") || lower.contains("play") -> ServiceCategory.FRAMEWORK
                lower.contains("huawei") || lower.contains("hms") || lower.contains("agcg") -> ServiceCategory.FRAMEWORK
                lower.contains("location") -> ServiceCategory.LOCATION
                else -> continue
            }
            val rawValue = try {
                @Suppress("DEPRECATION")
                bundle.get(key)?.toString() ?: ""
            } catch (_: Throwable) {
                ""
            }
            // Oculta claves largas de API para no exponer secretos en reportes
            val safePreview = when {
                rawValue.isBlank() -> "(presente)"
                lower.contains("api_key") || rawValue.length > 28 -> "Detectada (${rawValue.length} caracteres)"
                else -> rawValue
            }
            interesting.add(
                MetaDataFinding(
                    key = key,
                    valuePreview = safePreview,
                    category = category,
                    indicatesGmsDependency = lower.contains("google") || lower.contains("gms") || lower.contains("firebase")
                )
            )
        }
        return interesting.sortedBy { it.key }
    }

    private fun inspectDeclaredServicesCounts(pm: PackageManager): Pair<Int, Int> {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    INDRIVE_PACKAGE,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SERVICES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(INDRIVE_PACKAGE, PackageManager.GET_SERVICES)
            }
            val services = info.services.orEmpty()
            val gmsCount = services.count {
                val name = it.name.lowercase()
                name.contains("google") || name.contains("firebase") || name.contains("gms")
            }
            val hmsCount = services.count {
                val name = it.name.lowercase()
                name.contains("huawei") || name.contains("hms")
            }
            gmsCount to hmsCount
        } catch (_: Throwable) {
            0 to 0
        }
    }
}
