package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.core.GnssSummary
import com.example.core.LocationLabState
import com.example.core.ProviderState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LocationLabManager(private val context: Context) {

    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _state = MutableStateFlow(LocationLabState())
    val state: StateFlow<LocationLabState> = _state.asStateFlow()

    private var gnssCallback: GnssStatus.Callback? = null

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _state.update { prev ->
                val acc = if (location.hasAccuracy()) location.accuracy else null
                val alt = if (location.hasAltitude()) location.altitude else null
                val spd = if (location.hasSpeed()) location.speed else null
                prev.copy(
                    currentLat = location.latitude,
                    currentLon = location.longitude,
                    currentAccuracyM = acc,
                    currentAltitudeM = alt,
                    currentSpeedMps = spd,
                    currentProvider = location.provider,
                    lastFixTimestampMs = location.time,
                    fixCount = prev.fixCount + 1,
                    lastError = null,
                    diagnosisNote = buildLiveDiagnosisNote(prev, location)
                )
            }
            refreshSnapshot()
        }

        override fun onProviderEnabled(provider: String) {
            refreshSnapshot()
        }

        override fun onProviderDisabled(provider: String) {
            refreshSnapshot()
        }

        @Deprecated("Deprecated in Android API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFinePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasBackgroundPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            hasCoarsePermission() || hasFinePermission()
        }
    }

    fun isSystemLocationEnabled(): Boolean {
        val lm = locationManager ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun snapshotProviders(): List<ProviderState> {
        val lm = locationManager ?: return emptyList()
        val hasAnyPerm = hasCoarsePermission() || hasFinePermission()
        val allProviders = try {
            lm.allProviders.toSet()
        } catch (_: Throwable) {
            emptySet()
        }

        val ordered = linkedMapOf(
            LocationManager.GPS_PROVIDER to "GPS Hardware (GNSS)",
            LocationManager.NETWORK_PROVIDER to "Red (Wi-Fi / Torres móviles)",
            LocationManager.PASSIVE_PROVIDER to "Pasivo (otras apps)",
            "fused" to "Fused del sistema"
        )

        return ordered.map { (id, label) ->
            val exists = allProviders.contains(id)
            val enabled = if (exists) {
                try {
                    lm.isProviderEnabled(id)
                } catch (_: Throwable) {
                    false
                }
            } else {
                false
            }
            val lastLoc: Location? = if (exists && hasAnyPerm && (id != LocationManager.GPS_PROVIDER || hasFinePermission())) {
                try {
                    @SuppressLint("MissingPermission")
                    lm.getLastKnownLocation(id)
                } catch (_: Throwable) {
                    null
                }
            } else {
                null
            }
            ProviderState(
                name = id,
                displayName = label,
                exists = exists,
                isEnabled = enabled,
                lastKnownLat = lastLoc?.latitude,
                lastKnownLon = lastLoc?.longitude,
                lastKnownAccuracyM = lastLoc?.takeIf { it.hasAccuracy() }?.accuracy,
                lastKnownTimeMs = lastLoc?.time
            )
        }
    }

    fun refreshSnapshot() {
        val coarse = hasCoarsePermission()
        val fine = hasFinePermission()
        val bg = hasBackgroundPermission()
        val sysOn = isSystemLocationEnabled()
        val providers = snapshotProviders()

        _state.update { prev ->
            val note = when {
                !sysOn -> "La ubicación del sistema está apagada. Actívala en Ajustes de EMUI 12."
                !coarse && !fine -> "Sin permisos de ubicación. Concede ubicación aproximada o precisa para probar GPS y red."
                prev.isListening && prev.fixCount == 0 ->
                    "Escuchando proveedores disponibles… si tarda más de 30 s, acércate a una ventana/exterior y revisa satélites GNSS."
                prev.fixCount > 0 -> prev.diagnosisNote
                else -> {
                    val gpsOn = providers.any { it.name == LocationManager.GPS_PROVIDER && it.isEnabled }
                    val netOn = providers.any { it.name == LocationManager.NETWORK_PROVIDER && it.isEnabled }
                    when {
                        gpsOn && fine -> "GPS y ubicación precisa listos. Pulsa 'Iniciar prueba en vivo' para medir fijación real."
                        netOn -> "Solo proveedor de red disponible o sin permiso preciso. Puede causar menor precisión en mapas."
                        else -> "No hay proveedores activos de GPS ni de red."
                    }
                }
            }
            prev.copy(
                hasCoarsePermission = coarse,
                hasFinePermission = fine,
                hasBackgroundPermission = bg,
                isLocationEnabledSystem = sysOn,
                providers = providers,
                diagnosisNote = note
            )
        }
    }

    fun setIntervalMs(intervalMs: Long) {
        _state.update { it.copy(selectedIntervalMs = intervalMs) }
        if (_state.value.isListening) {
            stopListening()
            startListening()
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        refreshSnapshot()
        val lm = locationManager ?: run {
            _state.update { it.copy(lastError = "LocationManager no está disponible en este dispositivo.") }
            return
        }
        val fine = hasFinePermission()
        val coarse = hasCoarsePermission()
        if (!fine && !coarse) {
            _state.update {
                it.copy(
                    isListening = false,
                    lastError = "Concede al menos ubicación aproximada o precisa antes de iniciar."
                )
            }
            return
        }
        if (!isSystemLocationEnabled()) {
            _state.update {
                it.copy(
                    isListening = false,
                    lastError = "Activa Ubicación en los ajustes del sistema antes de iniciar."
                )
            }
            return
        }

        stopListening()

        val intervalMs = _state.value.selectedIntervalMs
        var registeredCount = 0
        val targets = mutableListOf<String>()
        if (fine && lm.allProviders.contains(LocationManager.GPS_PROVIDER) && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            targets.add(LocationManager.GPS_PROVIDER)
        }
        if (lm.allProviders.contains(LocationManager.NETWORK_PROVIDER) && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            targets.add(LocationManager.NETWORK_PROVIDER)
        }
        if (lm.allProviders.contains(LocationManager.PASSIVE_PROVIDER)) {
            targets.add(LocationManager.PASSIVE_PROVIDER)
        }

        targets.forEach { provider ->
            try {
                lm.requestLocationUpdates(
                    provider,
                    intervalMs,
                    1f,
                    locationListener,
                    Looper.getMainLooper()
                )
                registeredCount++
            } catch (_: Throwable) {
                // Ignorar proveedor si el sistema lo restringe
            }
        }

        if (fine && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            registerGnssCallback(lm)
        }

        _state.update {
            it.copy(
                isListening = registeredCount > 0,
                lastError = if (registeredCount == 0) "No se pudo registrar ningún proveedor activo." else null,
                diagnosisNote = if (registeredCount > 0) {
                    "Escuchando $registeredCount proveedor(es) cada ${intervalMs / 1000} s mediante Android LocationManager."
                } else {
                    "Sin proveedores disponibles para escucha."
                }
            )
        }
    }

    fun stopListening() {
        val lm = locationManager ?: return
        try {
            lm.removeUpdates(locationListener)
        } catch (_: Throwable) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            gnssCallback?.let { cb ->
                try {
                    lm.unregisterGnssStatusCallback(cb)
                } catch (_: Throwable) {
                }
            }
            gnssCallback = null
        }
        _state.update { it.copy(isListening = false) }
    }

    @SuppressLint("MissingPermission")
    private fun registerGnssCallback(lm: LocationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val callback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                val total = status.satelliteCount
                var used = 0
                var cn0Sum = 0f
                for (i in 0 until total) {
                    if (status.usedInFix(i)) used++
                    cn0Sum += status.getCn0DbHz(i)
                }
                val avg = if (total > 0) cn0Sum / total else 0f
                _state.update {
                    it.copy(
                        gnss = GnssSummary(
                            totalSatellites = total,
                            usedInFix = used,
                            avgCn0DbHz = avg,
                            isSupported = true
                        )
                    )
                }
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lm.registerGnssStatusCallback(ContextCompat.getMainExecutor(context), callback)
            } else {
                @Suppress("DEPRECATION")
                lm.registerGnssStatusCallback(callback)
            }
            gnssCallback = callback
        } catch (_: Throwable) {
            gnssCallback = null
        }
    }

    private fun buildLiveDiagnosisNote(prev: LocationLabState, location: Location): String {
        val accText = if (location.hasAccuracy()) "±${location.accuracy.toInt()} m" else "sin precisión"
        return when {
            location.provider == LocationManager.GPS_PROVIDER ->
                "Fijación GPS real recibida ($accText). El hardware GNSS responde correctamente; si inDrive falla, revisa su permiso o su dependencia GMS."
            location.provider == LocationManager.NETWORK_PROVIDER ->
                "Coordenada por red recibida ($accText). Si no llega señal GPS pura, prueba en exterior para validar satélites GNSS."
            else ->
                "Coordenada recibida vía ${location.provider ?: "sistema"} ($accText)."
        }
    }
}
