package com.rafiq.app.safety

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.rafiq.app.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Foreground service that keeps [LocationRelay] refreshing the device's location
 * while live tracking is active, even when the app is backgrounded. The live map
 * reads these on-device fixes.
 */
@AndroidEntryPoint
class LocationShareService : Service() {

    @Inject
    lateinit var locationRelay: LocationRelay

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        RafiqChannels.ensure(
            this, RafiqChannels.LIVE_LOCATION,
            "Live location", "Keeps your location updated for the in-app live map"
        )
        val notification = NotificationCompat.Builder(this, RafiqChannels.LIVE_LOCATION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Live location is on")
            .setContentText("RAFIQ is keeping your location current for the live map")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        startForeground(NOTIFICATION_LIVE_LOCATION, notification)
        locationRelay.start()
        return START_STICKY
    }

    override fun onDestroy() {
        locationRelay.stop()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_LIVE_LOCATION = 1003
    }
}
