package com.example.core

enum class CheckStatus(val label: String) {
    OK("Operativo"),
    PARTIAL("Parcial"),
    WARNING("Pendiente"),
    BLOCKED("Bloqueado"),
    MISSING("No instalado")
}

enum class ServiceCategory(val label: String) {
    LOCATION("Ubicación"),
    MAPS("Mapas"),
    PUSH("Notificaciones"),
    AUTH("Autenticación"),
    INTEGRITY("Integridad"),
    WEBVIEW("WebView"),
    FRAMEWORK("Servicios base")
}

data class ServicePackageInfo(
    val packageName: String,
    val displayName: String,
    val ecosystem: String, // "GMS", "HMS", "Sistema", "Contenedor"
    val category: ServiceCategory,
    val isInstalled: Boolean,
    val isEnabled: Boolean,
    val versionName: String? = null,
    val versionCode: Long? = null,
    val signatureSha256Short: String? = null,
    val firstInstallTimeMs: Long? = null,
    val lastUpdateTimeMs: Long? = null,
    val note: String = ""
) {
    val status: CheckStatus
        get() = when {
            !isInstalled -> CheckStatus.MISSING
            !isEnabled -> CheckStatus.WARNING
            else -> CheckStatus.OK
        }
}

data class DeviceProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val hardware: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val emuiVersion: String?,
    val buildDisplayId: String,
    val baseVersion: String?,
    val primaryAbi: String,
    val supportedAbis: List<String>,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val hasActiveNetwork: Boolean,
    val networkTypeLabel: String,
    val webViewProviderPackage: String?,
    val webViewProviderVersion: String?,
    val isLikelyHuawei: Boolean,
    val isNova10SeDetected: Boolean
)

data class PermissionCheckItem(
    val permission: String,
    val label: String,
    val isGranted: Boolean,
    val isRequestedByApp: Boolean
)

data class MetaDataFinding(
    val key: String,
    val valuePreview: String,
    val category: ServiceCategory,
    val indicatesGmsDependency: Boolean
)

data class InDriveAuditResult(
    val packageInfo: ServicePackageInfo,
    val permissionChecks: List<PermissionCheckItem>,
    val metaDataFindings: List<MetaDataFinding>,
    val declaredGmsComponentsCount: Int,
    val declaredHmsComponentsCount: Int,
    val gmsMetaDetected: Boolean,
    val mapsMetaDetected: Boolean,
    val firebaseMetaDetected: Boolean,
    val hmsMetaDetected: Boolean,
    val primaryBlockers: List<String>,
    val unsolvableLimits: List<String>,
    val actionableRecommendations: List<String>
)

data class CompatibilityEntry(
    val id: String,
    val serviceName: String,
    val category: ServiceCategory,
    val gmsApi: String,
    val alternativeApi: String,
    val status: CheckStatus,
    val canExternalAppReplace: Boolean,
    val summary: String,
    val impactOnInDrive: String
)

data class DashboardIndicator(
    val id: String,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val status: CheckStatus,
    val targetTab: Int
)

data class ProviderState(
    val name: String,
    val displayName: String,
    val exists: Boolean,
    val isEnabled: Boolean,
    val lastKnownLat: Double? = null,
    val lastKnownLon: Double? = null,
    val lastKnownAccuracyM: Float? = null,
    val lastKnownTimeMs: Long? = null
)

data class GnssSummary(
    val totalSatellites: Int = 0,
    val usedInFix: Int = 0,
    val avgCn0DbHz: Float = 0f,
    val isSupported: Boolean = false
)

data class LocationLabState(
    val hasCoarsePermission: Boolean = false,
    val hasFinePermission: Boolean = false,
    val hasBackgroundPermission: Boolean = false,
    val isLocationEnabledSystem: Boolean = false,
    val isListening: Boolean = false,
    val selectedIntervalMs: Long = 3000L,
    val providers: List<ProviderState> = emptyList(),
    val currentLat: Double? = null,
    val currentLon: Double? = null,
    val currentAccuracyM: Float? = null,
    val currentAltitudeM: Double? = null,
    val currentSpeedMps: Float? = null,
    val currentProvider: String? = null,
    val lastFixTimestampMs: Long? = null,
    val fixCount: Int = 0,
    val gnss: GnssSummary = GnssSummary(),
    val diagnosisNote: String = "Inicia una prueba o concede permisos para verificar GPS y red.",
    val lastError: String? = null
)

data class AdbCommandItem(
    val title: String,
    val purpose: String,
    val command: String
)

data class FullDiagnosticReport(
    val timestampMs: Long,
    val device: DeviceProfile,
    val gmsPackages: List<ServicePackageInfo>,
    val hmsPackages: List<ServicePackageInfo>,
    val systemPackages: List<ServicePackageInfo>,
    val containerPackages: List<ServicePackageInfo>,
    val inDriveAudit: InDriveAuditResult,
    val compatibilityMatrix: List<CompatibilityEntry>,
    val dashboardIndicators: List<DashboardIndicator>,
    val locationProvidersSnapshot: List<ProviderState>,
    val hasCoarseLocation: Boolean,
    val hasFineLocation: Boolean,
    val hasBackgroundLocation: Boolean,
    val isSystemLocationEnabled: Boolean,
    val unresolvedDependenciesCount: Int,
    val overallSummary: String
)
