package com.example.disasterquickresponse.utils

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.example.disasterquickresponse.model.Emergency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SmsUtils"

/**
 * Utility class for SMS operations
 */
object SmsUtils {
    /**
     * Check if SMS permissions are granted
     */
    fun hasSmsPermissions(context: Context): Boolean {
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Send SMS to a phone number
     */
    suspend fun sendSms(
        context: Context,
        phoneNumber: String,
        message: String,
        sentIntent: PendingIntent? = null,
        deliveredIntent: PendingIntent? = null
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                if (!hasSmsPermissions(context)) {
                    return@withContext Result.failure(Exception("SMS permissions not granted"))
                }
                
                val smsManager = SmsManager.getDefault()
                
                if (message.length > 160) {
                    // Split message into parts if longer than 160 characters
                    val parts = smsManager.divideMessage(message)
                    smsManager.sendMultipartTextMessage(
                        phoneNumber,
                        null,
                        parts,
                        if (sentIntent != null) List(parts.size) { sentIntent } else null,
                        if (deliveredIntent != null) List(parts.size) { deliveredIntent } else null
                    )
                } else {
                    // Send as a single message
                    smsManager.sendTextMessage(
                        phoneNumber,
                        null,
                        message,
                        sentIntent,
                        deliveredIntent
                    )
                }
                
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "Error sending SMS", e)
                Result.failure(e)
            }
        }
    }
    
    /**
     * Create an emergency alert SMS message
     */
    fun createEmergencyAlertMessage(
        emergency: Emergency,
        location: Location? = null
    ): String {
        val sb = StringBuilder()
        
        sb.appendLine("!!! EMERGENCY ALERT !!!")
        sb.appendLine("Type: ${emergency.type}")
        sb.appendLine("Status: ${emergency.status}")
        
        if (emergency.reporterName.isNotEmpty()) {
            sb.appendLine("Reporter: ${emergency.reporterName}")
        }
        
        if (emergency.reporterPhone.isNotEmpty()) {
            sb.appendLine("Contact: ${emergency.reporterPhone}")
        }
        
        if (emergency.description.isNotEmpty()) {
            sb.appendLine("Description: ${emergency.description}")
        }
        
        if (emergency.address.isNotEmpty()) {
            sb.appendLine("Location: ${emergency.address}")
        } else if (emergency.location != null) {
            sb.appendLine("Coordinates: ${emergency.location.latitude}, ${emergency.location.longitude}")
            
            // Add Google Maps link
            sb.appendLine("Map: https://maps.google.com/?q=${emergency.location.latitude},${emergency.location.longitude}")
        } else if (location != null) {
            sb.appendLine("Coordinates: ${location.latitude}, ${location.longitude}")
            
            // Add Google Maps link
            sb.appendLine("Map: https://maps.google.com/?q=${location.latitude},${location.longitude}")
        }
        
        sb.appendLine("ID: ${emergency.id}")
        sb.appendLine("Time: ${formatTimestamp(emergency.reportTime)}")
        
        return sb.toString()
    }
    
    /**
     * Format timestamp for SMS
     */
    private fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    /**
     * Parse an emergency from an SMS message
     */
    fun parseEmergencyFromSms(message: String, sender: String): Emergency? {
        // Check if the message is an emergency alert
        if (!message.contains("!!! EMERGENCY ALERT !!!")) {
            return null
        }
        
        try {
            // Extract values from the message
            val reporterName = extractValue(message, "Reporter: ")
            val reporterPhone = sender // Use the sender's phone number
            
            val emergencyType = extractValue(message, "Type: ")
            val description = extractValue(message, "Description: ")
            val address = extractValue(message, "Location: ")
            val id = extractValue(message, "ID: ")
            
            // Create emergency object
            return Emergency(
                id = id ?: "",
                reporterId = "",
                reporterName = reporterName ?: "Unknown",
                reporterPhone = reporterPhone,
                type = try {
                    if (emergencyType != null) {
                        Emergency.EmergencyType.valueOf(emergencyType.trim().uppercase())
                    } else {
                        Emergency.EmergencyType.OTHER
                    }
                } catch (e: Exception) {
                    Emergency.EmergencyType.OTHER
                },
                description = description ?: message, // Use full message if description not found
                address = address ?: "Unknown location",
                municipality = "", // Unknown from SMS
                status = Emergency.EmergencyStatus.REPORTED,
                reportTime = System.currentTimeMillis(),
                lastUpdateTime = System.currentTimeMillis(),
                offlineReport = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing emergency from SMS", e)
            return null
        }
    }
    
    /**
     * Extract a value from the SMS text based on a label
     */
    private fun extractValue(message: String, label: String): String? {
        val labelIndex = message.indexOf(label)
        if (labelIndex == -1) return null
        
        val startIndex = labelIndex + label.length
        val endIndex = message.indexOf('\n', startIndex)
        
        return if (endIndex == -1) {
            message.substring(startIndex).trim()
        } else {
            message.substring(startIndex, endIndex).trim()
        }
    }
}