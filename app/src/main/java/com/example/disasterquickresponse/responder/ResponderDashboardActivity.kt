package com.example.disasterquickresponse.responder

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.disasterquickresponse.MainActivity
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.model.Emergency
import com.example.disasterquickresponse.utils.FirebaseUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResponderDashboardActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var textResponderName: TextView
    private lateinit var textMunicipality: TextView
    private lateinit var textSpecialization: TextView
    private lateinit var textActiveIncidents: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var textNoIncidents: TextView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    private var emergencies = ArrayList<Emergency>()
    private lateinit var adapter: EmergencyAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_responder_dashboard)
        
        // Initialize UI elements
        initUi()
        
        // Set up toolbar
        setSupportActionBar(toolbar)
        
        // Set up RecyclerView
        setupRecyclerView()
        
        // Set up SwipeRefreshLayout
        swipeRefreshLayout.setOnRefreshListener {
            loadEmergencies()
        }
        
        // Load user profile and emergencies
        loadUserProfile()
        loadEmergencies()
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        textResponderName = findViewById(R.id.textResponderName)
        textMunicipality = findViewById(R.id.textMunicipality)
        textSpecialization = findViewById(R.id.textSpecialization)
        textActiveIncidents = findViewById(R.id.textActiveIncidents)
        recyclerView = findViewById(R.id.recyclerView)
        textNoIncidents = findViewById(R.id.textNoIncidents)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
    }
    
    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = EmergencyAdapter(emergencies) { emergency ->
            navigateToIncidentDetails(emergency)
        }
        recyclerView.adapter = adapter
    }
    
    private fun loadUserProfile() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FirebaseUtils.getCurrentUserProfile()
                }
                
                if (result.isSuccess) {
                    val user = result.getOrNull()
                    if (user != null) {
                        textResponderName.text = user.name
                        textMunicipality.text = getString(R.string.municipality_loading) + " " + user.municipality
                        textSpecialization.text = getString(R.string.specialization_loading) + " " + user.specialization
                    } else {
                        // User profile not found
                        Toast.makeText(
                            this@ResponderDashboardActivity,
                            "Failed to load user profile",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    Toast.makeText(
                        this@ResponderDashboardActivity,
                        "Error loading profile: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@ResponderDashboardActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    private fun loadEmergencies() {
        swipeRefreshLayout.isRefreshing = true
        textNoIncidents.visibility = View.GONE
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Get current user to determine municipality
                val userResult = withContext(Dispatchers.IO) {
                    FirebaseUtils.getCurrentUserProfile()
                }
                
                if (userResult.isSuccess) {
                    val user = userResult.getOrNull()
                    if (user != null) {
                        // Get emergencies for the user's municipality
                        val emergencyResult = withContext(Dispatchers.IO) {
                            FirebaseUtils.getEmergenciesForMunicipality(user.municipality)
                        }
                        
                        if (emergencyResult.isSuccess) {
                            emergencies.clear()
                            emergencyResult.getOrNull()?.let {
                                emergencies.addAll(it)
                            }
                            
                            adapter.notifyDataSetChanged()
                            textActiveIncidents.text = getString(R.string.active_incidents_loading) + " " + emergencies.size
                            
                            if (emergencies.isEmpty()) {
                                textNoIncidents.visibility = View.VISIBLE
                                recyclerView.visibility = View.GONE
                            } else {
                                textNoIncidents.visibility = View.GONE
                                recyclerView.visibility = View.VISIBLE
                            }
                        } else {
                            val exception = emergencyResult.exceptionOrNull()
                            Toast.makeText(
                                this@ResponderDashboardActivity,
                                "Error loading emergencies: ${exception?.message ?: "Unknown error"}",
                                Toast.LENGTH_SHORT
                            ).show()
                            textNoIncidents.visibility = View.VISIBLE
                            recyclerView.visibility = View.GONE
                        }
                    } else {
                        Toast.makeText(
                            this@ResponderDashboardActivity,
                            "Failed to load user profile",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    val exception = userResult.exceptionOrNull()
                    Toast.makeText(
                        this@ResponderDashboardActivity,
                        "Error loading profile: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@ResponderDashboardActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
                textNoIncidents.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } finally {
                swipeRefreshLayout.isRefreshing = false
            }
        }
    }
    
    private fun navigateToIncidentDetails(emergency: Emergency) {
        val intent = Intent(this, IncidentDetailsActivity::class.java)
        intent.putExtra("emergency_id", emergency.id)
        startActivity(intent)
    }
    
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.responder_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            R.id.action_refresh -> {
                loadEmergencies()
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
    
    // Adapter for emergency list
    inner class EmergencyAdapter(
        private val emergencies: List<Emergency>,
        private val onItemClick: (Emergency) -> Unit
    ) : RecyclerView.Adapter<EmergencyAdapter.ViewHolder>() {
        
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val textType: TextView = itemView.findViewById(R.id.textIncidentType)
            val textStatus: TextView = itemView.findViewById(R.id.textStatus)
            val textAddress: TextView = itemView.findViewById(R.id.textAddress)
            val textTime: TextView = itemView.findViewById(R.id.textTime)
            val buttonViewDetails: TextView = itemView.findViewById(R.id.buttonViewDetails)
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = layoutInflater.inflate(R.layout.item_emergency, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val emergency = emergencies[position]
            
            holder.textType.text = emergency.type.toString().replace("_", " ")
            holder.textStatus.text = emergency.status.toString().replace("_", " ")
            holder.textAddress.text = emergency.address
            
            // Format timestamp
            val date = emergency.timestamp.toDate()
            val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault())
            holder.textTime.text = dateFormat.format(date)
            
            holder.buttonViewDetails.setOnClickListener {
                onItemClick(emergency)
            }
            
            // Make the whole item clickable
            holder.itemView.setOnClickListener {
                onItemClick(emergency)
            }
        }
        
        override fun getItemCount() = emergencies.size
    }
}