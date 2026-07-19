package com.example.brainstack

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.airbnb.lottie.LottieAnimationView
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val splashAnim = findViewById<LottieAnimationView>(R.id.splashAnimation)
        val appName = findViewById<TextView>(R.id.BrainStack)

        // text - fade in animation
        appName.animate().alpha(1f).setDuration(1500).start()

        // wait for animation
        Handler(Looper.getMainLooper()).postDelayed({
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                // Already logged in -> Home
                startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            } else {
                // Not logged in -> Login
                startActivity(Intent(this@SplashActivity, Login::class.java))
            }
            
            splashAnim.animate().alpha(0f).setDuration(1500).withEndAction {
                finish()
            }.start()
        }, 3000)
    }
}