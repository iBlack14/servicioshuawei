package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.webkit.WebView

class DeviceInspector(private val context: Context) {

    fun inspect(): DeviceProfile {
        val emuiVersion = readSystemProperty("ro.build.version.emui")
            ?.ifBlank { null }
        val baseVersion = readSystemProperty("ro.comp.hl.product_base_version")
            ?.ifBlank { null }
            ?: readSystemProperty("ro.build.hw_emui_api_level")?.takeIf { it.isNotBlank() }?.let { "EMUI API $it" }

        val memoryInfo = ActivityManager.MemoryInfo()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        activityManager?.getMemoryInfo(memoryInfo)
        val totalRamMb = memoryInfo.totalMem / (1024L * 1024L)
        val availableRamMb = memoryInfo.availMem / (1024L * 1024L)

        val (hasNetwork, networkLabel) = inspectConnectivity()
        val webViewInfo = readCurrentWebViewPackage()
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()

        val isHuawei = manufacturer.contains("huawei", ignoreCase = true) ||
            brand.contains("huawei", ignoreCase = true) ||
            emuiVersion != null

        val isNova10Se = model.contains("BNE", ignoreCase = true) ||
            model.contains("nova 10 SE", ignoreCase = true)

        return DeviceProfile(
            manufacturer = manufacturer.ifBlank { "Desconocido" },
            brand = brand.ifBlank { "Desconocido" },
            model = model.ifBlank { "Desconocido" },
            device = Build.DEVICE.orEmpty().ifBlank { "Desconocido" },
            hardware = Build.HARDWARE.orEmpty().ifBlank { "Desconocido" },
            androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Desconocida" },
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "No reportado" }
            } else {
                "N/D"
            },
            emuiVersion = emuiVersion,
            buildDisplayId = Build.DISPLAY.orEmpty().ifBlank { "No reportado" },
            baseVersion = baseVersion,
            primaryAbi = abis.firstOrNull() ?: "Desconocida",
            supportedAbis = abis,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            hasActiveNetwork = hasNetwork,
            networkTypeLabel = networkLabel,
            webViewProviderPackage = webViewInfo?.packageName,
            webViewProviderVersion = webViewInfo?.versionName,
            isLikelyHuawei = isHuawei,
            isNova10SeDetected = isNova10Se
        )
    }

    private fun inspectConnectivity(): Pair<Boolean, String> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false to "Sin servicio de red"
            val network = cm.activeNetwork ?: return false to "Sin conexión activa"
            val caps = cm.getNetworkCapabilities(network) ?: return false to "Sin capacidades"
            val label = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> "Otra red"
            }
            val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            validated to if (validated) label else "$label (sin internet)"
        } catch (_: Throwable) {
            false to "No verificable"
        }
    }

    private fun readCurrentWebViewPackage(): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WebView.getCurrentWebViewPackage()
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun readSystemProperty(key: String): String? {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java)
            method.invoke(null, key) as? String
        } catch (_: Throwable) {
            null
        }
    }
}
