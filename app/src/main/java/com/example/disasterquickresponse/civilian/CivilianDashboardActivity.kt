package com.example.disasterquickresponse.civilian

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.disasterquickresponse.MainActivity
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.utils.FirebaseUtils
import com.example.disasterquickresponse.utils.LocationUtils
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CivilianDashboardActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var textAddress: TextView
    private lateinit var textMunicipality: TextView
    private lateinit var buttonRefreshLocation: Button
    private lateinit var buttonRequestHelp: Button
    private lateinit var buttonFindEmergencyNumber: Button
    private lateinit var progressBar: ProgressBar
    
    private var currentLocation: Location? = null
    private var currentMunicipality: String = ""
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 100
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_civilian_dashboard)
        
        // Initialize UI elements
        initUi()
        
        // Set up toolbar
        setSupportActionBar(toolbar)
        
        // Set click listeners
        buttonRefreshLocation.setOnClickListener {
            getLocationWithPermissionCheck()
        }
        
        buttonRequestHelp.setOnClickListener {
            navigateToRequestHelp()
        }
        
        buttonFindEmergencyNumber.setOnClickListener {
            navigateToEmergencyCall()
        }
        
        // Request location on start
        getLocationWithPermissionCheck()
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        textAddress = findViewById(R.id.textAddress)
        textMunicipality = findViewById(R.id.textMunicipality)
        buttonRefreshLocation = findViewById(R.id.buttonRefreshLocation)
        buttonRequestHelp = findViewById(R.id.buttonRequestHelp)
        buttonFindEmergencyNumber = findViewById(R.id.buttonFindEmergencyNumber)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun getLocationWithPermissionCheck() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // Request the permission
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST_CODE
            )
        } else {
            // Permission is already granted
            getCurrentLocation()
        }
    }
    
    private fun getCurrentLocation() {
        progressBar.visibility = View.VISIBLE
        textAddress.text = getString(R.string.detecting_your_location)
        textMunicipality.text = getString(R.string.municipality_unknown)
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val locationResult = withContext(Dispatchers.IO) {
                    LocationUtils.getLastLocation(this@CivilianDashboardActivity)
                }
                
                if (locationResult.isSuccess) {
                    val location = locationResult.getOrNull()
                    if (location != null) {
                        currentLocation = location
                        
                        // Update Firebase with the location
                        updateLocationInFirebase(location)
                        
                        // Get address from location
                        val addressResult = withContext(Dispatchers.IO) {
                            LocationUtils.getFormattedAddressFromLocation(this@CivilianDashboardActivity, location)
                        }
                        
                        if (addressResult.isSuccess) {
                            val address = addressResult.getOrNull()
                            if (address != null) {
                                textAddress.text = address
                            } else {
                                textAddress.text = getString(R.string.loading_address)
                            }
                        } else {
                            textAddress.text = getString(R.string.loading_address)
                        }
                        
                        // Get municipality from location
                        val municipalityResult = withContext(Dispatchers.IO) {
                            LocationUtils.getMunicipalityFromLocation(this@CivilianDashboardActivity, location)
                        }
                        
                        if (municipalityResult.isSuccess) {
                            val municipality = municipalityResult.getOrNull()
                            if (municipality != null) {
                                currentMunicipality = municipality
                                textMunicipality.text = getString(R.string.municipality_unknown) + " " + municipality
                            } else {
                                textMunicipality.text = getString(R.string.municipality_unknown)
                            }
                        } else {
                            textMunicipality.text = getString(R.string.municipality_unknown)
                        }
                    } else {
                        Toast.makeText(
                            this@CivilianDashboardActivity,
                            "Location is null. Please try again.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    val exception = locationResult.exceptionOrNull()
                    Toast.makeText(
                        this@CivilianDashboardActivity,
                        "Error getting location: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@CivilianDashboardActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private suspend fun updateLocationInFirebase(location: Location) {
        try {
            val geoPoint = LocationUtils.locationToGeoPoint(location)
            withContext(Dispatchers.IO) {
                FirebaseUtils.updateUserLocation(geoPoint)
            }
        } catch (e: Exception) {
            // Log error but don't display to user
            e.printStackTrace()
        }
    }
    
    private fun navigateToRequestHelp() {
        val intent = Intent(this, RequestHelpActivity::class.java)
        if (currentLocation != null) {
            intent.putExtra("latitude", currentLocation?.latitude)
            intent.putExtra("longitude", currentLocation?.longitude)
        }
        intent.putExtra("municipality", currentMunicipality)
        startActivity(intent)
    }
    
    private fun navigateToEmergencyCall() {
        val intent = Intent(this, EmergencyCallActivity::class.java)
        intent.putExtra("municipality", currentMunicipality)
        startActivity(intent)
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission was granted
                getCurrentLocation()
            } else {
                // Permission was denied
                Toast.makeText(
                    this,
                    "Location permission is required to determine your location.",
                    Toast.LENGTH_LONG
                ).show()
                textAddress.text = "Location permission denied"
                textMunicipality.text = getString(R.string.municipality_unknown)
            }
        }
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.civilian_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun logout() {
        FirebaseUtils.logoutUser()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}