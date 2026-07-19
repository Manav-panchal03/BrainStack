package com.example.brainstack

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class Register : AppCompatActivity() {

    private lateinit var auth : FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etField = findViewById<TextInputEditText>(R.id.etField)
        val etPass = findViewById<TextInputEditText>(R.id.etPassword)
        val btnReg = findViewById<MaterialButton>(R.id.btnRegister)

        // Animation
        val slideup = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up)
        etName.startAnimation(slideup)
        etEmail.startAnimation(slideup)
        etField.startAnimation(slideup)
        etPass.startAnimation(slideup)
        btnReg.startAnimation(slideup)

        btnReg.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val field = etField.text.toString().trim()
            val pass = etPass.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || field.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pass.length < 6) {
                etPass.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid
                    val userMap = mapOf(
                        "fullName" to name,
                        "email" to email,
                        "studyField" to field,
                        "currentStreak" to 0,
                        "lastStreakDate" to ""
                    )

                    userId?.let {
                        database.reference.child("users").child(it).setValue(userMap)
                            .addOnSuccessListener {
                                auth.currentUser?.sendEmailVerification()?.addOnCompleteListener { verifyTask ->
                                    if (verifyTask.isSuccessful) {
                                        Toast.makeText(this, "Verification email sent!", Toast.LENGTH_LONG).show()
                                        startActivity(Intent(this, SuccessActivity::class.java))
                                        finish()
                                    }
                                }
                            }
                    }
                } else {
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<TextView>(R.id.tvGoToLogin).setOnClickListener {
            startActivity(Intent(this, Login::class.java))
            finish()
        }
    }
}
