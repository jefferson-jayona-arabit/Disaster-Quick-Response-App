package com.example.disasterquickresponse.model

import com.google.firebase.firestore.GeoPoint

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val municipality: String = "",
    val role: UserRole = UserRole.CIVILIAN,
    val specialization: String = "",
    val isVerified: Boolean = false,
    val lastLocation: GeoPoint? = null,
    val lastActive: Long = System.currentTimeMillis()
)