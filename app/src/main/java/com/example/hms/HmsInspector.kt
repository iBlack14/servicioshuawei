package com.example.hms

import com.example.core.ServiceCategory
import com.example.core.ServicePackageInfo
import com.example.diagnostics.PackageInspector

class HmsInspector(private val packageInspector: PackageInspector) {

    fun inspectHmsEcosystem(): List<ServicePackageInfo> = listOf(
        packageInspector.inspectPackage(
            packageName = "com.huawei.hwid",
            displayName = "HMS Core",
            ecosystem = "HMS",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Núcleo oficial de servicios Huawei (necesario para variante HMS de apps)."
        ),
        packageInspector.inspectPackage(
            packageName = "com.huawei.lbs",
            displayName = "Huawei Location Services (LBS)",
            ecosystem = "HMS",
            category = ServiceCategory.LOCATION,
            defaultNote = "Proveedor nativo Huawei de localización por red y asistencia GNSS."
        ),
        packageInspector.inspectPackage(
            packageName = "com.huawei.maps.app",
            displayName = "Petal Maps",
            ecosystem = "HMS",
            category = ServiceCategory.MAPS,
            defaultNote = "Aplicación oficial de mapas de Huawei (alternativa de navegación)."
        ),
        packageInspector.inspectPackage(
            packageName = "com.huawei.android.pushagent",
            displayName = "Huawei Push Agent",
            ecosystem = "HMS",
            category = ServiceCategory.PUSH,
            defaultNote = "Servicio de notificaciones push HMS (alternativa a FCM en apps adaptadas)."
        ),
        packageInspector.inspectPackage(
            packageName = "com.huawei.appmarket",
            displayName = "Huawei AppGallery",
            ecosystem = "HMS",
            category = ServiceCategory.INTEGRITY,
            defaultNote = "Tienda oficial para obtener HMS Core y variantes compiladas con HMS."
        ),
        packageInspector.inspectPackage(
            packageName = "com.huawei.systemmanager",
            displayName = "EMUI System Manager",
            ecosystem = "HMS",
            category = ServiceCategory.FRAMEWORK,
            defaultNote = "Administra inicio automático, ahorro de batería y ubicación en segundo plano."
        )
    )
}
