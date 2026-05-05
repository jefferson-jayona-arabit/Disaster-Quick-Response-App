package com.example.disasterquickresponse

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.disasterquickresponse.auth.LoginActivity
import com.example.disasterquickresponse.utils.FirebaseUtils

class MainActivity : AppCompatActivity() {
    
    private lateinit var buttonCivilian: Button
    private lateinit var buttonResponder: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Check if user is already logged in
        if (FirebaseUtils.isUserLoggedIn()) {
            redirectBasedOnUserRole()
            return
        }
        
        // Initialize UI elements
        buttonCivilian = findViewById(R.id.buttonCivilian)
        buttonResponder = findViewById(R.id.buttonResponder)
        
        // Set click listeners
        buttonCivilian.setOnClickListener {
            navigateToLogin(false)
        }
        
        buttonResponder.setOnClickListener {
            navigateToLogin(true)
        }
    }
    
    private fun navigateToLogin(isResponder: Boolean) {
        val intent = Intent(this, LoginActivity::class.java)
        intent.putExtra(LoginActivity.EXTRA_IS_RESPONDER, isResponder)
        startActivity(intent)
    }
    
    private fun redirectBasedOnUserRole() {
        // Will implement later when we have the role check
        // For now, just navigate to LoginActivity
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }
}