package com.example.disasterquickresponse.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.disasterquickresponse.model.Emergency
import com.example.disasterquickresponse.model.EmergencyStatus
import com.example.disasterquickresponse.model.EmergencyType
import com.example.disasterquickresponse.utils.SmsUtils
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

/**
 * Broadcast receiver to handle emergency SMS messages
 */
class EmergencyBroadcastReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "EmergencyReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            // Extract SMS messages from the intent
            val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            
            for (message in smsMessages) {
                val sender = message.originatingAddress ?: continue
                val body = message.messageBody ?: continue
                
                // Parse emergency from SMS
                val emergency = SmsUtils.parseEmergencyFromSms(body, sender)
                
                if (emergency != null) {
                    // Save to local database or sync with Firestore if available
                    saveEmergencyToFirestore(emergency)
                    
                    // Send a notification to user (implementation will depend on notification setup)
                    // NotificationUtils.showEmergencyNotification(context, emergency)
                    
                    Log.d(TAG, "Emergency SMS processed: ${emergency.id}")
                }
            }
        }
    }
    
    /**
     * Parse an emergency from an SMS message
     */
    private fun extractEmergencyFromSms(message: String, sender: String): Emergency? {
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
                id = id ?: UUID.randomUUID().toString(),
                reporterId = "",
                reporterName = reporterName ?: "Unknown",
                reporterPhone = reporterPhone,
                type = try {
                    if (emergencyType != null) {
                        EmergencyType.valueOf(emergencyType.trim().uppercase())
                    } else {
                        EmergencyType.OTHER
                    }
                } catch (e: Exception) {
                    EmergencyType.OTHER
                },
                description = description ?: message, // Use full message if description not found
                address = address ?: "Unknown location",
                municipality = "", // Unknown from SMS
                status = EmergencyStatus.REPORTED,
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
    
    /**
     * Save emergency to Firestore if we have connectivity
     */
    private fun saveEmergencyToFirestore(emergency: Emergency) {
        try {
            val firestore = FirebaseFirestore.getInstance()
            firestore.collection("emergencies")
                .document(emergency.id)
                .set(emergency.toMap())
                .addOnSuccessListener {
                    Log.d(TAG, "Emergency saved to Firestore: ${emergency.id}")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error saving emergency to Firestore", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing Firestore", e)
        }
    }
}