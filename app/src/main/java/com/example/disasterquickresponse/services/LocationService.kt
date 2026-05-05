package com.example.disasterquickresponse.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.utils.FirebaseUtils
import com.example.disasterquickresponse.utils.LocationUtils
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LocationService : Service() {
    
    private val NOTIFICATION_ID = 1
    private val CHANNEL_ID = "location_service_channel"
    
    private lateinit var locationCallback: LocationCallback
    
    override fun onCreate() {
        super.onCreate()
        
        // Create the location callback
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    // Update location in Firebase
                    val geoPoint = LocationUtils.locationToGeoPoint(location)
                    CoroutineScope(Dispatchers.IO).launch {
                        FirebaseUtils.updateUserLocation(geoPoint)
                    }
                }
            }
        }
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Create notification channel (for Android 8.0 and above)
        createNotificationChannel()
        
        // Create a notification
        val notification = createNotification()
        
        // Start as a foreground service with the notification
        startForeground(NOTIFICATION_ID, notification)
        
        // Start location updates
        startLocationUpdates()
        
        return START_STICKY
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Location Service"
            val descriptionText = "Tracks your location for emergency services"
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Disaster Quick Response")
            .setContentText("Tracking your location for emergency services")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
    
    private fun startLocationUpdates() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                LocationUtils.requestLocationUpdates(this@LocationService, locationCallback)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Remove location updates
        LocationUtils.removeLocationUpdates(locationCallback)
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}