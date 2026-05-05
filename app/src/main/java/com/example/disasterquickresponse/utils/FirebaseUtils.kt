package com.example.disasterquickresponse.utils

import android.net.Uri
import com.example.disasterquickresponse.model.*
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.*

object FirebaseUtils {
    
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }
    
    // Collection references
    private const val USERS_COLLECTION = "users"
    private const val EMERGENCIES_COLLECTION = "emergencies"
    private const val MUNICIPALITIES_COLLECTION = "municipalities"
    
    // Authentication functions
    
    suspend fun signInWithEmailAndPassword(email: String, password: String): Result<FirebaseUser> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            Result.success(authResult.user!!)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun createUserWithEmailAndPassword(email: String, password: String): Result<FirebaseUser> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            Result.success(authResult.user!!)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun logoutUser() {
        auth.signOut()
    }
    
    fun getCurrentUser(): FirebaseUser? {
        return auth.currentUser
    }
    
    // User functions
    
    suspend fun createUserProfile(
        userId: String,
        name: String,
        email: String,
        phone: String,
        municipality: String,
        role: UserRole,
        specialization: String
    ): Result<Boolean> {
        return try {
            val user = User(
                id = userId,
                name = name,
                email = email,
                phone = phone,
                municipality = municipality,
                role = role,
                specialization = specialization,
                isVerified = role == UserRole.CIVILIAN, // Civilians are auto-verified
                lastActive = System.currentTimeMillis()
            )
            
            firestore.collection(USERS_COLLECTION).document(userId).set(user).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getCurrentUserProfile(): Result<User> {
        val currentUser = getCurrentUser() ?: return Result.failure(IllegalStateException("No user logged in"))
        
        return try {
            val document = firestore.collection(USERS_COLLECTION).document(currentUser.uid).get().await()
            if (document.exists()) {
                val user = document.toObject(User::class.java)
                    ?: return Result.failure(IllegalStateException("Failed to parse user data"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("User profile not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateUserLocation(geoPoint: GeoPoint): Result<Boolean> {
        val currentUser = getCurrentUser() ?: return Result.failure(IllegalStateException("No user logged in"))
        
        return try {
            firestore.collection(USERS_COLLECTION).document(currentUser.uid)
                .update(
                    "lastLocation", geoPoint,
                    "lastActive", System.currentTimeMillis()
                ).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Emergency functions
    
    suspend fun submitEmergencyRequest(emergency: Emergency): Result<String> {
        return try {
            val document = firestore.collection(EMERGENCIES_COLLECTION).document()
            val emergencyWithId = emergency.copy(id = document.id)
            document.set(emergencyWithId).await()
            Result.success(document.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getEmergencyById(emergencyId: String): Result<Emergency> {
        return try {
            val document = firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId).get().await()
            if (document.exists()) {
                val emergency = document.toObject(Emergency::class.java)
                    ?: return Result.failure(IllegalStateException("Failed to parse emergency data"))
                Result.success(emergency)
            } else {
                Result.failure(IllegalStateException("Emergency not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getEmergenciesForMunicipality(municipality: String): Result<List<Emergency>> {
        return try {
            val querySnapshot = firestore.collection(EMERGENCIES_COLLECTION)
                .whereEqualTo("municipality", municipality)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get().await()
            
            val emergencies = querySnapshot.documents.mapNotNull { it.toObject(Emergency::class.java) }
            Result.success(emergencies)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateEmergencyStatus(emergencyId: String, status: EmergencyStatus): Result<Boolean> {
        return try {
            firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId)
                .update("status", status).await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun addEmergencyNote(
        emergencyId: String,
        authorId: String,
        authorName: String,
        content: String
    ): Result<Boolean> {
        return try {
            val note = EmergencyNote(
                id = UUID.randomUUID().toString(),
                authorId = authorId,
                authorName = authorName,
                content = content,
                timestamp = Timestamp.now()
            )
            
            // Get current notes array
            val document = firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId).get().await()
            val emergency = document.toObject(Emergency::class.java)
                ?: return Result.failure(IllegalStateException("Failed to parse emergency data"))
            
            // Add new note to the array
            val notes = emergency.notes.toMutableList()
            notes.add(note)
            
            // Update document
            firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId)
                .update("notes", notes).await()
            
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun addSystemNote(emergencyId: String, content: String): Result<Boolean> {
        return try {
            val note = EmergencyNote(
                id = UUID.randomUUID().toString(),
                authorId = "system",
                authorName = "System",
                content = content,
                timestamp = Timestamp.now()
            )
            
            // Get current notes array
            val document = firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId).get().await()
            val emergency = document.toObject(Emergency::class.java)
                ?: return Result.failure(IllegalStateException("Failed to parse emergency data"))
            
            // Add new note to the array
            val notes = emergency.notes.toMutableList()
            notes.add(note)
            
            // Update document
            firestore.collection(EMERGENCIES_COLLECTION).document(emergencyId)
                .update("notes", notes).await()
            
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun uploadEmergencyPhoto(photoUri: Uri): Result<String> {
        return try {
            val filename = "emergency_${System.currentTimeMillis()}.jpg"
            val storageRef = storage.reference.child("emergency_photos/$filename")
            
            val uploadTask = storageRef.putFile(photoUri).await()
            val downloadUrl = storageRef.downloadUrl.await()
            
            Result.success(downloadUrl.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Municipality functions
    
    suspend fun getMunicipalities(): Result<List<Municipality>> {
        return try {
            val querySnapshot = firestore.collection(MUNICIPALITIES_COLLECTION)
                .orderBy("name")
                .get().await()
            
            val municipalities = querySnapshot.documents.mapNotNull { it.toObject(Municipality::class.java) }
            Result.success(municipalities)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun searchMunicipalities(query: String): Result<List<Municipality>> {
        return try {
            val querySnapshot = firestore.collection(MUNICIPALITIES_COLLECTION)
                .orderBy("name")
                .get().await()
            
            val municipalities = querySnapshot.documents
                .mapNotNull { it.toObject(Municipality::class.java) }
                .filter { it.name.contains(query, ignoreCase = true) }
                
            Result.success(municipalities)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}