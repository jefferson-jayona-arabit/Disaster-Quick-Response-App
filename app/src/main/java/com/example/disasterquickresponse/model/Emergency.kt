package com.example.disasterquickresponse.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

data class Emergency(
    val id: String = "",
    val type: EmergencyType = EmergencyType.OTHER,
    val description: String = "",
    val location: GeoPoint = GeoPoint(0.0, 0.0),
    val address: String = "",
    val municipality: String = "",
    val reportedBy: String = "",
    val reporterName: String = "",
    val reporterPhone: String = "",
    val photoUrl: String = "",
    val status: EmergencyStatus = EmergencyStatus.PENDING,
    val timestamp: Timestamp = Timestamp.now(),
    val notes: List<EmergencyNote> = emptyList()
)

enum class EmergencyType {
    FIRE,
    FLOODING,
    EARTHQUAKE,
    TYPHOON,
    MEDICAL,
    CRIME,
    OTHER
}

enum class EmergencyStatus {
    PENDING,
    ASSIGNED,
    EN_ROUTE,
    ON_SCENE,
    RESOLVED,
    CANCELLED
}

data class EmergencyNote(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val timestamp: Timestamp = Timestamp.now()
)