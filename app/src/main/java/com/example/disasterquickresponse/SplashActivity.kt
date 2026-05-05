package com.example.disasterquickresponse

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.disasterquickresponse.civilian.CivilianDashboardActivity
import com.example.disasterquickresponse.model.UserRole
import com.example.disasterquickresponse.responder.ResponderDashboardActivity
import com.example.disasterquickresponse.utils.FirebaseUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplashActivity : AppCompatActivity() {
    
    private val splashTimeOut: Long = 2000 // 2 seconds
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No need to setContentView as we're using a theme with background
        
        Handler(Looper.getMainLooper()).postDelayed({
            checkUserAndRedirect()
        }, splashTimeOut)
    }
    
    private fun checkUserAndRedirect() {
        if (FirebaseUtils.isUserLoggedIn()) {
            // Check user role and redirect accordingly
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val userProfileResult = withContext(Dispatchers.IO) {
                        FirebaseUtils.getCurrentUserProfile()
                    }
                    
                    if (userProfileResult.isSuccess) {
                        val user = userProfileResult.getOrNull()
                        when (user?.role) {
                            UserRole.CIVILIAN -> {
                                startActivity(Intent(this@SplashActivity, CivilianDashboardActivity::class.java))
                            }
                            UserRole.RESPONDER -> {
                                startActivity(Intent(this@SplashActivity, ResponderDashboardActivity::class.java))
                            }
                            else -> {
                                startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                            }
                        }
                    } else {
                        // User profile fetch failed, go to MainActivity
                        startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                    }
                } catch (e: Exception) {
                    // Error occurred, go to MainActivity
                    startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                }
                
                finish()
            }
        } else {
            // User not logged in, go to MainActivity
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}