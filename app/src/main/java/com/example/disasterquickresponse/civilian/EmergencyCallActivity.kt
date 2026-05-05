package com.example.disasterquickresponse.civilian

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.model.Municipality
import com.example.disasterquickresponse.utils.FirebaseUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EmergencyCallActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var editSearch: EditText
    private lateinit var buttonSearch: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var textNoResults: TextView
    private lateinit var progressBar: ProgressBar
    
    private var municipalities = ArrayList<Municipality>()
    private lateinit var adapter: MunicipalityAdapter
    
    companion object {
        private const val CALL_PERMISSION_REQUEST_CODE = 100
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_call)
        
        // Initialize UI elements
        initUi()
        
        // Set up toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        // Set up RecyclerView
        setupRecyclerView()
        
        // Set click listeners
        buttonSearch.setOnClickListener {
            searchMunicipalities()
        }
        
        // Get initial list of municipalities
        loadMunicipalities()
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        editSearch = findViewById(R.id.editSearch)
        buttonSearch = findViewById(R.id.buttonSearch)
        recyclerView = findViewById(R.id.recyclerView)
        textNoResults = findViewById(R.id.textNoResults)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = MunicipalityAdapter(municipalities) { municipality ->
            callMunicipality(municipality)
        }
        recyclerView.adapter = adapter
    }
    
    private fun loadMunicipalities() {
        progressBar.visibility = View.VISIBLE
        textNoResults.visibility = View.GONE
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FirebaseUtils.getMunicipalities()
                }
                
                if (result.isSuccess) {
                    municipalities.clear()
                    result.getOrNull()?.let {
                        municipalities.addAll(it)
                    }
                    
                    adapter.notifyDataSetChanged()
                    
                    if (municipalities.isEmpty()) {
                        textNoResults.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                    } else {
                        textNoResults.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    Toast.makeText(
                        this@EmergencyCallActivity,
                        "Error loading municipalities: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    textNoResults.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@EmergencyCallActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                textNoResults.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private fun searchMunicipalities() {
        val query = editSearch.text.toString().trim()
        
        if (query.isEmpty()) {
            // Load all municipalities if search is empty
            loadMunicipalities()
            return
        }
        
        progressBar.visibility = View.VISIBLE
        textNoResults.visibility = View.GONE
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    FirebaseUtils.searchMunicipalities(query)
                }
                
                if (result.isSuccess) {
                    municipalities.clear()
                    result.getOrNull()?.let {
                        municipalities.addAll(it)
                    }
                    
                    adapter.notifyDataSetChanged()
                    
                    if (municipalities.isEmpty()) {
                        textNoResults.text = getString(R.string.no_municipalities_found)
                        textNoResults.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                    } else {
                        textNoResults.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    Toast.makeText(
                        this@EmergencyCallActivity,
                        "Error searching municipalities: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    textNoResults.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@EmergencyCallActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                textNoResults.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private fun callMunicipality(municipality: Municipality) {
        // Check if we have call permission
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CALL_PHONE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // Request the permission
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CALL_PHONE),
                CALL_PERMISSION_REQUEST_CODE
            )
            return
        }
        
        // Make the call
        val intent = Intent(Intent.ACTION_CALL)
        intent.data = Uri.parse("tel:${municipality.emergencyContact}")
        startActivity(intent)
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == CALL_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission was granted, but we don't know which municipality to call now
                // The user will need to tap the call button again
                Toast.makeText(
                    this,
                    "Call permission granted. Please try calling again.",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                // Permission was denied
                Toast.makeText(
                    this,
                    "Call permission is required to make emergency calls.",
                    Toast.LENGTH_LONG
                ).show()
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
    
    // Adapter for municipality list
    inner class MunicipalityAdapter(
        private val municipalities: List<Municipality>,
        private val onCallClick: (Municipality) -> Unit
    ) : RecyclerView.Adapter<MunicipalityAdapter.ViewHolder>() {
        
        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val textName: TextView = itemView.findViewById(R.id.textMunicipalityName)
            val textLocation: TextView = itemView.findViewById(R.id.textMunicipalityLocation)
            val textEmergencyNumber: TextView = itemView.findViewById(R.id.textEmergencyNumber)
            val buttonCall: Button = itemView.findViewById(R.id.buttonCall)
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = layoutInflater.inflate(R.layout.item_municipality, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val municipality = municipalities[position]
            
            holder.textName.text = municipality.name
            holder.textLocation.text = "Iloilo, Philippines" // Hardcoded for now
            holder.textEmergencyNumber.text = "Emergency Number: ${municipality.emergencyContact}"
            
            holder.buttonCall.setOnClickListener {
                onCallClick(municipality)
            }
        }
        
        override fun getItemCount() = municipalities.size
    }
}