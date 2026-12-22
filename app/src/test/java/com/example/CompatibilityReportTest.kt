package com.example

import com.example.compatibility.CompatibilityEngine
import com.example.core.DeviceProfile
import com.example.core.InDriveAuditResult
import com.example.core.ProviderState
import com.example.core.ServiceCategory
import com.example.core.ServicePackageInfo
import com.example.data.ReportSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompatibilityReportTest {

    @Test
    fun `buildReport emits all 6 indicators and serializes txt and json`() {
        val device = DeviceProfile(
            manufacturer = "HUAWEI",
            brand = "HUAWEI",
            model = "BNE-LX3",
            device = "HWBNE",
            hardware = "qcom",
            androidVersion = "11",
            sdkInt = 30,
            securityPatch = "2024-01-01",
            emuiVersion = "EmotionUI_12.0.0",
            buildDisplayId = "BNE-LX3 12.0.0(C605E1R3P1patch02)",
            baseVersion = "BNE-LGRP2-OVS",
            primaryAbi = "arm64-v8a",
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
            totalRamMb = 8192,
            availableRamMb = 3200,
            hasActiveNetwork = true,
            networkTypeLabel = "Wi-Fi",
            webViewProviderPackage = "com.huawei.webview",
            webViewProviderVersion = "14.0.0",
            isLikelyHuawei = true,
            isNova10SeDetected = true
        )

        val gms = listOf(
            ServicePackageInfo(
                packageName = "com.google.android.gms",
                displayName = "Google Play Services",
                ecosystem = "GMS",
                category = ServiceCategory.FRAMEWORK,
                isInstalled = false,
                isEnabled = false
            )
        )
        val hms = listOf(
            ServicePackageInfo(
                packageName = "com.huawei.hwid",
                displayName = "HMS Core",
                ecosystem = "HMS",
                category = ServiceCategory.FRAMEWORK,
                isInstalled = true,
                isEnabled = true,
                versionName = "6.12.0.300"
            ),
            ServicePackageInfo(
                packageName = "com.huawei.lbs",
                displayName = "Huawei Location Services",
                ecosystem = "HMS",
                category = ServiceCategory.LOCATION,
                isInstalled = true,
                isEnabled = true,
                versionName = "6.12.0.300"
            )
        )
        val inDrivePkg = ServicePackageInfo(
            packageName = "sinet.startup.inDriver",
            displayName = "inDrive",
            ecosystem = "Objetivo",
            category = ServiceCategory.MAPS,
            isInstalled = true,
            isEnabled = true,
            versionName = "5.80.0"
        )
        val audit = InDriveAuditResult(
            packageInfo = inDrivePkg,
            permissionChecks = emptyList(),
            metaDataFindings = emptyList(),
            declaredGmsComponentsCount = 4,
            declaredHmsComponentsCount = 0,
            gmsMetaDetected = true,
            mapsMetaDetected = true,
            firebaseMetaDetected = true,
            hmsMetaDetected = false,
            primaryBlockers = listOf("GMS ausente"),
            unsolvableLimits = listOf("No se puede suplantar GMS"),
            actionableRecommendations = listOf("Verificar variante HMS en AppGallery")
        )
        val providers = listOf(
            ProviderState("gps", "GPS Hardware", exists = true, isEnabled = true),
            ProviderState("network", "Red", exists = true, isEnabled = true)
        )

        val report = CompatibilityEngine().buildReport(
            device = device,
            gmsPackages = gms,
            hmsPackages = hms,
            systemPackages = emptyList(),
            containerPackages = emptyList(),
            inDriveAudit = audit,
            locationProviders = providers,
            hasCoarseLocation = true,
            hasFineLocation = true,
            hasBackgroundLocation = false,
            isSystemLocationEnabled = true
        )

        assertEquals(6, report.dashboardIndicators.size)
        assertTrue(report.unresolvedDependenciesCount > 0)

        val txt = ReportSerializer.toPlainText(report)
        val json = ReportSerializer.toJsonString(report)
        assertTrue(txt.contains("HUAWEI PLAY COMPATIBILITY"))
        assertTrue(txt.contains("BNE-LX3"))
        assertTrue(json.contains("\"arm64-v8a\""))
        assertTrue(json.contains("\"sinet.startup.inDriver\""))
    }
}
