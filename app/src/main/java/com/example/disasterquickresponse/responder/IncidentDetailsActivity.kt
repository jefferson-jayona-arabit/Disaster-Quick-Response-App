package com.example.disasterquickresponse.responder

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.model.Emergency
import com.example.disasterquickresponse.model.EmergencyNote
import com.example.disasterquickresponse.model.EmergencyStatus
import com.example.disasterquickresponse.utils.FirebaseUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class IncidentDetailsActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var textType: TextView
    private lateinit var textStatus: TextView
    private lateinit var textAddress: TextView
    private lateinit var textDescription: TextView
    private lateinit var textReporter: TextView
    private lateinit var textTimestamp: TextView
    private lateinit var imageEmergency: ImageView
    private lateinit var buttonViewLocation: Button
    private lateinit var buttonContact: Button
    private lateinit var buttonUpdateStatus: Button
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var layoutAddNote: LinearLayout
    private lateinit var editNote: EditText
    private lateinit var buttonAddNote: Button
    private lateinit var progressBar: ProgressBar
    
    private lateinit var emergency: Emergency
    private var emergencyId: String = ""
    private val notes = ArrayList<EmergencyNote>()
    private lateinit var adapter: NotesAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_incident_details)
        
        // Get emergency ID from intent
        emergencyId = intent.getStringExtra("emergency_id") ?: ""
        if (emergencyId.isEmpty()) {
            Toast.makeText(this, "Invalid emergency ID", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        // Initialize UI elements
        initUi()
        
        // Set up toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Set up RecyclerView
        setupRecyclerView()
        
        // Set click listeners
        buttonViewLocation.setOnClickListener {
            openMapsWithLocation()
        }
        
        buttonContact.setOnClickListener {
            contactReporter()
        }
        
        buttonUpdateStatus.setOnClickListener {
            showStatusUpdateDialog()
        }
        
        buttonAddNote.setOnClickListener {
            addNote()
        }
        
        // Load emergency details
        loadEmergencyDetails()
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        textType = findViewById(R.id.textType)
        textStatus = findViewById(R.id.textStatus)
        textAddress = findViewById(R.id.textAddress)
        textDescription = findViewById(R.id.textDescription)
        textReporter = findViewById(R.id.textReporter)
        textTimestamp = findViewById(R.id.textTimestamp)
        imageEmergency = findViewById(R.id.imageEmergency)
        buttonViewLocation = findViewById(R.id.buttonViewLocation)
        buttonContact = findViewById(R.id.buttonContact)
        buttonUpdateStatus = findViewById(R.id.buttonUpdateStatus)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        layoutAddNote = findViewById(R.id.layoutAddNote)
        editNote = findViewById(R.id.editNote)
        buttonAddNote = findViewById(R.id.buttonAddNote)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupRecyclerView() {
        recyclerViewNotes.layoutManager = LinearLayoutManager(this)
        adapter = NotesAdapter(notes)
        recyclerViewNotes.adapter = adapter
    }
    
    private fun loadEmergencyDetails() {
        progressBar.visibility = View.VISIBLE
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FirebaseUtils.getEmergencyById(emergencyId)
                }
                
                if (result.isSuccess) {
                    result.getOrNull()?.let {
                        emergency = it
                        displayEmergencyDetails(it)
                    } ?: run {
                        Toast.makeText(
                            this@IncidentDetailsActivity,
                            "Emergency not found",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    Toast.makeText(
                        this@IncidentDetailsActivity,
                        "Error loading details: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@IncidentDetailsActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private fun displayEmergencyDetails(emergency: Emergency) {
        // Set title
        title = "Incident Details"
        
        // Display basic information
        textType.text = emergency.type.toString().replace("_", " ")
        updateStatusText(emergency.status)
        textAddress.text = emergency.address
        textDescription.text = emergency.description
        textReporter.text = "Reported by: ${emergency.reporterName}"
        
        // Format and display timestamp
        val date = emergency.timestamp.toDate()
        val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        textTimestamp.text = "Reported on: ${dateFormat.format(date)}"
        
        // Load photo if available
        if (emergency.photoUrl.isNotEmpty()) {
            Glide.with(this)
                .load(emergency.photoUrl)
                .placeholder(R.drawable.ic_photo_placeholder)
                .error(R.drawable.ic_photo_error)
                .into(imageEmergency)
            imageEmergency.visibility = View.VISIBLE
        } else {
            imageEmergency.visibility = View.GONE
        }
        
        // Load notes
        notes.clear()
        notes.addAll(emergency.notes)
        adapter.notifyDataSetChanged()
    }
    
    private fun updateStatusText(status: EmergencyStatus) {
        textStatus.text = status.toString().replace("_", " ")
        
        // Change status text color based on status
        val colorRes = when (status) {
            EmergencyStatus.PENDING -> R.color.status_pending
            EmergencyStatus.ASSIGNED -> R.color.status_assigned
            EmergencyStatus.EN_ROUTE -> R.color.status_en_route
            EmergencyStatus.ON_SCENE -> R.color.status_on_scene
            EmergencyStatus.RESOLVED -> R.color.status_resolved
            EmergencyStatus.CANCELLED -> R.color.status_cancelled
        }
        
        textStatus.setTextColor(ContextCompat.getColor(this, colorRes))
    }
    
    private fun openMapsWithLocation() {
        val latitude = emergency.location.latitude
        val longitude = emergency.location.longitude
        
        val gmmIntentUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
        mapIntent.setPackage("com.google.android.apps.maps")
        
        if (mapIntent.resolveActivity(packageManager) != null) {
            startActivity(mapIntent)
        } else {
            // If Google Maps is not installed, open in browser
            val browserUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
            val browserIntent = Intent(Intent.ACTION_VIEW, browserUri)
            startActivity(browserIntent)
        }
    }
    
    private fun contactReporter() {
        val options = arrayOf("Call", "SMS")
        
        AlertDialog.Builder(this)
            .setTitle("Contact Reporter")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> {
                        // Call
                        val intent = Intent(Intent.ACTION_DIAL)
                        intent.data = Uri.parse("tel:${emergency.reporterPhone}")
                        startActivity(intent)
                    }
                    1 -> {
                        // SMS
                        val intent = Intent(Intent.ACTION_VIEW)
                        intent.data = Uri.parse("sms:${emergency.reporterPhone}")
                        intent.putExtra("sms_body", "Regarding your emergency report: ")
                        startActivity(intent)
                    }
                }
            }
            .show()
    }
    
    private fun showStatusUpdateDialog() {
        val currentStatus = emergency.status
        val statusOptions = EmergencyStatus.values().map { it.toString().replace("_", " ") }.toTypedArray()
        var selectedStatusIndex = currentStatus.ordinal
        
        AlertDialog.Builder(this)
            .setTitle("Update Status")
            .setSingleChoiceItems(statusOptions, selectedStatusIndex) { _, which ->
                selectedStatusIndex = which
            }
            .setPositiveButton("Update") { _, _ ->
                val newStatus = EmergencyStatus.values()[selectedStatusIndex]
                updateEmergencyStatus(newStatus)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun updateEmergencyStatus(newStatus: EmergencyStatus) {
        progressBar.visibility = View.VISIBLE
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FirebaseUtils.updateEmergencyStatus(emergencyId, newStatus)
                }
                
                if (result.isSuccess) {
                    Toast.makeText(
                        this@IncidentDetailsActivity,
                        "Status updated successfully",
                        Toast.LENGTH_SHORT
                    ).show()
                    
                    // Update local status display
                    updateStatusText(newStatus)
                    
                    // Add an automatic note about the status change
                    val statusNote = "Status changed to ${newStatus.toString().replace("_", " ")}"
                    addSystemNote(statusNote)
                } else {
                    val exception = result.exceptionOrNull()
                    Toast.makeText(
                        this@IncidentDetailsActivity,
                        "Failed to update status: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@IncidentDetailsActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private fun addNote() {
        val noteContent = editNote.text.toString().trim()
        
        if (noteContent.isEmpty()) {
            editNote.error = "Note cannot be empty"
            return
        }
        
        progressBar.visibility = View.VISIBLE
        buttonAddNote.isEnabled = false
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val userResult = withContext(Dispatchers.IO) {
                    FirebaseUtils.getCurrentUserProfile()
                }
                
                if (userResult.isSuccess) {
                    val user = userResult.getOrNull()
                    
                    if (user != null) {
                        val result = withContext(Dispatchers.IO) {
                            FirebaseUtils.addEmergencyNote(
                                emergencyId,
                                user.id,
                                user.name,
                                noteContent
                            )
                        }
                        
                        if (result.isSuccess) {
                            Toast.makeText(
                                this@IncidentDetailsActivity,
                                "Note added successfully",
                                Toast.LENGTH_SHORT
                            ).show()
                            
                            // Clear input field
                            editNote.text.clear()
                            
                            // Reload emergency details to get updated notes
                            loadEmergencyDetails()
                        } else {
                            val exception = result.exceptionOrNull()
                            Toast.makeText(
                                this@IncidentDetailsActivity,
                                "Failed to add note: ${exception?.message ?: "Unknown error"}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this@IncidentDetailsActivity,
                            "User profile not found",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    val exception = userResult.exceptionOrNull()
                    Toast.makeText(
                        this@IncidentDetailsActivity,
                        "Failed to get user profile: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@IncidentDetailsActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                progressBar.visibility = View.GONE
                buttonAddNote.isEnabled = true
            }
        }
    }
    
    private fun addSystemNote(content: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                FirebaseUtils.addSystemNote(emergencyId, content)
            } catch (e: Exception) {
                e.printStackTrace()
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
    
    // Adapter for notes list
    inner class NotesAdapter(private val notes: List<EmergencyNote>) : 
            RecyclerView.Adapter<NotesAdapter.ViewHolder>() {
        
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val textAuthor: TextView = itemView.findViewById(R.id.textAuthor)
            val textContent: TextView = itemView.findViewById(R.id.textContent)
            val textTimestamp: TextView = itemView.findViewById(R.id.textTimestamp)
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = layoutInflater.inflate(R.layout.item_note, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val note = notes[position]
            
            // Display note information
            holder.textAuthor.text = note.authorName
            holder.textContent.text = note.content
            
            // Format timestamp
            val date = note.timestamp.toDate()
            val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            holder.textTimestamp.text = dateFormat.format(date)
        }
        
        override fun getItemCount() = notes.size
    }
}