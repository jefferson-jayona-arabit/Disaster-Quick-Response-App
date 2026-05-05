package com.example.disasterquickresponse.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.civilian.CivilianDashboardActivity
import com.example.disasterquickresponse.model.UserRole
import com.example.disasterquickresponse.responder.ResponderDashboardActivity
import com.example.disasterquickresponse.utils.FirebaseUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RegisterActivity : AppCompatActivity() {
    
    private lateinit var editName: EditText
    private lateinit var editEmail: EditText
    private lateinit var editPassword: EditText
    private lateinit var editPhone: EditText
    private lateinit var editMunicipality: EditText
    private lateinit var radioGroupRole: RadioGroup
    private lateinit var radioResponder: RadioButton
    private lateinit var radioCivilian: RadioButton
    private lateinit var layoutSpecialization: LinearLayout
    private lateinit var spinnerSpecialization: Spinner
    private lateinit var buttonRegister: Button
    private lateinit var textLogin: TextView
    private lateinit var progressBar: ProgressBar
    
    private lateinit var auth: FirebaseAuth
    
    companion object {
        private val SPECIALIZATIONS = arrayOf(
            "Fire Fighter", "Medical (EMT/Paramedic)", "Search and Rescue",
            "Police/Law Enforcement", "Disaster Management", "Social Worker", "Other"
        )
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        
        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()
        
        // Initialize UI elements
        initUi()
        
        // Set up specialization spinner
        setupSpecializationSpinner()
        
        // Set click listeners
        radioGroupRole.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioResponder) {
                layoutSpecialization.visibility = View.VISIBLE
            } else {
                layoutSpecialization.visibility = View.GONE
            }
        }
        
        buttonRegister.setOnClickListener {
            registerUser()
        }
        
        textLogin.setOnClickListener {
            // Navigate back to login
            finish()
        }
    }
    
    private fun initUi() {
        editName = findViewById(R.id.editName)
        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        editPhone = findViewById(R.id.editPhone)
        editMunicipality = findViewById(R.id.editMunicipality)
        radioGroupRole = findViewById(R.id.radioGroupRole)
        radioResponder = findViewById(R.id.radioResponder)
        radioCivilian = findViewById(R.id.radioCivilian)
        layoutSpecialization = findViewById(R.id.layoutSpecialization)
        spinnerSpecialization = findViewById(R.id.spinnerSpecialization)
        buttonRegister = findViewById(R.id.buttonRegister)
        textLogin = findViewById(R.id.textLogin)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun setupSpecializationSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, SPECIALIZATIONS)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSpecialization.adapter = adapter
    }
    
    private fun registerUser() {
        // Get input values
        val name = editName.text.toString().trim()
        val email = editEmail.text.toString().trim()
        val password = editPassword.text.toString().trim()
        val phone = editPhone.text.toString().trim()
        val municipality = editMunicipality.text.toString().trim()
        val isResponder = radioResponder.isChecked
        
        // Validate input
        if (name.isEmpty()) {
            editName.error = "Name is required"
            editName.requestFocus()
            return
        }
        
        if (email.isEmpty()) {
            editEmail.error = "Email is required"
            editEmail.requestFocus()
            return
        }
        
        if (password.isEmpty() || password.length < 6) {
            editPassword.error = "Password must be at least 6 characters"
            editPassword.requestFocus()
            return
        }
        
        if (phone.isEmpty()) {
            editPhone.error = "Phone number is required"
            editPhone.requestFocus()
            return
        }
        
        if (municipality.isEmpty()) {
            editMunicipality.error = "Municipality is required"
            editMunicipality.requestFocus()
            return
        }
        
        // Show progress bar
        progressBar.visibility = View.VISIBLE
        buttonRegister.isEnabled = false
        
        // Determine user role and specialization
        val userRole = if (isResponder) UserRole.RESPONDER else UserRole.CIVILIAN
        val specialization = if (isResponder) spinnerSpecialization.selectedItem.toString() else ""
        
        // Register user with Firebase
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Create auth account
                val authResult = withContext(Dispatchers.IO) {
                    FirebaseUtils.createUserWithEmailAndPassword(email, password)
                }
                
                if (authResult.isSuccess) {
                    val firebaseUser = authResult.getOrNull()
                    
                    if (firebaseUser != null) {
                        // Create user profile in Firestore
                        val createProfileResult = withContext(Dispatchers.IO) {
                            FirebaseUtils.createUserProfile(
                                userId = firebaseUser.uid,
                                name = name,
                                email = email,
                                phone = phone,
                                municipality = municipality,
                                role = userRole,
                                specialization = specialization
                            )
                        }
                        
                        if (createProfileResult.isSuccess) {
                            Toast.makeText(
                                this@RegisterActivity,
                                "Registration successful",
                                Toast.LENGTH_SHORT
                            ).show()
                            
                            // Navigate to the appropriate dashboard
                            navigateToDashboard(userRole)
                        } else {
                            val exception = createProfileResult.exceptionOrNull()
                            Toast.makeText(
                                this@RegisterActivity,
                                "Failed to create profile: ${exception?.message ?: "Unknown error"}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this@RegisterActivity,
                            "Failed to register user",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val exception = authResult.exceptionOrNull()
                    Toast.makeText(
                        this@RegisterActivity,
                        "Failed to register: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@RegisterActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                // Hide progress bar
                progressBar.visibility = View.GONE
                buttonRegister.isEnabled = true
            }
        }
    }
    
    private fun navigateToDashboard(userRole: UserRole) {
        val intent = if (userRole == UserRole.RESPONDER) {
            Intent(this, ResponderDashboardActivity::class.java)
        } else {
            Intent(this, CivilianDashboardActivity::class.java)
        }
        
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}