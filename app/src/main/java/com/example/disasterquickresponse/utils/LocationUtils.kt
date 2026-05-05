package com.example.disasterquickresponse.utils

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import com.google.firebase.firestore.GeoPoint
import java.io.IOException
import java.util.*

object LocationUtils {
    
    data class LocationResult(
        val isSuccess: Boolean,
        private val location: Location? = null,
        private val exception: Exception? = null
    ) {
        fun getOrNull(): Location? = location
        fun exceptionOrNull(): Exception? = exception
    }
    
    data class AddressResult(
        val isSuccess: Boolean,
        private val address: String? = null,
        private val exception: Exception? = null
    ) {
        fun getOrNull(): String? = address
        fun exceptionOrNull(): Exception? = exception
    }
    
    suspend fun getLastLocation(context: Context): LocationResult {
        return try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            
            val providers = locationManager.getProviders(true)
            var location: Location? = null
            
            for (provider in providers) {
                val l = locationManager.getLastKnownLocation(provider) ?: continue
                if (location == null || l.accuracy < location.accuracy) {
                    location = l
                }
            }
            
            if (location != null) {
                LocationResult(true, location)
            } else {
                LocationResult(false, exception = IllegalStateException("Location not available"))
            }
        } catch (e: SecurityException) {
            LocationResult(false, exception = e)
        } catch (e: Exception) {
            LocationResult(false, exception = e)
        }
    }
    
    suspend fun getFormattedAddressFromLocation(context: Context, location: Location): AddressResult {
        return getFormattedAddressFromCoordinates(context, location.latitude, location.longitude)
    }
    
    suspend fun getFormattedAddressFromCoordinates(
        context: Context,
        latitude: Double,
        longitude: Double
    ): AddressResult {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            
            if (addresses != null && addresses.isNotEmpty()) {
                val address = addresses[0]
                val sb = StringBuilder()
                
                for (i in 0..address.maxAddressLineIndex) {
                    sb.append(address.getAddressLine(i))
                    if (i < address.maxAddressLineIndex) {
                        sb.append(", ")
                    }
                }
                
                AddressResult(true, sb.toString())
            } else {
                AddressResult(false, exception = IllegalStateException("No address found"))
            }
        } catch (e: IOException) {
            AddressResult(false, exception = e)
        } catch (e: Exception) {
            AddressResult(false, exception = e)
        }
    }
    
    suspend fun getMunicipalityFromLocation(context: Context, location: Location): AddressResult {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            
            if (addresses != null && addresses.isNotEmpty()) {
                val address = addresses[0]
                // Locality usually represents the city/municipality
                val municipality = address.locality ?: address.subAdminArea ?: address.adminArea
                
                if (municipality != null) {
                    AddressResult(true, municipality)
                } else {
                    AddressResult(false, exception = IllegalStateException("Municipality not found"))
                }
            } else {
                AddressResult(false, exception = IllegalStateException("No address found"))
            }
        } catch (e: IOException) {
            AddressResult(false, exception = e)
        } catch (e: Exception) {
            AddressResult(false, exception = e)
        }
    }
    
    fun locationToGeoPoint(location: Location): GeoPoint {
        return GeoPoint(location.latitude, location.longitude)
    }
}