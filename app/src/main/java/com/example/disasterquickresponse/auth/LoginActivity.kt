package com.example.disasterquickresponse.auth

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.disasterquickresponse.R
import com.example.disasterquickresponse.civilian.CivilianDashboardActivity
import com.example.disasterquickresponse.model.UserRole
import com.example.disasterquickresponse.responder.ResponderDashboardActivity
import com.example.disasterquickresponse.utils.FirebaseUtils
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {
    
    private lateinit var toolbar: Toolbar
    private lateinit var editEmail: TextInputEditText
    private lateinit var editPassword: TextInputEditText
    private lateinit var buttonLogin: Button
    private lateinit var textRegister: TextView
    private lateinit var progressBar: ProgressBar
    
    private var isResponder: Boolean = false
    
    companion object {
        const val EXTRA_IS_RESPONDER = "extra_is_responder"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        
        // Get intent data
        isResponder = intent.getBooleanExtra(EXTRA_IS_RESPONDER, false)
        
        // Initialize UI elements
        initUi()
        
        // Set click listeners
        buttonLogin.setOnClickListener {
            attemptLogin()
        }
        
        textRegister.setOnClickListener {
            navigateToRegister()
        }
    }
    
    private fun initUi() {
        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        
        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        buttonLogin = findViewById(R.id.buttonLogin)
        textRegister = findViewById(R.id.textRegister)
        progressBar = findViewById(R.id.progressBar)
    }
    
    private fun attemptLogin() {
        val email = editEmail.text.toString().trim()
        val password = editPassword.text.toString()
        
        // Validate inputs
        if (email.isEmpty()) {
            editEmail.error = "Email is required"
            editEmail.requestFocus()
            return
        }
        
        if (password.isEmpty()) {
            editPassword.error = "Password is required"
            editPassword.requestFocus()
            return
        }
        
        // Show progress bar
        progressBar.visibility = View.VISIBLE
        buttonLogin.isEnabled = false
        
        // Attempt login
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val loginResult = withContext(Dispatchers.IO) {
                    FirebaseUtils.loginUser(email, password)
                }
                
                if (loginResult.isSuccess) {
                    // Get user profile
                    val userProfileResult = withContext(Dispatchers.IO) {
                        FirebaseUtils.getCurrentUserProfile()
                    }
                    
                    if (userProfileResult.isSuccess) {
                        val user = userProfileResult.getOrNull()
                        
                        // Check if user role matches the intended role
                        if ((isResponder && user?.role == UserRole.RESPONDER) ||
                            (!isResponder && user?.role == UserRole.CIVILIAN)) {
                            // Roles match, navigate to appropriate dashboard
                            navigateToDashboard(user?.role ?: UserRole.CIVILIAN)
                        } else {
                            // Roles don't match
                            Toast.makeText(
                                this@LoginActivity,
                                "Login failed: You selected the wrong role. Please try again.",
                                Toast.LENGTH_LONG
                            ).show()
                            
                            // Log the user out
                            FirebaseUtils.logoutUser()
                        }
                    } else {
                        // Failed to get user profile
                        Toast.makeText(
                            this@LoginActivity,
                            "Failed to retrieve user profile. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    // Login failed
                    val exception = loginResult.exceptionOrNull()
                    Toast.makeText(
                        this@LoginActivity,
                        "Login failed: ${exception?.message ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                // Exception occurred
                Toast.makeText(
                    this@LoginActivity,
                    "An error occurred: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                // Hide progress bar
                progressBar.visibility = View.GONE
                buttonLogin.isEnabled = true
            }
        }
    }
    
    private fun navigateToRegister() {
        val intent = Intent(this, RegisterActivity::class.java)
        intent.putExtra(RegisterActivity.EXTRA_IS_RESPONDER, isResponder)
        startActivity(intent)
    }
    
    private fun navigateToDashboard(role: UserRole) {
        val intent = when (role) {
            UserRole.CIVILIAN -> Intent(this, CivilianDashboardActivity::class.java)
            UserRole.RESPONDER -> Intent(this, ResponderDashboardActivity::class.java)
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}