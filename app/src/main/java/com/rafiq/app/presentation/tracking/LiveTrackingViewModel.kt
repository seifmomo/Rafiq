package com.rafiq.app.presentation.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rafiq.app.safety.LocationRelay
import com.rafiq.app.safety.LocationShareService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class LiveTrackingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val locationRelay: LocationRelay
) : ViewModel() {

    /** Latest on-device location fix, or null before the first fix arrives. */
    val marker: StateFlow<Pair<Double, Double>?> = locationRelay.lastLocation
        .stateIn(viewModelScope, SharingStarted.Eagerly, locationRelay.lastLocation.value)

    val sharing: StateFlow<Boolean> = locationRelay.isSharing
        .stateIn(viewModelScope, SharingStarted.Eagerly, locationRelay.isSharing.value)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val lastUpdateText: StateFlow<String> = combine(
        locationRelay.lastLocation,
        locationRelay.lastUpdatedAt
    ) { loc, ts ->
        if (loc == null || ts == null) "No location fix yet"
        else "Updated ${formatTime(ts)}"
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "No location fix yet")

    @SuppressLint("MissingPermission")
    fun startSharing() {
        if (locationRelay.isSharing.value) return
        if (!hasLocationPermission()) {
            _error.value = "Location permission is required to show your position on the map."
            return
        }
        _error.value = null
        try {
            ContextCompat.startForegroundService(
                context,
                Intent(context, LocationShareService::class.java)
            )
        } catch (e: Exception) {
            _error.value = "Couldn't start live location: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    fun stopSharing() {
        _error.value = null
        locationRelay.stop()
        context.stopService(Intent(context, LocationShareService::class.java))
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }
}

private fun formatTime(ts: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ts))
