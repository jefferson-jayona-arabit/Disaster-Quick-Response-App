package com.example.disasterquickresponse.model

import com.google.firebase.firestore.GeoPoint

data class Municipality(
    val id: String = "",
    val name: String = "",
    val location: GeoPoint = GeoPoint(0.0, 0.0),
    val province: String = "Iloilo",
    val country: String = "Philippines",
    val emergencyContact: String = "911"
)