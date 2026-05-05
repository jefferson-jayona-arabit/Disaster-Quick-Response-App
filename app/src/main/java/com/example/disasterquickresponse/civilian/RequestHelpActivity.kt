package com.example.disasterquickresponse.civilian

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.model.Emergency
import com.example.disasterquickresponse.model.EmergencyStatus
import com.example.disasterquickresponse.model.EmergencyType
import com.example.disasterquickresponse.utils.FirebaseUtils
import com.example.disasterquickresponse.utils.LocationUtils
import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class RequestHelpActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var textAddress: TextView
    private lateinit var spinnerEmergencyType: Spinner
    private lateinit var editDescription: EditText
    private lateinit var imagePreview: ImageView
    private lateinit var buttonTakePhoto: Button
    private lateinit var buttonChoosePhoto: Button
    private lateinit var buttonSubmit: Button
    private lateinit var progressBar: ProgressBar
    
    private var latitude: Double = 0.0
    private var longitude: Double = 0.0
    private var municipality: String = ""
    private var photoUri: Uri? = null
    private var currentPhotoPath: String = ""
    
    companion object {
        private const val CAMERA_PERMISSION_REQUEST_CODE = 101
        private const val STORAGE_PERMISSION_REQUEST_CODE = 102
        private const val CAMERA_REQUEST_CODE = 103
        private const val GALLERY_REQUEST_CODE = 104
        
        private val EMERGENCY_TYPES = arrayOf(
            "Fire", "Flooding", "Earthquake", "Typhoon", "Medical", "Crime", "Other"
        )
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_help)
        
        // Get location data from intent
        latitude = intent.getDoubleExtra("latitude", 0.0)
        longitude = intent.getDoubleExtra("longitude", 0.0)
        municipality = intent.getStringExtra("municipality") ?: ""
        
        // Initialize UI elements
        initUi()
        
        // Set up toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Set up emergency type spinner
        setupEmergencyTypeSpinner()
        
        // Resolve and display address
        resolveAddress()
        
        // Set click listeners
        buttonTakePhoto.setOnClickListener {
            dispatchTakePictureIntent()
        }
        
        buttonChoosePhoto.setOnClickListener {
            openGallery()
        }
        
        buttonSubmit.setOnClickListener {
            submitEmergencyRequest()
        }
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        textAddress = findViewById(R.id.textAddress)
        spinnerEmergencyType = findViewById(R.id.spinnerEmergencyType)
        editDescription = findViewById(R.id.editDescription)
        imagePreview = findViewById(R.id.imagePreview)
        buttonTakePhoto = findViewById(R.id.buttonTakePhoto)
        buttonChoosePhoto = findViewById(R.id.buttonChoosePhoto)
        buttonSubmit = findViewById(R.id.buttonSubmit)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupEmergencyTypeSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, EMERGENCY_TYPES)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerEmergencyType.adapter = adapter
    }
    
    private fun resolveAddress() {
        if (latitude != 0.0 && longitude != 0.0) {
            textAddress.text = getString(R.string.loading_address)
            
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val addressResult = withContext(Dispatchers.IO) {
                        LocationUtils.getFormattedAddressFromCoordinates(
                            this@RequestHelpActivity,
                            latitude,
                            longitude
                        )
                    }
                    
                    if (addressResult.isSuccess) {
                        val address = addressResult.getOrNull()
                        if (address != null) {
                            textAddress.text = address
                        } else {
                            textAddress.text = "Unable to resolve address"
                        }
                    } else {
                        textAddress.text = "Error resolving address"
                    }
                } catch (e: Exception) {
                    textAddress.text = "Error: ${e.message}"
                }
            }
        } else {
            textAddress.text = "Location not available"
        }
    }
    
    private fun dispatchTakePictureIntent() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_REQUEST_CODE
            )
            return
        }
        
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).also { takePictureIntent ->
            takePictureIntent.resolveActivity(packageManager)?.also {
                // Create the File where the photo should go
                val photoFile: File? = try {
                    createImageFile()
                } catch (ex: IOException) {
                    // Error occurred while creating the File
                    Toast.makeText(
                        this,
                        "Error creating image file",
                        Toast.LENGTH_SHORT
                    ).show()
                    null
                }
                
                // Continue only if the File was successfully created
                photoFile?.also {
                    photoUri = FileProvider.getUriForFile(
                        this,
                        "${packageName}.fileprovider",
                        it
                    )
                    takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
                    startActivityForResult(takePictureIntent, CAMERA_REQUEST_CODE)
                }
            }
        }
    }
    
    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File = getExternalFilesDir(null) ?: throw IOException("External storage not available")
        
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        ).apply {
            // Save a file path for use with ACTION_VIEW intents
            currentPhotoPath = absolutePath
        }
    }
    
    private fun openGallery() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                STORAGE_PERMISSION_REQUEST_CODE
            )
            return
        }
        
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, GALLERY_REQUEST_CODE)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (resultCode == Activity.RESULT_OK) {
            when (requestCode) {
                CAMERA_REQUEST_CODE -> {
                    // Image captured and saved to photoUri
                    photoUri?.let {
                        imagePreview.setImageURI(it)
                        imagePreview.visibility = View.VISIBLE
                    }
                }
                GALLERY_REQUEST_CODE -> {
                    // Image selected from gallery
                    data?.data?.let {
                        photoUri = it
                        imagePreview.setImageURI(it)
                        imagePreview.visibility = View.VISIBLE
                    }
                }
            }
        }
    }
    
    private fun submitEmergencyRequest() {
        // Get input values
        val selectedType = spinnerEmergencyType.selectedItem.toString()
        val description = editDescription.text.toString().trim()
        
        // Validate inputs
        if (description.isEmpty()) {
            editDescription.error = "Please describe your emergency"
            editDescription.requestFocus()
            return
        }
        
        // Show progress bar
        progressBar.visibility = View.VISIBLE
        buttonSubmit.isEnabled = false
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                var photoUrl = ""
                
                // Upload photo if available
                if (photoUri != null) {
                    val uploadResult = withContext(Dispatchers.IO) {
                        FirebaseUtils.uploadEmergencyPhoto(photoUri!!)
                    }
                    
                    if (uploadResult.isSuccess) {
                        photoUrl = uploadResult.getOrNull() ?: ""
                    } else {
                        val exception = uploadResult.exceptionOrNull()
                        Toast.makeText(
                            this@RequestHelpActivity,
                            "Failed to upload photo: ${exception?.message ?: "Unknown error"}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                
                // Get current user
                val userResult = withContext(Dispatchers.IO) {
                    FirebaseUtils.getCurrentUserProfile()
                }
                
                if (userResult.isSuccess) {
                    val user = userResult.getOrNull()
                    
                    if (user != null) {
                        // Create emergency object
                        val emergency = Emergency(
                            id = "",
                            type = EmergencyType.valueOf(selectedType.uppercase().replace(" ", "_")),
                            description = description,
                            location = GeoPoint(latitude, longitude),
                            address = textAddress.text.toString(),
                            municipality = municipality,
                            reportedBy = user.id,
                            reporterName = user.name,
                            reporterPhone = user.phone,
                            photoUrl = photoUrl,
                            status = EmergencyStatus.PENDING,
                            timestamp = Timestamp.now(),
                            notes = emptyList()
                        )
                        
                        // Submit emergency request
                        val submitResult = withContext(Dispatchers.IO) {
                            FirebaseUtils.submitEmergencyRequest(emergency)
                        }
                        
                        if (submitResult.isSuccess) {
                            Toast.makeText(
                                this@RequestHelpActivity,
                                "Emergency request submitted successfully",
                                Toast.LENGTH_LONG
                            ).show()
                            
                            // Return to dashboard
                            finish()
                        } else {
                            val exception = submitResult.exceptionOrNull()
                            Toast.makeText(
                                this@RequestHelpActivity,
                                "Failed to submit request: ${exception?.message ?: "Unknown error"}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this@RequestHelpActivity,
                            "Failed to retrieve user profile",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val exception = userResult.exceptionOrNull()
                    Toast.makeText(
                        this@RequestHelpActivity,
                        "Failed to retrieve user profile: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@RequestHelpActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                // Hide progress bar
                progressBar.visibility = View.GONE
                buttonSubmit.isEnabled = true
            }
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            CAMERA_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    dispatchTakePictureIntent()
                } else {
                    Toast.makeText(
                        this,
                        "Camera permission is required to take photos",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            STORAGE_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openGallery()
                } else {
                    Toast.makeText(
                        this,
                        "Storage permission is required to select photos",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}