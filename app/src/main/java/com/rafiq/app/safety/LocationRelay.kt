package com.rafiq.app.safety

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Periodically refreshes the device's location while live tracking is active and
 * exposes the latest fix to the in-app live map. Locations stay on this device;
 * nothing is uploaded to a server.
 */
@Singleton
class LocationRelay @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _lastLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val lastLocation: StateFlow<Pair<Double, Double>?> = _lastLocation.asStateFlow()

    private val _lastUpdatedAt = MutableStateFlow<Long?>(null)
    val lastUpdatedAt: StateFlow<Long?> = _lastUpdatedAt.asStateFlow()

    private val _isSharing = MutableStateFlow(false)
    val isSharing: StateFlow<Boolean> = _isSharing.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    fun start() {
        if (_isSharing.value) return
        _isSharing.value = true
        job = scope.launch {
            while (isActive && _isSharing.value) {
                refreshLocation()
                delay(UPDATE_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        _isSharing.value = false
        job?.cancel()
        job = null
    }

    @SuppressLint("MissingPermission")
    suspend fun refreshLocation() {
        val location = try {
            val token = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                token.token
            ).await() ?: fusedLocationClient.lastLocation.await()
        } catch (e: Exception) {
            Log.e("LocationRelay", "Location failed", e)
            null
        } ?: return

        _lastLocation.value = location.latitude to location.longitude
        _lastUpdatedAt.value = System.currentTimeMillis()
    }

    private companion object {
        const val UPDATE_INTERVAL_MS = 4_000L
    }
}
