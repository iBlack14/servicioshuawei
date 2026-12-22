package com.example.diagnostics

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.ServiceCategory
import com.example.core.ServicePackageInfo
import java.security.MessageDigest

class PackageInspector(private val context: Context) {

    fun inspectGmsEcosystem(): List<ServicePackageInfo> = listOf(
        inspectPackage(
            packageName = "com.google.android.gms",
            displayName = "Google Play Services",
            ecosystem = "GMS",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Requerido por APIs propietarias de mapas, Fused Location e integridad."
        ),
        inspectPackage(
            packageName = "com.google.android.gsf",
            displayName = "Google Services Framework",
            ecosystem = "GMS",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Base de identidad de servicios de Google y push heredado."
        ),
        inspectPackage(
            packageName = "com.android.vending",
            displayName = "Google Play Store",
            ecosystem = "GMS",
            category = ServiceCategory.INTEGRITY,
            defaultNote = "Usado para licencias, Play Integrity y actualizaciones de Play Services."
        ),
        inspectPackage(
            packageName = "com.google.android.apps.maps",
            displayName = "Google Maps (App)",
            ecosystem = "GMS",
            category = ServiceCategory.MAPS,
            defaultNote = "App externa de navegación; el mapa embebido usa el SDK interno de GMS."
        )
    )

    fun inspectSystemWebPackages(): List<ServicePackageInfo> = listOf(
        inspectPackage(
            packageName = "com.google.android.webview",
            displayName = "Android System WebView",
            ecosystem = "Sistema",
            category = ServiceCategory.WEBVIEW,
            defaultNote = "Motor web estándar usado por vistas híbridas y flujos de acceso."
        ),
        inspectPackage(
            packageName = "com.huawei.webview",
            displayName = "Huawei WebView",
            ecosystem = "HMS",
            category = ServiceCategory.WEBVIEW,
            defaultNote = "Motor web alternativo de EMUI 12 / HMS."
        )
    )

    fun inspectCompatibilityContainers(): List<ServicePackageInfo> = listOf(
        inspectPackage(
            packageName = "com.gbox.android",
            displayName = "GBox (Contenedor)",
            ecosystem = "Contenedor",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Solo informativo. Esta app no usa ni requiere GBox."
        ),
        inspectPackage(
            packageName = "com.gspace.android",
            displayName = "GSpace (Contenedor)",
            ecosystem = "Contenedor",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Solo informativo. Esta app no usa ni requiere máquinas virtuales."
        ),
        inspectPackage(
            packageName = "org.microg.gms.core",
            displayName = "microG Services Core",
            ecosystem = "Contenedor",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Implementación abierta opcional; solo se informa su presencia."
        )
    )

    fun inspectPackage(
        packageName: String,
        displayName: String,
        ecosystem: String,
        category: ServiceCategory,
        defaultNote: String = ""
    ): ServicePackageInfo {
        val pm = context.packageManager
        val info = getPackageInfoCompat(pm, packageName, includeSignatures = true)
            ?: return ServicePackageInfo(
                packageName = packageName,
                displayName = displayName,
                ecosystem = ecosystem,
                category = category,
                isInstalled = false,
                isEnabled = false,
                note = defaultNote
            )

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

        val enabled = try {
            info.applicationInfo?.enabled ?: true
        } catch (_: Throwable) {
            true
        }

        return ServicePackageInfo(
            packageName = packageName,
            displayName = displayName,
            ecosystem = ecosystem,
            category = category,
            isInstalled = true,
            isEnabled = enabled,
            versionName = info.versionName ?: "Sin versión",
            versionCode = versionCode,
            signatureSha256Short = extractSignatureShort(info),
            firstInstallTimeMs = info.firstInstallTime,
            lastUpdateTimeMs = info.lastUpdateTime,
            note = defaultNote
        )
    }

    fun getPackageInfoCompat(
        pm: PackageManager,
        packageName: String,
        includeSignatures: Boolean = false,
        includeMetaData: Boolean = false,
        includePermissions: Boolean = false
    ): PackageInfo? {
        return try {
            var flags = 0L
            if (includeSignatures) {
                flags = flags or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                } else {
                    @Suppress("DEPRECATION")
                    PackageManager.GET_SIGNATURES.toLong()
                }
            }
            if (includeMetaData) {
                flags = flags or PackageManager.GET_META_DATA.toLong()
            }
            if (includePermissions) {
                flags = flags or PackageManager.GET_PERMISSIONS.toLong()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags.toInt())
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractSignatureShort(info: PackageInfo): String? {
        return try {
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo ?: return null
                val list = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                list?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null

            val digest = MessageDigest.getInstance("SHA-256").digest(sigBytes)
            digest.take(8).joinToString(":") { "%02X".format(it) }
        } catch (_: Throwable) {
            null
        }
    }
}
